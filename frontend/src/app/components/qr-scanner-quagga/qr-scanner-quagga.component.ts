
import { Component, EventEmitter, OnDestroy, OnInit, Output, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatInputModule } from '@angular/material/input';


@Component({
  selector: 'app-qr-scanner-quagga',
  templateUrl: './qr-scanner-quagga.component.html',
  styleUrls: ['./qr-scanner-quagga.component.scss'],
  standalone: true,
  imports: [MatInputModule, MatButton],
})
export class QrScannerQuaggaComponent implements OnInit, OnDestroy {
  @Output() scanned = new EventEmitter<string>();
  protected barcode = signal<string>("");
  private quagga?: typeof import('@ericblade/quagga2').default;

  ngOnInit() {
    this.quagga?.init({
      inputStream: {
        type: 'LiveStream',
        target: '#interactive',
        constraints: {
          facingMode: 'environment',
          width: { ideal: 1920 },
          height: { ideal: 1080 },
        }
      },
      locator: { 
        patchSize: 'small', 
        halfSample: false 
        },
      decoder: {
        readers: [
          'code_128_reader',
          'ean_reader', 
          'ean_8_reader', 
          ]
      },
      locate: true
    },
      err => {
        this.quagga?.start();
      }),

      this.quagga?.onDetected(result => {
        if(result.codeResult.code){
          this.barcode.set(result.codeResult.code);
        }
      });

    this.quagga?.onProcessed(() => {
      const video: HTMLVideoElement | null = document.querySelector('#interactive video');
      if (video) {
        video.style.width = '200px';
        video.style.height = 'auto';
        video.style.objectFit = 'cover';
        video.style.borderRadius = '12px';
      }

      const canvases = document.querySelectorAll<HTMLCanvasElement>('.drawingBuffer');
      canvases.forEach(canvas => {
        canvas.style.width = '200px';
        canvas.style.height = '40px';
      });
    });

  }

  
  ngAfterViewInit() {
    setTimeout(() => {
      const video: HTMLVideoElement | null = document.querySelector('#interactive video');
      if (video) {
        video.style.width = '200px';
        video.style.height = 'auto';
        video.style.objectFit = 'cover';
        video.style.borderRadius = '12px';
      }
    }, 500);
  }


  ngOnDestroy() {
    this.quagga?.stop();
    this.quagga?.offDetected(() => { });
  }

  stopScan() {
    this.quagga?.stop();
    this.scanned.emit(this.barcode());
  }
}