import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { appEnvironment } from '../../../environments/environment';
import { FeatureFlags } from '../model/feature-flags.model';

@Injectable({
  providedIn: 'root'
})
export class FeatureFlagService {
  private readonly http = inject(HttpClient);

  static readonly API_URL = `${appEnvironment.BACKEND_SERVICE_API}ui-api/features`;

  loadFeatureFlags(): Observable<FeatureFlags> {
    return this.http.get<FeatureFlags>(FeatureFlagService.API_URL);
  }
}
