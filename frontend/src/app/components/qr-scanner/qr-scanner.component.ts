import { Component, EventEmitter, OnDestroy, OnInit, Output, signal, inject, PLATFORM_ID } from '@angular/core';
import { isPlatformBrowser } from '@angular/common';
import { MatButton } from '@angular/material/button';
import { MatInputModule } from '@angular/material/input';

@Component({
  selector: 'app-qr-scanner',
  templateUrl: './qr-scanner.component.html',
  styleUrls: ['./qr-scanner.component.scss'],
  standalone: true,
  imports: [MatInputModule, MatButton],
})
export class QrScannerComponent implements OnInit, OnDestroy {
  @Output() scanned = new EventEmitter<string>();
  protected barcode = signal<string>('');

  private platformId = inject(PLATFORM_ID);
  private stream?: MediaStream;
  private rafId = 0;
  protected freezeScanBtnText = signal<string>('Freeze Scan');
  private isScanningFrozen = false;
  private video = document.querySelector<HTMLVideoElement>('#scanner-video');
  private stopped = false;

  async ngOnInit() {
    if (!isPlatformBrowser(this.platformId)) return;

    const BarcodeDetector = (window as any).BarcodeDetector ?? (await import('barcode-detector/pure')).BarcodeDetector;

    if (!BarcodeDetector) {
      return;
    }

    try {
      this.stream = await this.openBestBackCamera();
    } catch (e) {
      return;
    }

    this.video = document.querySelector<HTMLVideoElement>('#scanner-video');
    if (!this.video) return;
    this.video.srcObject = this.stream;
    await this.video.play();

    const detector = new BarcodeDetector({ formats: ['ean_13', 'ean_8', 'upc_a', 'upc_e', 'code_128'] });

    const loop = async () => {
      if (this.stopped) return;
      try {
        const codes = await detector.detect(this.video);
        if (codes.length && codes[0].rawValue) {
          this.barcode.set(codes[0].rawValue);
          this.scanned.emit(codes[0].rawValue);
        }
      } catch { }
      this.rafId = requestAnimationFrame(loop);
    };
    loop();
  }

  ngOnDestroy() {
    this.stop();
  }

  stopScan() {
    if (this.isScanningFrozen) {
      this.freezeScanBtnText.set('Freeze Scan');
      this.unfreezeScan();
      this.isScanningFrozen = false;
    } else {
      this.freezeScanBtnText.set('Resume Scan');
      this.freezeScan();
      this.isScanningFrozen = true;
    }
    this.scanned.emit(this.barcode());
  }

  private stop() {
    this.stopped = true;
    cancelAnimationFrame(this.rafId);
    this.stream?.getTracks().forEach(t => t.stop());
  }

  private unfreezeScan() {
    this.video?.play();
  }

  private freezeScan() {
    this.video?.pause();
  }

  private async openBestBackCamera(): Promise<MediaStream> {
    let stream = await navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' } });
    if (this.hasAutofocus(stream)) return stream;

    const cams = (await navigator.mediaDevices.enumerateDevices())
      .filter(d => d.kind === 'videoinput');

    for (const cam of cams) {
      stream.getTracks().forEach(t => t.stop());
      stream = await navigator.mediaDevices.getUserMedia({
        video: { deviceId: { exact: cam.deviceId } },
      });
      const s = stream.getVideoTracks()[0].getSettings();
      if (s.facingMode === 'environment' && this.hasAutofocus(stream)) return stream;
    }
    stream.getTracks().forEach(t => t.stop());
    return navigator.mediaDevices.getUserMedia({ video: { facingMode: 'environment' } });
  }

  private hasAutofocus(stream: MediaStream): boolean {
    const caps = stream.getVideoTracks()[0].getCapabilities() as any;
    return Array.isArray(caps.focusMode) && caps.focusMode.includes('continuous');
  }


}