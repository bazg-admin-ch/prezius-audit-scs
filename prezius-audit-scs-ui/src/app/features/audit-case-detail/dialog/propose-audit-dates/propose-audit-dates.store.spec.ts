import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ProposeAuditDatesRequestDto } from '../../../../modules/openapi';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';
import { ProposeAuditDatesStore } from './propose-audit-dates.store';

describe(ProposeAuditDatesStore.name, () => {
  let store: InstanceType<typeof ProposeAuditDatesStore>;
  let httpMock: HttpTestingController;
  let detailStore: { auditCaseId: ReturnType<typeof signal<string>>; reload: jest.Mock };
  const auditCaseId: string = '11111111-1111-4111-8111-111111111111';
  const request: ProposeAuditDatesRequestDto = { proposedAuditDates: ['2026-10-01', '2026-10-04', '2026-10-08'] };
  const url: string = `http://localhost:8065/prezius-audit/ui-api/audit-cases/${auditCaseId}/scheduling/proposals`;

  beforeEach(() => {
    detailStore = { auditCaseId: signal(auditCaseId), reload: jest.fn() };
    TestBed.configureTestingModule({
      providers: [
        ProposeAuditDatesStore,
        { provide: AuditCaseDetailStore, useValue: detailStore },
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    });
    store = TestBed.inject(ProposeAuditDatesStore);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('givenThreeDates_whenPostingSucceeds_thenReloadsDetailAndActions', () => {
    store.proposeAuditDates(request).subscribe();

    expect(store.pending()).toBe(true);
    const post = httpMock.expectOne(url);
    expect(post.request.method).toBe('POST');
    expect(post.request.body).toEqual(request);
    post.flush('');

    expect(store.pending()).toBe(false);
    expect(store.error()).toBeNull();
    expect(detailStore.reload).toHaveBeenCalledTimes(1);
  });

  it('givenServerConflict_whenPostingFails_thenKeepsDetailAndExposesError', () => {
    store.proposeAuditDates(request).subscribe();
    httpMock.expectOne(url).flush('conflict', { status: 409, statusText: 'Conflict' });

    expect(store.pending()).toBe(false);
    expect(store.error()?.status).toBe(409);
    expect(detailStore.reload).not.toHaveBeenCalled();
  });

  it('givenPendingRequest_whenPostingAgain_thenDoesNotPostTwice', () => {
    store.proposeAuditDates(request).subscribe();
    store.proposeAuditDates(request).subscribe();

    const requests = httpMock.match(url);
    expect(requests).toHaveLength(1);
    requests[0].flush('');
  });
});
