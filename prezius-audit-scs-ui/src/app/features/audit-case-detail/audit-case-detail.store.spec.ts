import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import {
  ActionItemDto,
  AuditCaseDetailDto,
  AuditOrigin,
  AuditStatus,
  GetActionListResponseDto,
  LegalBasis,
  InfoBannerKey,
  UpdateAuditDateRequest
} from '../../modules/openapi';
import { AuditCaseDetailStore } from './audit-case-detail.store';

describe(AuditCaseDetailStore.name, () => {
  let store: InstanceType<typeof AuditCaseDetailStore>;
  let httpMock: HttpTestingController;

  const detail: AuditCaseDetailDto = {
    id: '11111111-1111-4111-8111-111111111111',
    status: AuditStatus.Planning,
    businessId: '270217-PMAC-00-123456',
    businessPartner: {
      id: 'bp-1',
      name: 'Goldschmelze AG'
    },
    legalBasis: LegalBasis.Emkg,
    auditOrigin: AuditOrigin.Manual
  };

  const actions: GetActionListResponseDto = {
    actions: [
      {
        key: ActionItemDto.KeyEnum.CancelAudit,
        enabled: true,
        primary: false
      }
    ]
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [AuditCaseDetailStore, provideHttpClient(), provideHttpClientTesting()]
    });
    store = TestBed.inject(AuditCaseDetailStore);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('starts with an empty detail state', () => {
    expect(store.auditCaseId()).toBe('');
    expect(store.detail()).toBeNull();
    expect(store.actions()).toEqual([]);
    expect(store.detailLoaded()).toBe(false);
    expect(store.actionsLoaded()).toBe(false);
    expect(store.auditDateUpdatePending()).toBe(false);
    expect(store.auditDateUpdateError()).toBeNull();
    expect(store.cancelAuditPending()).toBe(false);
    expect(store.cancelAuditError()).toBeNull();
  });

  it('loads detail data for the configured audit case id', () => {
    store.setAuditCaseId(detail.id);
    store.loadDetail();

    const request = httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}`);
    expect(request.request.method).toBe('GET');
    request.flush(detail);

    expect(store.detail()).toEqual(detail);
    expect(store.detailLoaded()).toBe(true);
    expect(store.detailError()).toBeNull();
  });

  it('loads action data for the configured audit case id', () => {
    store.setAuditCaseId(detail.id);
    store.loadActions();

    const request = httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/actions`);
    expect(request.request.method).toBe('GET');
    request.flush(actions);

    expect(store.actions()).toEqual(actions.actions);
    expect(store.actionsLoaded()).toBe(true);
    expect(store.actionsError()).toBeNull();
  });

  it('starts the configured audit case', () => {
    store.setAuditCaseId(detail.id);
    store.startAudit().subscribe();

    const request = httpMock.expectOne(
      `http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/transitions/start`
    );
    expect(request.request.method).toBe('POST');
    request.flush({});
  });

  it('given_auditCaseId_whenClosingAudit_thenPostsToCloseEndpoint', () => {
    const auditCaseId: string = '22222222-2222-4222-8222-222222222222';
    store.setAuditCaseId(detail.id);
    store.closeAudit(auditCaseId).subscribe();

    const request = httpMock.expectOne(
      `http://localhost:8065/prezius-audit/ui-api/audit-cases/${auditCaseId}/transitions/close`
    );
    expect(request.request.method).toBe('POST');
    request.flush('');
  });

  it('givenRejectedClose_whenClosingAudit_thenPropagatesTheHttpError', () => {
    const onError = jest.fn();
    store.closeAudit(detail.id).subscribe({ error: onError });

    httpMock
      .expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/transitions/close`)
      .flush('conflict', { status: 409, statusText: 'Conflict' });

    expect(onError).toHaveBeenCalledWith(expect.objectContaining({ status: 409 }));
  });

  it('should post to the submission endpoint and reload when submitting documents', () => {
    store.setAuditCaseId(detail.id);
    store.submitDocumentsForReview().subscribe();

    const request = httpMock.expectOne(
      `http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/document-review/submission`
    );
    expect(request.request.method).toBe('POST');
    request.flush('');

    httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}`);
    httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/actions`);
    httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/info-banner`);
  });

  it('should reload without error when the document submission is rejected', () => {
    const onError = jest.fn();
    store.setAuditCaseId(detail.id);
    store.submitDocumentsForReview().subscribe({ error: onError });

    httpMock
      .expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/document-review/submission`)
      .flush('conflict', { status: 409, statusText: 'Conflict' });

    expect(onError).not.toHaveBeenCalled();
    httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/actions`);
    httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}`);
    httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/info-banner`);
  });

  it('stores detail errors without presenting the detail as loaded', () => {
    store.setAuditCaseId(detail.id);
    store.loadDetail();

    const request = httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}`);
    request.flush('not found', { status: 404, statusText: 'Not Found' });

    expect(store.detailLoaded()).toBe(false);
    expect(store.detail()).toBeNull();
    expect(store.detailError()?.status).toBe(404);
  });

  it('clears actions when the action request fails', () => {
    store.setAuditCaseId(detail.id);
    store.loadActions();

    const request = httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/actions`);
    request.flush('forbidden', { status: 403, statusText: 'Forbidden' });

    expect(store.actionsLoaded()).toBe(false);
    expect(store.actions()).toEqual([]);
    expect(store.actionsError()?.status).toBe(403);
  });

  it('resets previous detail and actions when changing the audit case id', () => {
    store.setAuditCaseId(detail.id);
    store.loadDetail();
    httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}`).flush(detail);
    store.loadActions();
    httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/actions`).flush(actions);

    store.setAuditCaseId('22222222-2222-4222-8222-222222222222');

    expect(store.detail()).toBeNull();
    expect(store.actions()).toEqual([]);
    expect(store.detailLoaded()).toBe(false);
    expect(store.actionsLoaded()).toBe(false);
  });

  it('given a valid change when updating the audit date then reloads detail and actions', () => {
    const requestBody: UpdateAuditDateRequest = {
      auditOn: '2026-09-20',
      auditDurationInDays: 1.5
    };
    store.setAuditCaseId(detail.id);

    store.updateAuditDate(requestBody).subscribe();

    expect(store.auditDateUpdatePending()).toBe(true);
    const updateRequest: ReturnType<HttpTestingController['expectOne']> = httpMock.expectOne(
      `http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/audit-date`
    );
    expect(updateRequest.request.method).toBe('PUT');
    expect(updateRequest.request.body).toEqual(requestBody);
    updateRequest.flush('');

    httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}`).flush(detail);
    httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/actions`).flush(actions);

    expect(store.auditDateUpdatePending()).toBe(false);
    expect(store.auditDateUpdateError()).toBeNull();
    expect(store.detail()).toEqual(detail);
    expect(store.actions()).toEqual(actions.actions);
    httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/info-banner`).flush({});
    expect(store.bannerLoaded()).toBe(true);
  });

  it('given a rejected change when updating the audit date then exposes the error without reloading', () => {
    const requestBody: UpdateAuditDateRequest = {
      auditOn: '2026-09-20',
      auditDurationInDays: 1.5
    };
    store.setAuditCaseId(detail.id);

    store.updateAuditDate(requestBody).subscribe();

    const updateRequest: ReturnType<HttpTestingController['expectOne']> = httpMock.expectOne(
      `http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/audit-date`
    );
    updateRequest.flush('conflict', { status: 409, statusText: 'Conflict' });

    expect(store.auditDateUpdatePending()).toBe(false);
    expect(store.auditDateUpdateError()?.status).toBe(409);
    expect(store.detail()).toBeNull();
    expect(store.actions()).toEqual([]);
  });

  it('given a cancellation reason when canceling the audit case then sends the request and reloads all detail data', () => {
    const requestBody = { cancelReason: 'Audit no longer required' };
    store.setAuditCaseId(detail.id);

    store.cancelAuditCase(requestBody).subscribe();

    expect(store.cancelAuditPending()).toBe(true);
    const cancelRequest = httpMock.expectOne(
      `http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/transitions/cancel`
    );
    expect(cancelRequest.request.method).toBe('POST');
    expect(cancelRequest.request.body).toEqual(requestBody);
    cancelRequest.flush('');

    httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}`).flush(detail);
    httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/actions`).flush(actions);
    httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/info-banner`).flush({});

    expect(store.cancelAuditPending()).toBe(false);
    expect(store.cancelAuditError()).toBeNull();
  });

  it('given a rejected cancellation when canceling the audit case then exposes the error without reloading', () => {
    store.setAuditCaseId(detail.id);

    store.cancelAuditCase({ cancelReason: 'Audit no longer required' }).subscribe();

    const cancelRequest = httpMock.expectOne(
      `http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/transitions/cancel`
    );
    cancelRequest.flush('conflict', { status: 409, statusText: 'Conflict' });

    expect(store.cancelAuditPending()).toBe(false);
    expect(store.cancelAuditError()?.status).toBe(409);
    expect(store.detail()).toBeNull();
    expect(store.actions()).toEqual([]);
  });

  it('given a banner response when loading then stores the key separately from its loading state', () => {
    store.setAuditCaseId(detail.id);
    store.loadBanner();

    expect(store.bannerLoaded()).toBe(false);
    httpMock
      .expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/info-banner`)
      .flush({ bannerKeys: [InfoBannerKey.DocumentsRequired, InfoBannerKey.UploadReport] });

    expect(store.bannerLoaded()).toBe(true);
    expect(store.bannerKeys()).toEqual([InfoBannerKey.DocumentsRequired, InfoBannerKey.UploadReport]);
    expect(store.bannerError()).toBeNull();
  });

  it('given no matching banner when loading then keeps an empty successful selection', () => {
    store.setAuditCaseId(detail.id);
    store.loadBanner();
    httpMock
      .expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/info-banner`)
      .flush({ bannerKeys: [] });

    expect(store.bannerLoaded()).toBe(true);
    expect(store.bannerKeys()).toEqual([]);
    expect(store.bannerError()).toBeNull();
  });

  it.each([403, 404, 500])('given HTTP %s when loading a banner then exposes the failure', (status: number) => {
    store.setAuditCaseId(detail.id);
    store.loadBanner();
    httpMock
      .expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/info-banner`)
      .flush('error', { status, statusText: 'Error' });

    expect(store.bannerLoaded()).toBe(false);
    expect(store.bannerKeys()).toEqual([]);
    expect(store.bannerError()?.status).toBe(status);
  });

  it('given pending reads when changing audit then cancels all previous responses', () => {
    store.setAuditCaseId(detail.id);
    store.reload();
    const detailRequest = httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}`);
    const actionRequest = httpMock.expectOne(
      `http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/actions`
    );
    const bannerRequest = httpMock.expectOne(
      `http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/info-banner`
    );

    store.setAuditCaseId('second-audit');

    expect(detailRequest.cancelled).toBe(true);
    expect(actionRequest.cancelled).toBe(true);
    expect(bannerRequest.cancelled).toBe(true);
    expect(store.detail()).toBeNull();
    expect(store.actions()).toEqual([]);
    expect(store.bannerKeys()).toEqual([]);
    expect(store.bannerLoaded()).toBe(false);
  });

  it('given loaded and pending data when reloading then clears old data and cancels the previous cycle', () => {
    store.setAuditCaseId(detail.id);
    store.reload();
    httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}`).flush(detail);
    httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/actions`).flush(actions);
    httpMock
      .expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/info-banner`)
      .flush({ bannerKeys: [InfoBannerKey.ScheduleRequired] });

    store.reload();
    const previousDetailRequest = httpMock.expectOne(
      `http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}`
    );
    const previousActionRequest = httpMock.expectOne(
      `http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/actions`
    );
    const previousBannerRequest = httpMock.expectOne(
      `http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/info-banner`
    );
    expect(store.bannerLoaded()).toBe(false);
    expect(store.detailLoaded()).toBe(false);
    expect(store.actionsLoaded()).toBe(false);
    expect(store.bannerKeys()).toEqual([]);

    store.reload();
    expect(previousDetailRequest.cancelled).toBe(true);
    expect(previousActionRequest.cancelled).toBe(true);
    expect(previousBannerRequest.cancelled).toBe(true);
    httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}`).flush(detail);
    httpMock.expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/actions`).flush(actions);
    httpMock
      .expectOne(`http://localhost:8065/prezius-audit/ui-api/audit-cases/${detail.id}/info-banner`)
      .flush({ bannerKeys: [InfoBannerKey.AwaitingAuditProposal] });
    expect(store.bannerKeys()).toEqual([InfoBannerKey.AwaitingAuditProposal]);
  });
});
