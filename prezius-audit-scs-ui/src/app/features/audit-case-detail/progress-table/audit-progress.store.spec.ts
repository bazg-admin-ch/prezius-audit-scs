import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ProgressStepDto } from '../../../modules/openapi';
import { AuditProgressStore } from './audit-progress.store';

describe('AuditProgressStore', (): void => {
  let store: InstanceType<typeof AuditProgressStore>;
  let http: HttpTestingController;
  const root: string = 'http://localhost:8065/prezius-audit/ui-api/audit-cases';
  const steps: ProgressStepDto[] = [{ labelKey: 'scheduleAuditDate', stepState: ProgressStepDto.StepStateEnum.Active }];

  beforeEach((): void => {
    TestBed.configureTestingModule({
      providers: [AuditProgressStore, provideHttpClient(), provideHttpClientTesting()]
    });
    store = TestBed.inject(AuditProgressStore);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach((): void => http.verify());

  it('should expose the loading state and the returned progress steps', (): void => {
    store.load('audit-1');
    expect(store.loading()).toBe(true);
    const request = http.expectOne(`${root}/audit-1/progress-table`);
    expect(request.request.method).toBe('GET');
    request.flush({ steps });
    expect(store.steps()).toEqual(steps);
    expect(store.loading()).toBe(false);
    expect(store.error()).toBeNull();
  });

  it('should clear stale progress on a failed reload and allow a retry', (): void => {
    store.load('audit-1');
    http.expectOne(`${root}/audit-1/progress-table`).flush({ steps });
    store.load('audit-1');
    expect(store.steps()).toEqual([]);
    http.expectOne(`${root}/audit-1/progress-table`).flush('unavailable', { status: 503, statusText: 'Unavailable' });
    expect(store.steps()).toEqual([]);
    expect(store.loading()).toBe(false);
    expect(store.error()?.status).toBe(503);
    store.load('audit-1');
    expect(store.error()).toBeNull();
    http.expectOne(`${root}/audit-1/progress-table`).flush({ steps });
    expect(store.steps()).toEqual(steps);
  });

  it('should cancel the pending request when the audit changes', (): void => {
    store.load('audit-1');
    const previous = http.expectOne(`${root}/audit-1/progress-table`);
    store.load('audit-2');
    expect(previous.cancelled).toBe(true);
    http.expectOne(`${root}/audit-2/progress-table`).flush({ steps: [] });
    expect(store.steps()).toEqual([]);
    expect(store.loading()).toBe(false);
  });

  it('should cancel the pending request when the store scope is destroyed', (): void => {
    store.load('audit-1');
    const request = http.expectOne(`${root}/audit-1/progress-table`);
    TestBed.resetTestingModule();
    expect(request.cancelled).toBe(true);
  });
});
