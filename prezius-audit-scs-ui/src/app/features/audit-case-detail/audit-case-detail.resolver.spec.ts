import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { AuditCaseDetailDto, AuditOrigin, AuditStatus, LegalBasis } from '../../modules/openapi';
import { AuditCaseDetailResolver } from './audit-case-detail.resolver';
import { AuditCaseDetailStore } from './audit-case-detail.store';
import { firstValueFrom } from 'rxjs';

describe(AuditCaseDetailResolver.name, () => {
  let resolver: AuditCaseDetailResolver;
  let detailStore: {
    detail: ReturnType<typeof signal<AuditCaseDetailDto | null>>;
    detailError: ReturnType<typeof signal<HttpErrorResponse | null>>;
    setAuditCaseId: jest.Mock;
    loadDetail: jest.Mock;
    loadActions: jest.Mock;
    loadBanner: jest.Mock;
  };
  const detail: AuditCaseDetailDto = {
    id: '11111111-1111-4111-8111-111111111111',
    status: AuditStatus.Planning,
    businessId: '270217-PMAC-00-123456',
    businessPartner: { id: 'bp-1', name: 'Goldschmelze AG' },
    legalBasis: LegalBasis.Emkg,
    auditOrigin: AuditOrigin.Manual
  };

  beforeEach(() => {
    detailStore = {
      detail: signal<AuditCaseDetailDto | null>(detail),
      detailError: signal<HttpErrorResponse | null>(null),
      setAuditCaseId: jest.fn(),
      loadDetail: jest.fn(),
      loadActions: jest.fn(),
      loadBanner: jest.fn()
    };
    TestBed.configureTestingModule({
      providers: [
        AuditCaseDetailResolver,
        { provide: AuditCaseDetailStore, useValue: detailStore },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              paramMap: {
                get: jest.fn().mockReturnValue(detail.id)
              }
            }
          }
        }
      ]
    });
    resolver = TestBed.inject(AuditCaseDetailResolver);
  });

  it('sets the route id and starts detail, action and banner reads', () => {
    resolver.resolve();

    expect(detailStore.setAuditCaseId).toHaveBeenCalledWith(detail.id);
    expect(detailStore.loadDetail).toHaveBeenCalled();
    expect(detailStore.loadActions).toHaveBeenCalled();
    expect(detailStore.loadBanner).toHaveBeenCalled();
  });

  it('adds the business partner name to the page object', done => {
    resolver.resolve().subscribe(pageObject => {
      expect(pageObject.businessPartnerName).toBe('Goldschmelze AG');
      expect(pageObject.id).toBe(detail.id);
      done();
    });
  });

  it('emits a page object when loading the detail fails', async () => {
    detailStore.detail.set(null);
    const resolved$ = resolver.resolve();

    detailStore.detailError.set(new HttpErrorResponse({ status: 404, statusText: 'Not Found' }));

    await expect(firstValueFrom(resolved$)).resolves.toEqual({ businessPartnerName: '' });
  });
});
