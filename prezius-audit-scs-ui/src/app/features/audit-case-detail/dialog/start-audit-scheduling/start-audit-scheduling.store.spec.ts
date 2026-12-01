import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { SchedulingMode, StartAuditSchedulingRequestDto } from '../../../../modules/openapi';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';
import { StartAuditSchedulingStore } from './start-audit-scheduling.store';

describe(StartAuditSchedulingStore.name, () => {
  let store: InstanceType<typeof StartAuditSchedulingStore>;
  let httpMock: HttpTestingController;
  let detailStore: {
    auditCaseId: ReturnType<typeof signal<string>>;
    reload: jest.Mock;
  };

  const auditCaseId: string = '11111111-1111-4111-8111-111111111111';
  const requestBody: StartAuditSchedulingRequestDto = {
    mode: SchedulingMode.DateRange,
    requestedRangeStartOn: '2026-10-01',
    requestedRangeEndOn: '2026-10-14',
    messageToBp: 'Please propose three dates.',
    auditDurationInDays: 1.5
  };

  beforeEach(() => {
    detailStore = {
      auditCaseId: signal(auditCaseId),
      reload: jest.fn()
    };
    TestBed.configureTestingModule({
      providers: [
        StartAuditSchedulingStore,
        { provide: AuditCaseDetailStore, useValue: detailStore },
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    });
    store = TestBed.inject(StartAuditSchedulingStore);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('givenValidDateRange_whenStartingScheduling_thenPostsAndReloadsDetail', () => {
    store.startAuditScheduling(requestBody).subscribe();

    expect(store.pending()).toBe(true);
    const request = httpMock.expectOne(
      `http://localhost:8065/prezius-audit/ui-api/audit-cases/${auditCaseId}/scheduling`
    );
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual(requestBody);
    request.flush('');

    expect(store.pending()).toBe(false);
    expect(store.error()).toBeNull();
    expect(detailStore.reload).toHaveBeenCalledTimes(1);
  });

  it('givenRejectedRequest_whenStartingScheduling_thenExposesErrorWithoutReload', () => {
    store.startAuditScheduling(requestBody).subscribe();

    httpMock
      .expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${auditCaseId}/scheduling`)
      .flush('conflict', { status: 409, statusText: 'Conflict' });

    expect(store.pending()).toBe(false);
    expect(store.error()?.status).toBe(409);
    expect(detailStore.reload).not.toHaveBeenCalled();
  });

  it('givenPendingRequest_whenStartingSchedulingAgain_thenDoesNotPostTwice', () => {
    store.startAuditScheduling(requestBody).subscribe();
    store.startAuditScheduling(requestBody).subscribe();

    const requests = httpMock.match(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${auditCaseId}/scheduling`);
    expect(requests).toHaveLength(1);
    requests[0].flush('');
  });
});
