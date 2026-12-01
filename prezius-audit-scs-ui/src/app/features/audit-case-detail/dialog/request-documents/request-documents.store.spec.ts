import { HttpErrorResponse, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting, TestRequest } from '@angular/common/http/testing';
import { signal, WritableSignal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { RequestDocumentsRequestDto } from '../../../../modules/openapi';
import { AuditCaseDetailStore } from '../../audit-case-detail.store';
import { RequestDocumentsStore } from './request-documents.store';

describe('RequestDocumentsStore', () => {
  const auditCaseId: string = '11111111-1111-4111-8111-111111111111';
  const url: string = `http://localhost:8065/prezius-audit/ui-api/audit-cases/${auditCaseId}/document-review/requests`;
  const request: RequestDocumentsRequestDto = { flaggedFileNames: ['a.pdf', 'b.pdf'], remark: '<p>Please resend</p>' };

  let store: InstanceType<typeof RequestDocumentsStore>;
  let httpMock: HttpTestingController;
  let detailStore: { auditCaseId: WritableSignal<string>; reload: jest.Mock };

  beforeEach(() => {
    detailStore = { auditCaseId: signal(auditCaseId), reload: jest.fn() };
    TestBed.configureTestingModule({
      providers: [
        RequestDocumentsStore,
        { provide: AuditCaseDetailStore, useValue: detailStore },
        provideHttpClient(),
        provideHttpClientTesting()
      ]
    });
    store = TestBed.inject(RequestDocumentsStore);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('should start idle without error', () => {
    expect(store.pending()).toBe(false);
    expect(store.error()).toBeNull();
  });

  it('should post the request, reload the detail and emit on success', () => {
    const next: jest.Mock = jest.fn();

    store.requestDocuments(request).subscribe(next);

    expect(store.pending()).toBe(true);
    const post: TestRequest = httpMock.expectOne(url);
    expect(post.request.method).toBe('POST');
    expect(post.request.body).toEqual(request);
    post.flush(null, { status: 204, statusText: 'No Content' });

    expect(next).toHaveBeenCalledTimes(1);
    expect(store.pending()).toBe(false);
    expect(store.error()).toBeNull();
    expect(detailStore.reload).toHaveBeenCalledTimes(1);
  });

  it('should keep the error, not emit and not reload when the request fails', () => {
    const next: jest.Mock = jest.fn();

    store.requestDocuments(request).subscribe(next);
    httpMock.expectOne(url).flush('conflict', { status: 409, statusText: 'Conflict' });

    expect(next).not.toHaveBeenCalled();
    expect(store.pending()).toBe(false);
    expect(store.error()).toBeInstanceOf(HttpErrorResponse);
    expect(store.error()?.status).toBe(409);
    expect(detailStore.reload).not.toHaveBeenCalled();
  });

  it('should clear a previous error and allow a retry', () => {
    const next: jest.Mock = jest.fn();
    store.requestDocuments(request).subscribe(next);
    httpMock.expectOne(url).flush('error', { status: 500, statusText: 'Server Error' });

    store.requestDocuments(request).subscribe(next);
    expect(store.error()).toBeNull();
    httpMock.expectOne(url).flush(null, { status: 204, statusText: 'No Content' });

    expect(next).toHaveBeenCalledTimes(1);
    expect(detailStore.reload).toHaveBeenCalledTimes(1);
  });

  it('should ignore calls while a request is pending', () => {
    const next: jest.Mock = jest.fn();

    store.requestDocuments(request).subscribe(next);
    store.requestDocuments(request).subscribe(next);

    const requests: TestRequest[] = httpMock.match(url);
    expect(requests).toHaveLength(1);
    requests[0].flush(null, { status: 204, statusText: 'No Content' });
    expect(next).toHaveBeenCalledTimes(1);
  });
});
