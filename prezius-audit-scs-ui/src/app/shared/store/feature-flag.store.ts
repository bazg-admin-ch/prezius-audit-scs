import { Injectable, inject, signal } from '@angular/core';
import { FeatureFlagService } from '../services/feature-flag.service';
import { FeatureFlags } from '../model/feature-flags.model';

@Injectable({
  providedIn: 'root'
})
export class FeatureFlagStore {
  private readonly featureFlagService = inject(FeatureFlagService);
  private readonly state = signal<FeatureFlags>({ PREZIUS_TEST_FEATURE_FLAG: false });

  readonly featureFlags = this.state.asReadonly();

  load(): void {
    this.featureFlagService.loadFeatureFlags().subscribe({
      next: featureFlags => this.state.set(featureFlags),
      error: () => this.state.set({ PREZIUS_TEST_FEATURE_FLAG: false })
    });
  }

  isEnabled(featureFlag: keyof FeatureFlags): boolean {
    return this.state()[featureFlag];
  }
}
