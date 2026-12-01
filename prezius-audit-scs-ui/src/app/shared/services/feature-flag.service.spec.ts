import { TestBed } from '@angular/core/testing';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { FeatureFlagService } from './feature-flag.service';

describe(FeatureFlagService.name, () => {
  let service: FeatureFlagService;
  let httpTestingController: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [FeatureFlagService, provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(FeatureFlagService);
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  it('loads the feature flags', () => {
    service.loadFeatureFlags().subscribe(featureFlags => {
      expect(featureFlags.PREZIUS_TEST_FEATURE_FLAG).toBe(true);
    });

    const request = httpTestingController.expectOne(FeatureFlagService.API_URL);
    expect(request.request.method).toBe('GET');
    request.flush({ PREZIUS_TEST_FEATURE_FLAG: true });
  });
});
