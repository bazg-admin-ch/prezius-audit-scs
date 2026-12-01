import { enableProdMode, importProvidersFrom, provideZoneChangeDetection } from '@angular/core';
import { HttpClient, provideHttpClient, withInterceptorsFromDi } from '@angular/common/http';
import { bootstrapApplication, BrowserModule } from '@angular/platform-browser';
import { provideAnimations } from '@angular/platform-browser/animations';
import { ReactiveFormsModule } from '@angular/forms';
import { StoreModule } from '@ngrx/store';
import { TranslateLoader, TranslateModule } from '@ngx-translate/core';
import { QdAuthModule } from '@quadrel-enterprise-ui/auth';
import { APP_ENVIRONMENT, QdFrameworkModule } from '@quadrel-enterprise-ui/framework';

import { App } from './app/app';
import { AppRoutingModule } from './app/app-routing.module';
import { createTranslateLoader } from './app/app.module';
import { provideApi } from './app/modules/openapi';
import {
  appEnvironment,
  appSetup,
  authConfig,
  backendServiceEndpointWithoutTrailingSlash
} from './environments/environment';

if (appSetup.production) {
  enableProdMode();
}

bootstrapApplication(App, {
  providers: [
    importProvidersFrom(
      BrowserModule,
      AppRoutingModule,
      ReactiveFormsModule,
      StoreModule.forRoot({}),
      QdAuthModule.forRoot(appSetup, authConfig),
      QdFrameworkModule.forRoot(appEnvironment),
      TranslateModule.forRoot({
        loader: {
          provide: TranslateLoader,
          useFactory: createTranslateLoader,
          deps: [HttpClient]
        }
      })
    ),
    {
      provide: APP_ENVIRONMENT,
      useValue: appEnvironment
    },
    provideApi(backendServiceEndpointWithoutTrailingSlash),
    provideHttpClient(withInterceptorsFromDi()),
    provideZoneChangeDetection(),
    provideAnimations()
  ]
}).catch((err: unknown) => console.error(err));
