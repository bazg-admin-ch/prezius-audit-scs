import { TestBed } from '@angular/core/testing';
import { firstValueFrom, of } from 'rxjs';
import { AuditOrigin, AuditStatus, LegalBasis, OpenActionDto } from '../../modules/openapi';
import { OverviewStore } from './overview.store';
import { OverviewTableDataResolver } from './overview-table-data-resolver';

describe(OverviewTableDataResolver.name, () => {
  it('returns an empty page without calling the store for a zero page size', done => {
    const searchAuditCases = jest.fn();
    TestBed.configureTestingModule({
      providers: [
        OverviewTableDataResolver,
        {
          provide: OverviewStore,
          useValue: { searchAuditCases }
        }
      ]
    });

    const resolver: OverviewTableDataResolver = TestBed.inject(OverviewTableDataResolver);
    resolver.resolve({ page: 0, size: 0, filter: undefined, sort: undefined }).subscribe(result => {
      expect(result).toEqual({ data: [], page: 0, size: 0, totalElements: 0 });
      expect(searchAuditCases).not.toHaveBeenCalled();
      done();
    });
  });

  it('maps the response including last audit metadata and open actions', done => {
    const searchAuditCases = jest.fn().mockReturnValue(
      of({
        content: [
          {
            id: 'current-audit-id',
            businessId: 'audit-business-id',
            status: AuditStatus.Planning,
            businessPartnerName: 'Partner',
            auditOrigin: AuditOrigin.Manual,
            legalBasis: LegalBasis.Emkg,
            lastAuditCase: {
              id: 'previous-audit-id',
              auditOn: '2025-01-01'
            },
            auditOn: '2026-01-01',
            openActions: [
              {
                openActionKey: OpenActionDto.OpenActionKeyEnum.ScheduleAudit
              }
            ]
          }
        ],
        pageNumber: 1,
        pageSize: 10,
        totalElements: 11,
        totalPages: 2
      })
    );
    TestBed.configureTestingModule({
      providers: [
        OverviewTableDataResolver,
        {
          provide: OverviewStore,
          useValue: { searchAuditCases }
        }
      ]
    });

    const resolver: OverviewTableDataResolver = TestBed.inject(OverviewTableDataResolver);
    const filter = { uid: 'filter-id', categories: [] };
    const sort = [{ column: 'auditOn' as const, direction: 1 as const }];
    resolver.resolve({ page: 1, size: 10, filter, sort }).subscribe(result => {
      expect(searchAuditCases).toHaveBeenCalledWith({ filter, page: 1, size: 10, sort });
      expect(result).toEqual({
        data: [
          {
            uid: 'current-audit-id',
            auditCaseId: 'current-audit-id',
            businessId: 'audit-business-id',
            status: 'PLANNING',
            businessPartnerName: 'Partner',
            lastAuditCase: '2025-01-01',
            lastAuditCaseId: 'previous-audit-id',
            auditOn: '2026-01-01',
            openActions: ['SCHEDULE_AUDIT'],
            auditOrigin: 'MANUAL',
            legalBasis: 'EMKG'
          }
        ],
        page: 1,
        size: 10,
        totalElements: 11
      });
      done();
    });
  });

  it('given supported statuses when resolving rows then preserves the raw status values', done => {
    const statuses: AuditStatus[] = Object.values(AuditStatus);
    const content = statuses.map((status: AuditStatus, index: number) => ({
      id: `audit-${index}`,
      businessId: `business-${index}`,
      status,
      businessPartnerName: 'Partner',
      auditOrigin: AuditOrigin.Manual,
      legalBasis: LegalBasis.Emkg
    }));
    const searchAuditCases = jest.fn().mockReturnValue(
      of({
        content,
        pageNumber: 0,
        pageSize: 10,
        totalElements: content.length
      })
    );
    TestBed.configureTestingModule({
      providers: [
        OverviewTableDataResolver,
        {
          provide: OverviewStore,
          useValue: { searchAuditCases }
        }
      ]
    });

    TestBed.inject(OverviewTableDataResolver)
      .resolve({ page: 0, size: 10, filter: undefined, sort: undefined })
      .subscribe(result => {
        expect(result.data.map(row => row.status)).toEqual(statuses);
        done();
      });
  });

  it('given supported open actions when resolving a row then preserves the raw action values', done => {
    const openActions: OpenActionDto.OpenActionKeyEnum[] = Object.values(OpenActionDto.OpenActionKeyEnum);
    const searchAuditCases = jest.fn().mockReturnValue(
      of({
        content: [
          {
            id: 'audit-id',
            businessId: 'business-id',
            status: AuditStatus.Planning,
            businessPartnerName: 'Partner',
            auditOrigin: AuditOrigin.Manual,
            legalBasis: LegalBasis.Emkg,
            openActions: openActions.map(openActionKey => ({ openActionKey }))
          }
        ],
        pageNumber: 0,
        pageSize: 10,
        totalElements: 1
      })
    );
    TestBed.configureTestingModule({
      providers: [
        OverviewTableDataResolver,
        {
          provide: OverviewStore,
          useValue: { searchAuditCases }
        }
      ]
    });

    TestBed.inject(OverviewTableDataResolver)
      .resolve({ page: 0, size: 10, filter: undefined, sort: undefined })
      .subscribe(result => {
        expect(result.data[0].openActions).toEqual(openActions);
        done();
      });
  });

  it('given supported legal bases when resolving rows then preserves the raw legal basis values', done => {
    const legalBases: LegalBasis[] = Object.values(LegalBasis);
    const content = legalBases.map((legalBasis: LegalBasis, index: number) => ({
      id: `audit-${index}`,
      businessId: `business-${index}`,
      status: AuditStatus.Planning,
      businessPartnerName: 'Partner',
      auditOrigin: AuditOrigin.Manual,
      legalBasis
    }));
    const searchAuditCases = jest.fn().mockReturnValue(
      of({
        content,
        pageNumber: 0,
        pageSize: 10,
        totalElements: content.length
      })
    );
    TestBed.configureTestingModule({
      providers: [
        OverviewTableDataResolver,
        {
          provide: OverviewStore,
          useValue: { searchAuditCases }
        }
      ]
    });

    TestBed.inject(OverviewTableDataResolver)
      .resolve({ page: 0, size: 10, filter: undefined, sort: undefined })
      .subscribe(result => {
        expect(result.data.map(row => row.legalBasis)).toEqual(legalBases);
        done();
      });
  });

  it('given application metadata when resolving rows then builds generic origin keys', done => {
    const originCases = [
      {
        applicationType: 'NEW_REGISTRATION',
        registrationDetailType: 'MELTERS_LICENCE',
        expected: 'APPLICATION_NEW_REGISTRATION_MELTERS_LICENCE'
      },
      {
        applicationType: 'NEW_REGISTRATION',
        registrationDetailType: 'ASSAYER_LICENCE',
        expected: 'APPLICATION_NEW_REGISTRATION_ASSAYER_LICENCE'
      },
      {
        applicationType: 'RENEWAL',
        registrationDetailType: 'MELTERS_LICENCE',
        expected: 'APPLICATION_RENEWAL_MELTERS_LICENCE'
      },
      {
        applicationType: 'DELETION',
        registrationDetailType: 'ASSAYERS_MARK',
        expected: 'APPLICATION_DELETION_ASSAYERS_MARK'
      },
      {
        applicationType: 'NEW_REGISTRATION',
        registrationDetailType: 'MELTERS_MARK',
        expected: 'APPLICATION_NEW_REGISTRATION_MELTERS_MARK'
      },
      {
        applicationType: 'FUTURE_APPLICATION_TYPE',
        registrationDetailType: 'FUTURE_REGISTRATION_DETAIL',
        expected: 'APPLICATION_FUTURE_APPLICATION_TYPE_FUTURE_REGISTRATION_DETAIL'
      }
    ] as const;
    const content = originCases.map((originCase, index) => ({
      id: `audit-${index}`,
      businessId: `business-${index}`,
      status: AuditStatus.Planning,
      businessPartnerName: 'Partner',
      auditOrigin: AuditOrigin.Application,
      legalBasis: LegalBasis.Emkg,
      applicationType: originCase.applicationType,
      registrationDetailType: originCase.registrationDetailType
    }));
    const searchAuditCases = jest.fn().mockReturnValue(
      of({
        content,
        pageNumber: 0,
        pageSize: 10,
        totalElements: content.length
      })
    );
    TestBed.configureTestingModule({
      providers: [
        OverviewTableDataResolver,
        {
          provide: OverviewStore,
          useValue: { searchAuditCases }
        }
      ]
    });

    TestBed.inject(OverviewTableDataResolver)
      .resolve({ page: 0, size: 10, filter: undefined, sort: undefined })
      .subscribe(result => {
        expect(result.data.map(row => row.auditOrigin)).toEqual(originCases.map(originCase => originCase.expected));
        done();
      });
  });

  it('given an application audit without metadata when resolving a row then throws an explicit error', async () => {
    const searchAuditCases = jest.fn().mockReturnValue(
      of({
        content: [
          {
            id: 'audit-id',
            businessId: 'business-id',
            status: AuditStatus.Planning,
            businessPartnerName: 'Partner',
            auditOrigin: AuditOrigin.Application,
            legalBasis: LegalBasis.Emkg,
            applicationType: 'NEW_REGISTRATION'
          }
        ],
        pageNumber: 0,
        pageSize: 10,
        totalElements: 1
      })
    );
    TestBed.configureTestingModule({
      providers: [
        OverviewTableDataResolver,
        {
          provide: OverviewStore,
          useValue: { searchAuditCases }
        }
      ]
    });

    await expect(
      firstValueFrom(
        TestBed.inject(OverviewTableDataResolver).resolve({ page: 0, size: 10, filter: undefined, sort: undefined })
      )
    ).rejects.toThrow('requires applicationType and registrationDetailType');
  });

  it('given no audit date when resolving a row then maps it to a nullish value', done => {
    const searchAuditCases = jest.fn().mockReturnValue(
      of({
        content: [
          {
            id: 'audit-id',
            businessId: 'business-id',
            status: AuditStatus.Planning,
            businessPartnerName: 'Partner',
            auditOrigin: AuditOrigin.Manual,
            legalBasis: LegalBasis.Emkg
          }
        ],
        pageNumber: 0,
        pageSize: 10,
        totalElements: 1
      })
    );
    TestBed.configureTestingModule({
      providers: [
        OverviewTableDataResolver,
        {
          provide: OverviewStore,
          useValue: { searchAuditCases }
        }
      ]
    });

    TestBed.inject(OverviewTableDataResolver)
      .resolve({ page: 0, size: 10, filter: undefined, sort: undefined })
      .subscribe(result => {
        expect(result.data[0]).toMatchObject({
          auditOn: null,
          lastAuditCase: ''
        });
        done();
      });
  });
});
