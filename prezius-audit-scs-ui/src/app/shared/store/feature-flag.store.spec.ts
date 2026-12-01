import { TestBed } from '@angular/core/testing';
import { of, throwError } from 'rxjs';
import { FeatureFlagService } from '../services/feature-flag.service';
import { FeatureFlagStore } from './feature-flag.store';

describe(FeatureFlagStore.name, () => {
  it('stores enabled feature flags', () => {
    const service = { loadFeatureFlags: jest.fn().mockReturnValue(of({ PREZIUS_TEST_FEATURE_FLAG: true })) };
    TestBed.configureTestingModule({
      providers: [FeatureFlagStore, { provide: FeatureFlagService, useValue: service }]
    });

    const store = TestBed.inject(FeatureFlagStore);
    store.load();

    expect(store.featureFlags().PREZIUS_TEST_FEATURE_FLAG).toBe(true);
    expect(store.isEnabled('PREZIUS_TEST_FEATURE_FLAG')).toBe(true);
  });

  it('disables PREZIUS_TEST_FEATURE_FLAG when loading fails', () => {
    const service = { loadFeatureFlags: jest.fn().mockReturnValue(throwError(() => new Error('failure'))) };
    TestBed.configureTestingModule({
      providers: [FeatureFlagStore, { provide: FeatureFlagService, useValue: service }]
    });

    const store = TestBed.inject(FeatureFlagStore);
    store.load();

    expect(store.isEnabled('PREZIUS_TEST_FEATURE_FLAG')).toBe(false);
  });
});
