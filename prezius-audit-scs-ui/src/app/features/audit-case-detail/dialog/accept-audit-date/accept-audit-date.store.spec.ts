import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';
import { AcceptAuditDateStore } from './accept-audit-date.store';

describe(AcceptAuditDateStore.name, () => {
  let store: InstanceType<typeof AcceptAuditDateStore>;
  let httpMock: HttpTestingController;
  let detailStore: { auditCaseId: ReturnType<typeof signal<string>>; reload: jest.Mock };
  const auditCaseId: string = '11111111-1111-4111-8111-111111111111';
  const url: string = `http://localhost:8065/prezius-audit/ui-api/audit-cases/${auditCaseId}/scheduling/acceptance`;

  beforeEach(() => {
    detailStore = { auditCaseId: signal(auditCaseId), reload: jest.fn() };
    TestBed.configureTestingModule({
      providers: [
        AcceptAuditDateStore,
        { provide: AuditCaseDetailStore, useValue: detailStore },
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    });
    store = TestBed.inject(AcceptAuditDateStore);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('givenBindingRequest_whenAcceptanceReturns204_thenReloadsDetailAndActions', () => {
    const next = jest.fn();
    store.acceptAuditDate().subscribe(next);
    const post = httpMock.expectOne(url);
    expect(post.request.method).toBe('POST');
    post.flush(null, { status: 204, statusText: 'No Content' });

    expect(next).toHaveBeenCalledTimes(1);
    expect(store.pending()).toBe(false);
    expect(store.error()).toBeNull();
    expect(detailStore.reload).toHaveBeenCalledTimes(1);
  });

  it('givenServerConflict_whenAcceptanceFails_thenExposesErrorAndAllowsRetry', () => {
    const next = jest.fn();
    store.acceptAuditDate().subscribe(next);
    httpMock.expectOne(url).flush('conflict', { status: 409, statusText: 'Conflict' });
    expect(next).not.toHaveBeenCalled();
    expect(store.error()?.status).toBe(409);
    expect(detailStore.reload).not.toHaveBeenCalled();

    store.acceptAuditDate().subscribe(next);
    httpMock.expectOne(url).flush(null, { status: 204, statusText: 'No Content' });
    expect(next).toHaveBeenCalledTimes(1);
    expect(detailStore.reload).toHaveBeenCalledTimes(1);
  });

  it('givenPendingAcceptance_whenSubmittingAgain_thenOnlyPostsOnce', () => {
    store.acceptAuditDate().subscribe();
    store.acceptAuditDate().subscribe();
    const requests = httpMock.match(url);
    expect(requests).toHaveLength(1);
    requests[0].flush(null, { status: 204, statusText: 'No Content' });
  });
});
