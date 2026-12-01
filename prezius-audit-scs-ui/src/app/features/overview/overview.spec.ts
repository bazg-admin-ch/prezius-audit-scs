import { TestBed } from '@angular/core/testing';
import {
  QD_TABLE_DATA_RESOLVER_TOKEN,
  QdDialogService,
  QdSortDirection,
  QdTableDataRow,
  QdTableDataResolver
} from '@quadrel-enterprise-ui/framework';
import { StoreModule } from '@ngrx/store';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import de from '../../../assets/i18n/de.json';
import { firstValueFrom, of, Subject, throwError } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';
import { provideRouter, Router } from '@angular/router';

import { Overview } from './overview';
import { OverviewColumn, OverviewStore } from './overview.store';
import { AuditCaseLifecycleService, AuditOrigin, AuditStatus, LegalBasis, UIInfoService } from '../../modules/openapi';
import { AuthorizationService } from '../../shared/services/authorization.service';
import { CreateManualAuditCaseDialog } from './dialog/create-manual-audit-case/create-manual-audit-case-dialog';
import { DeleteAuditCaseDialog } from '../audit-case-detail/dialog/delete-audit-case/delete-audit-case-dialog';

type TestOverviewTableRow = QdTableDataRow<OverviewColumn> & {
  readonly auditCaseId: string;
  readonly lastAuditCaseId?: string;
};

describe(Overview.name, () => {
  let routerMock: Router;
  let authorizationMock: {
    isAuthorizedAsEmployee: jest.Mock;
    canCreateAuditCase: jest.Mock;
    canDeleteAuditCase: jest.Mock;
  };
  let dialogService: { open: jest.Mock };
  let getEligibleBusinessPartners: jest.Mock;
  let searchAuditCases: jest.Mock;

  beforeEach(async () => {
    authorizationMock = {
      isAuthorizedAsEmployee: jest.fn().mockReturnValue(of(true)),
      canCreateAuditCase: jest.fn().mockReturnValue(of(true)),
      canDeleteAuditCase: jest.fn().mockReturnValue(of(true))
    };
    dialogService = { open: jest.fn().mockReturnValue({ closed: of(false) }) };
    getEligibleBusinessPartners = jest.fn().mockReturnValue(of([{ businessPartnerId: '1000131412', name: 'Gold AG' }]));
    searchAuditCases = jest
      .fn()
      .mockReturnValue(of({ content: [], pageNumber: 0, pageSize: 10, totalElements: 0, totalPages: 0 }));
    await TestBed.configureTestingModule({
      imports: [Overview, StoreModule.forRoot({}), TranslateModule.forRoot()],
      providers: [
        OverviewStore,
        {
          provide: AuthorizationService,
          useValue: authorizationMock
        },
        {
          provide: UIInfoService,
          useValue: {
            getEligibleBusinessPartners,
            searchAuditCases
          }
        },
        { provide: AuditCaseLifecycleService, useValue: {} },
        { provide: QdDialogService, useValue: dialogService },
        provideRouter([])
      ]
    })
      .overrideComponent(Overview, {
        set: {
          template: `
            @if (isEmployee() && store.eligiblePartnersError()) {
              <p role="alert" data-test-id="overview-partners-error"></p>
              <button
                type="button"
                (click)="store.loadEligiblePartners()"
                data-test-id="overview-partners-retry"
              ></button>
            }
          `
        }
      })
      .compileComponents();
    routerMock = TestBed.inject(Router);
    jest.spyOn(routerMock, 'navigate').mockResolvedValue(true);
  });

  it('configures the employee columns and filters', () => {
    const fixture = TestBed.createComponent(Overview);
    fixture.detectChanges();

    expect(fixture.componentInstance.qdTableConfig().columns.map(column => column.column)).toEqual([
      'businessId',
      'status',
      'businessPartnerName',
      'lastAuditCase',
      'auditOn',
      'openActions',
      'auditOrigin',
      'legalBasis'
    ]);
    expect(fixture.componentInstance.qdTableConfig().pagination).toMatchObject({ connectWithRouter: true });
    expect(fixture.componentInstance.qdTableConfig().sort).toEqual({ connectWithRouter: true });
    expect(fixture.componentInstance.qdFilterConfig()).toMatchObject({
      connectWithRouter: true,
      outputLegacyQueryStringFormat: false
    });
    expect(fixture.componentInstance.qdFilterConfig().categories).toHaveLength(5);
    expect(
      fixture.componentInstance
        .qdFilterConfig()
        .categories.find(category => category.category === 'legalBasis')
        ?.items?.map(item => ({ item: item.item, i18n: item.i18n }))
    ).toEqual([
      { item: 'EMKG', i18n: 'i18n.overview.table.legalBasis.EMKG' },
      { item: 'GWG', i18n: 'i18n.overview.table.legalBasis.GWG' }
    ]);
    expect(
      fixture.componentInstance
        .qdFilterConfig()
        .categories.find(category => category.category === 'status')
        ?.items?.map(item => item.i18n)
    ).toEqual([
      'i18n.overview.table.status.PLANNING',
      'i18n.overview.table.status.REVIEWING_DOCUMENTS',
      'i18n.overview.table.status.AUDIT_ONGOING',
      'i18n.overview.table.status.CLOSED',
      'i18n.overview.table.status.CANCELED'
    ]);
    expect(
      fixture.componentInstance
        .qdFilterConfig()
        .categories.find(category => category.category === 'auditOrigin')
        ?.items?.map(item => item.i18n)
    ).toEqual([
      'i18n.overview.table.auditOrigin.MANUAL',
      'i18n.overview.table.auditOrigin.APPLICATION_NEW_REGISTRATION_MELTERS_LICENCE',
      'i18n.overview.table.auditOrigin.APPLICATION_NEW_REGISTRATION_ASSAYER_LICENCE',
      'i18n.overview.table.auditOrigin.APPLICATION_RENEWAL_MELTERS_LICENCE',
      'i18n.overview.table.auditOrigin.APPLICATION_DELETION_ASSAYERS_MARK',
      'i18n.overview.table.auditOrigin.APPLICATION_NEW_REGISTRATION_MELTERS_MARK'
    ]);
    expect(
      fixture.componentInstance.qdTableConfig().columns.find(column => column.column === 'auditOn')?.sort?.direction
    ).toBe(QdSortDirection.ASC);
    expect(
      fixture.componentInstance.qdTableConfig().columns.find(column => column.column === 'lastAuditCase')?.sort
    ).toEqual({});
    expect(
      fixture.componentInstance.qdTableConfig().columns.find(column => column.column === 'openActions')?.sort
    ).toEqual({});
  });

  it('configures the business partner table without employee filters', () => {
    authorizationMock.isAuthorizedAsEmployee.mockReturnValue(of(false));

    const fixture = TestBed.createComponent(Overview);
    fixture.detectChanges();

    expect(fixture.componentInstance.qdTableConfig().columns.map(column => column.column)).toEqual([
      'businessId',
      'auditOn',
      'status',
      'openActions'
    ]);
    expect(fixture.componentInstance.qdTableConfig().pagination).toMatchObject({ connectWithRouter: true });
    expect(fixture.componentInstance.qdTableConfig().sort).toEqual({ connectWithRouter: true });
    expect(fixture.componentInstance.qdFilterConfig().categories).toEqual([]);
    expect(fixture.componentInstance.qdTableConfig().columns[1].sort?.direction).toBe(QdSortDirection.DESC);
  });

  it('givenEmployeeReadAndCreateRoles_whenViewingOverview_thenShowsCreateAction', (): void => {
    const fixture = TestBed.createComponent(Overview);
    fixture.detectChanges();
    expect(fixture.componentInstance.qdPageConfig()).toMatchObject({
      pageTypeConfig: {
        customActions: [{ label: { i18n: 'i18n.overview.create.title' }, handler: expect.any(Function) }]
      }
    });
  });

  it.each([
    { employee: false, actions: ['UPLOAD_DOCUMENTS'], label: 'Dokumente notwendig' },
    { employee: true, actions: ['REVIEW_DOCUMENTS'], label: 'Dokumente hochgeladen' },
    { employee: true, actions: ['CONFIRM_PROPOSED_DATES', 'REVIEW_DOCUMENTS'], label: 'Dokumente hochgeladen' },
    { employee: false, actions: [], label: null },
    { employee: true, actions: [], label: null }
  ])(
    'should resolve document chip data for actor $employee and actions $actions',
    async ({ employee, actions, label }) => {
      authorizationMock.isAuthorizedAsEmployee.mockReturnValue(of(employee));
      const translations = TestBed.inject(TranslateService);
      translations.setTranslation('de', de);
      translations.use('de');
      searchAuditCases.mockReturnValue(
        of({
          content: [
            {
              id: 'audit-id',
              businessId: 'audit',
              status: AuditStatus.ReviewingDocuments,
              businessPartnerName: 'Partner',
              auditOrigin: AuditOrigin.Manual,
              legalBasis: LegalBasis.Emkg,
              openActions: actions.map(openActionKey => ({ openActionKey }))
            }
          ],
          pageNumber: 0,
          pageSize: 10,
          totalElements: 1,
          totalPages: 1
        })
      );
      const fixture = TestBed.createComponent(Overview);
      fixture.detectChanges();
      // jsdom has no table viewport dimensions; verify the resolver and cell configuration here.
      const resolver = fixture.debugElement.injector.get(
        QD_TABLE_DATA_RESOLVER_TOKEN
      ) as unknown as QdTableDataResolver<OverviewColumn>;
      const rows = await firstValueFrom(resolver.resolve({ page: 0, size: 10 }));
      const column = fixture.componentInstance.qdTableConfig().columns.find(item => item.column === 'openActions');
      if (column?.type !== 'chip') throw new Error('Expected the actions chip column');
      expect(rows.data[0].openActions).toEqual(actions);
      expect(column.options?.isTranslated).toBe(true);
      if (label) {
        const key = employee ? 'REVIEW_DOCUMENTS' : 'UPLOAD_DOCUMENTS';
        expect(translations.instant(`i18n.overview.table.openActions.${key}`)).toBe(label);
        expect(column.options?.state?.[key]).toBe(employee ? 'positive' : 'warning');
      }
    }
  );

  it.each([
    [true, false],
    [false, true],
    [false, false]
  ])(
    'givenMissingReadOrCreateRole_whenViewingOverview_thenHidesCreateAction (%s,%s)',
    (read: boolean, create: boolean): void => {
      authorizationMock.isAuthorizedAsEmployee.mockReturnValue(of(read));
      authorizationMock.canCreateAuditCase.mockReturnValue(of(create));
      const fixture = TestBed.createComponent(Overview);
      fixture.detectChanges();
      expect(fixture.componentInstance.qdPageConfig()).toMatchObject({ pageTypeConfig: { customActions: [] } });
      fixture.componentInstance['openCreateDialog']();
      expect(dialogService.open).not.toHaveBeenCalled();
      if (!read) {
        expect(getEligibleBusinessPartners).not.toHaveBeenCalled();
        expect(fixture.componentInstance.qdTableConfig().secondaryActions).toBeUndefined();
      }
    }
  );

  it('givenEmployeeReadRole_whenOverviewLoads_thenLoadsEligiblePartnersAndConfiguresSearchablePartnerDropdown', (): void => {
    const fixture = TestBed.createComponent(Overview);
    fixture.detectChanges();
    expect(getEligibleBusinessPartners).toHaveBeenCalledTimes(1);
    expect(fixture.componentInstance.qdFilterConfig().categories[0]).toMatchObject({
      category: 'businessPartnerId',
      type: 'singleSelect',
      filter: true,
      items: [{ item: '1000131412', i18n: 'Gold AG' }]
    });
  });

  it('givenCreateAction_whenDialogSucceeds_thenOpensDialogAndNavigatesToReturnedCaseId', (): void => {
    dialogService.open.mockReturnValue({ closed: of('created-uuid') });
    const fixture = TestBed.createComponent(Overview);
    fixture.detectChanges();
    fixture.componentInstance['openCreateDialog']();
    expect(dialogService.open).toHaveBeenCalledWith(
      CreateManualAuditCaseDialog,
      expect.objectContaining({
        title: { i18n: 'i18n.overview.create.title' },
        injector: expect.anything()
      })
    );
    expect(routerMock.navigate).toHaveBeenCalledWith(['views/audit-case/created-uuid']);
  });

  it('givenCanceledCreate_whenDialogCloses_thenDoesNotNavigate', (): void => {
    const fixture = TestBed.createComponent(Overview);
    fixture.detectChanges();
    fixture.componentInstance['openCreateDialog']();
    expect(routerMock.navigate).not.toHaveBeenCalled();
  });

  it('givenRegisterUnavailable_whenOverviewLoads_thenShowsPartnerFilterErrorAndKeepsAuditTableUsable', (): void => {
    getEligibleBusinessPartners.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 503 })));
    const fixture = TestBed.createComponent(Overview);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[data-test-id="overview-partners-error"]')).toBeTruthy();
    expect(fixture.componentInstance.qdTableConfig().pagination).toMatchObject({ connectWithRouter: true });
    getEligibleBusinessPartners.mockReturnValue(of([]));
    fixture.nativeElement.querySelector('[data-test-id="overview-partners-retry"]').click();
    fixture.detectChanges();
    expect(getEligibleBusinessPartners).toHaveBeenCalledTimes(2);
    expect(fixture.nativeElement.querySelector('[data-test-id="overview-partners-error"]')).toBeNull();
  });

  it.each([true, false])(
    'givenDeleteDialogResult_whenDialogCloses_thenRefreshesOnlyAfterSuccess (%s)',
    (success: boolean): void => {
      const closed = new Subject<boolean>();
      dialogService.open.mockReturnValue({ closed });
      const fixture = TestBed.createComponent(Overview);
      fixture.detectChanges();
      const refresh = jest.fn();
      const subscription = fixture.componentInstance.qdTableConfig().refresh?.subscribe(refresh);
      const row: TestOverviewTableRow = {
        auditCaseId: 'audit-uuid',
        businessId: 'PMAC-id',
        businessPartnerName: 'Gold AG',
        lastAuditCase: '',
        auditOn: '',
        status: 'PLANNING',
        auditOrigin: 'MANUAL',
        legalBasis: 'EMKG',
        openActions: ['SCHEDULE_AUDIT']
      };
      fixture.componentInstance
        .qdTableConfig()
        .secondaryActions?.[0].handler?.({ rowData: row, index: 0, type: 'delete' });
      expect(dialogService.open).toHaveBeenCalledWith(
        DeleteAuditCaseDialog,
        expect.objectContaining({
          data: { auditCaseId: 'audit-uuid' },
          title: { i18n: 'i18n.deleteAudit.title' }
        })
      );
      expect(refresh).not.toHaveBeenCalled();
      closed.next(success);
      expect(refresh).toHaveBeenCalledTimes(success ? 1 : 0);
      expect(routerMock.navigate).not.toHaveBeenCalled();
      subscription?.unsubscribe();
    }
  );

  it('givenEmployeeWithoutDeleteRole_whenViewingDeleteAction_thenDisablesDeleteAndDoesNotOpenDialog', (): void => {
    authorizationMock.canDeleteAuditCase.mockReturnValue(of(false));
    const fixture = TestBed.createComponent(Overview);
    fixture.detectChanges();
    const row: TestOverviewTableRow = {
      auditCaseId: 'audit-uuid',
      businessId: 'PMAC-id',
      businessPartnerName: 'Gold AG',
      lastAuditCase: '',
      auditOn: '',
      status: 'PLANNING',
      auditOrigin: 'MANUAL',
      legalBasis: 'EMKG',
      openActions: ['SCHEDULE_AUDIT']
    };
    const action = fixture.componentInstance.qdTableConfig().secondaryActions?.[0];
    expect(typeof action?.isDisabled === 'function' && action.isDisabled(row)).toBe(true);
    action?.handler?.({ rowData: row, index: 0, type: 'delete' });
    expect(dialogService.open).not.toHaveBeenCalled();
  });
  it('navigates to the selected audit case on row click', () => {
    const fixture = TestBed.createComponent(Overview);
    fixture.detectChanges();

    const primaryAction = fixture.componentInstance.qdTableConfig().primaryAction;
    const rowData: TestOverviewTableRow = {
      uid: 'audit-case-id',
      auditCaseId: 'audit-case-id',
      businessId: 'business-id',
      status: 'PLANNING',
      businessPartnerName: 'Partner',
      lastAuditCase: [],
      auditOn: '',
      openActions: [],
      auditOrigin: 'MANUAL',
      legalBasis: 'EMKG'
    };
    primaryAction?.handler?.({
      rowData,
      index: 0
    });

    expect(routerMock.navigate).toHaveBeenCalledWith(['views/audit-case/audit-case-id']);
  });

  it('given a Quadrel direct link context when clicking the last audit link then navigates to the previous audit case', () => {
    const fixture = TestBed.createComponent(Overview);
    fixture.detectChanges();
    const lastAuditColumn = fixture.componentInstance
      .qdTableConfig()
      .columns.find(column => column.column === 'lastAuditCase');
    const rowData: TestOverviewTableRow & { lastAuditCaseId: string } = {
      uid: 'current-audit-id',
      auditCaseId: 'current-audit-id',
      lastAuditCaseId: 'previous-audit-id',
      businessId: 'business-id',
      status: 'PLANNING',
      businessPartnerName: 'Partner',
      lastAuditCase: '2025-01-01',
      auditOn: '',
      openActions: [],
      auditOrigin: 'MANUAL',
      legalBasis: 'EMKG'
    };

    if (lastAuditColumn?.type === 'link') {
      lastAuditColumn.options?.handler?.({
        ...rowData,
        index: 0,
        selectedValue: rowData.lastAuditCase
      });
    }

    expect(routerMock.navigate).toHaveBeenCalledWith(['views/audit-case/previous-audit-id']);
  });

  it('given a row without a last audit case when clicking the last audit link then does not navigate', () => {
    const fixture = TestBed.createComponent(Overview);
    fixture.detectChanges();
    const lastAuditColumn = fixture.componentInstance
      .qdTableConfig()
      .columns.find(column => column.column === 'lastAuditCase');
    const rowData: TestOverviewTableRow = {
      uid: 'current-audit-id',
      auditCaseId: 'current-audit-id',
      businessId: 'business-id',
      status: 'PLANNING',
      businessPartnerName: 'Partner',
      lastAuditCase: '',
      auditOn: '',
      openActions: [],
      auditOrigin: 'MANUAL',
      legalBasis: 'EMKG'
    };

    if (lastAuditColumn?.type === 'link') {
      lastAuditColumn.options?.handler?.({
        ...rowData,
        index: 0,
        selectedValue: rowData.lastAuditCase
      });
    }

    expect(routerMock.navigate).not.toHaveBeenCalled();
  });

  it('enables the delete action only for an unscheduled manual planning case', () => {
    const fixture = TestBed.createComponent(Overview);
    fixture.detectChanges();
    const deleteAction = fixture.componentInstance.qdTableConfig().secondaryActions?.[0];
    const isDisabled = deleteAction?.isDisabled;
    expect(typeof isDisabled).toBe('function');
    if (typeof isDisabled !== 'function') {
      return;
    }

    const matchingRow: TestOverviewTableRow = {
      uid: 'matching',
      auditCaseId: 'matching',
      businessId: 'business-id',
      status: 'PLANNING',
      businessPartnerName: 'Partner',
      lastAuditCase: '',
      auditOn: '',
      openActions: ['SCHEDULE_AUDIT'],
      auditOrigin: 'MANUAL',
      legalBasis: 'EMKG'
    };
    const scheduledRow: TestOverviewTableRow = {
      ...matchingRow,
      uid: 'scheduled',
      auditCaseId: 'scheduled',
      auditOn: '2026-10-01',
      openActions: []
    };
    const applicationRow: TestOverviewTableRow = {
      ...matchingRow,
      uid: 'application',
      auditCaseId: 'application',
      auditOrigin: 'APPLICATION_NEW_REGISTRATION_MELTERS_LICENCE'
    };
    const reviewingRow: TestOverviewTableRow = {
      ...matchingRow,
      uid: 'reviewing',
      auditCaseId: 'reviewing',
      status: 'REVIEWING_DOCUMENTS'
    };
    const otherActionRow: TestOverviewTableRow = {
      ...matchingRow,
      uid: 'other-action',
      auditCaseId: 'other-action',
      openActions: ['CONFIRM_PROPOSED_DATES']
    };

    expect(isDisabled(matchingRow)).toBe(false);
    expect(isDisabled(scheduledRow)).toBe(true);
    expect(isDisabled(applicationRow)).toBe(true);
    expect(isDisabled(reviewingRow)).toBe(true);
    expect(isDisabled(otherActionRow)).toBe(true);
  });

  it('given an Overview row without an audit date when rendering then leaves the date empty without a RangeError', async () => {
    searchAuditCases.mockReturnValue(
      of({
        content: [
          {
            id: 'audit-id',
            businessId: 'business-id',
            status: AuditStatus.Planning,
            businessPartnerName: 'Partner',
            auditOrigin: AuditOrigin.Manual,
            legalBasis: LegalBasis.Emkg,
            openActions: []
          }
        ],
        pageNumber: 0,
        pageSize: 10,
        totalElements: 1,
        totalPages: 1
      })
    );
    const errorSpy = jest.spyOn(console, 'error').mockImplementation();

    try {
      const fixture = TestBed.createComponent(Overview);
      expect(() => fixture.detectChanges()).not.toThrow();
      await fixture.whenStable();
      fixture.detectChanges();

      const consoleErrors: string = errorSpy.mock.calls.flat().join(' ');
      expect(consoleErrors).not.toContain('Invalid time value');
    } finally {
      errorSpy.mockRestore();
    }
  });
});
