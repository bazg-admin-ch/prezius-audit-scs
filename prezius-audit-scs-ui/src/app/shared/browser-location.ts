import { InjectionToken } from '@angular/core';

export const APP_BROWSER_LOCATION = new InjectionToken<Pick<Location, 'href'>>('APP_BROWSER_LOCATION', {
  providedIn: 'root',
  factory: (): Pick<Location, 'href'> => window.location
});
