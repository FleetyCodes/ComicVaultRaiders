import { provideServerRendering, withRoutes } from '@angular/ssr';
import { mergeApplicationConfig, ApplicationConfig } from '@angular/core';
import { appConfig } from './app.config';
import { serverRoutes } from './app.routes.server';
import { AuthGuard } from './auth.guard';
import { NoAuthGuard } from './no.auth.guard';


const serverConfig: ApplicationConfig = {
  providers: [provideServerRendering(withRoutes(serverRoutes)), AuthGuard, NoAuthGuard]
};

export const config = mergeApplicationConfig(appConfig, serverConfig);
