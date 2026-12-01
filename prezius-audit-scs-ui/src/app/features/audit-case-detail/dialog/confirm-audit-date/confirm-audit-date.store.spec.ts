import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';
import { ConfirmAuditDateStore } from './confirm-audit-date.store';

describe(ConfirmAuditDateStore.name, () => {
  let store: InstanceType<typeof ConfirmAuditDateStore>;
  let httpMock: HttpTestingController;
  let detailStore: { auditCaseId: ReturnType<typeof signal<string>>; reload: jest.Mock };
  const auditCaseId: string = '11111111-1111-4111-8111-111111111111';
  const url: string = `http://localhost:8065/prezius-audit/ui-api/audit-cases/${auditCaseId}/scheduling/confirmation`;
  const request: { auditOn: string } = { auditOn: '2026-10-20' };

  beforeEach(() => {
    detailStore = { auditCaseId: signal(auditCaseId), reload: jest.fn() };
    TestBed.configureTestingModule({
      providers: [
        ConfirmAuditDateStore,
        { provide: AuditCaseDetailStore, useValue: detailStore },
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    });
    store = TestBed.inject(ConfirmAuditDateStore);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('givenProposedDate_whenConfirmationSucceeds_thenPostsDateAndReloadsDetailAndActions', () => {
    const next = jest.fn();
    store.confirmAuditDate(request).subscribe(next);
    expect(store.pending()).toBe(true);

    const post = httpMock.expectOne(url);
    expect(post.request.method).toBe('POST');
    expect(post.request.body).toEqual(request);
    post.flush(null, { status: 204, statusText: 'No Content' });

    expect(next).toHaveBeenCalledTimes(1);
    expect(store.pending()).toBe(false);
    expect(store.error()).toBeNull();
    expect(detailStore.reload).toHaveBeenCalledTimes(1);
  });

  it('givenServerConflict_whenConfirmationFails_thenExposesErrorAndAllowsRetry', () => {
    const next = jest.fn();
    store.confirmAuditDate(request).subscribe(next);
    httpMock.expectOne(url).flush('conflict', { status: 409, statusText: 'Conflict' });
    expect(next).not.toHaveBeenCalled();
    expect(store.pending()).toBe(false);
    expect(store.error()?.status).toBe(409);
    expect(detailStore.reload).not.toHaveBeenCalled();

    store.confirmAuditDate(request).subscribe(next);
    expect(store.error()).toBeNull();
    httpMock.expectOne(url).flush(null, { status: 204, statusText: 'No Content' });
    expect(next).toHaveBeenCalledTimes(1);
    expect(detailStore.reload).toHaveBeenCalledTimes(1);
  });

  it('givenPendingConfirmation_whenSubmittingAgain_thenPostsOnlyOnce', () => {
    store.confirmAuditDate(request).subscribe();
    store.confirmAuditDate(request).subscribe();
    const requests = httpMock.match(url);
    expect(requests).toHaveLength(1);
    requests[0].flush(null, { status: 204, statusText: 'No Content' });
  });
});
