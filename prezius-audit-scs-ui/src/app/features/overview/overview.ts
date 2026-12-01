import { CommonModule } from '@angular/common';
import { Component, computed, DestroyRef, effect, inject, Injector, untracked, ViewContainerRef } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import {
  QdFilterConfigData,
  QdButtonModule,
  QdDialogService,
  QdDialogSize,
  QdPageConfig,
  QdPageModule,
  QdSectionConfig,
  QdSectionModule,
  QdSortDirection,
  QdTableConfig,
  QdTableDataRow,
  QdTableModule,
  QD_TABLE_DATA_RESOLVER_TOKEN
} from '@quadrel-enterprise-ui/framework';
import { TranslateModule } from '@ngx-translate/core';
import { Subject } from 'rxjs';
import { AuditStatus, EligibleBusinessPartnerDto, LegalBasis } from '../../modules/openapi';
import { AppPaths } from '../../app-routing-paths';
import { AuthorizationService } from '../../shared/services/authorization.service';
import { OverviewColumn, OverviewStore } from './overview.store';
import { OverviewTableDataResolver, OverviewTableRow } from './overview-table-data-resolver';
import { CreateManualAuditCaseDialog } from './dialog/create-manual-audit-case/create-manual-audit-case-dialog';
import { DeleteAuditCaseDialog } from '../audit-case-detail/dialog/delete-audit-case/delete-audit-case-dialog';

@Component({
  selector: 'app-overview',
  templateUrl: './overview.html',
  styleUrls: ['./overview.scss'],
  standalone: true,
  imports: [CommonModule, QdButtonModule, QdPageModule, QdSectionModule, QdTableModule, TranslateModule],
  providers: [{ provide: QD_TABLE_DATA_RESOLVER_TOKEN, useClass: OverviewTableDataResolver }]
})
export class Overview {
  private readonly authorizationService = inject(AuthorizationService);
  private readonly router = inject(Router);
  private readonly dialogService = inject(QdDialogService);
  private readonly injector = inject(Injector);
  private readonly viewContainerRef = inject(ViewContainerRef);
  private readonly destroyRef = inject(DestroyRef);
  private readonly tableRefresh = new Subject<number | undefined>();
  protected readonly store = inject(OverviewStore);

  readonly isEmployee = toSignal(this.authorizationService.isAuthorizedAsEmployee(), { initialValue: false });
  private readonly hasCreateRole = toSignal(this.authorizationService.canCreateAuditCase(), { initialValue: false });
  private readonly hasDeleteRole = toSignal(this.authorizationService.canDeleteAuditCase(), { initialValue: false });

  readonly qdPageConfig = computed<QdPageConfig>(() => ({
    title: { i18n: 'i18n.overview.title' },
    pageType: 'overview',
    pageTypeConfig: {
      customActions:
        this.isEmployee() && this.hasCreateRole()
          ? [{ label: { i18n: 'i18n.overview.create.title' }, handler: (): void => this.openCreateDialog() }]
          : []
    }
  }));

  constructor() {
    effect((): void => {
      if (
        this.isEmployee() &&
        !this.store.eligiblePartnersLoaded() &&
        !this.store.eligiblePartnersError() &&
        !untracked((): boolean => this.store.eligiblePartnersLoading())
      ) {
        this.store.loadEligiblePartners();
      }
    });
  }

  readonly qdSectionConfig: QdSectionConfig = {
    title: { i18n: 'i18n.overview.section.title' }
  };

  readonly qdFilterConfig = computed<QdFilterConfigData>(() => ({
    uid: 'audit-case-overview-filter',
    connectWithRouter: true,
    outputLegacyQueryStringFormat: false,
    emitOutputsInitially: true,
    categories: this.isEmployee()
      ? [
          {
            category: 'businessPartnerId',
            type: 'singleSelect',
            filter: true,
            i18n: 'i18n.overview.filter.businessPartnerId',
            items: this.store.eligiblePartners().map((partner: EligibleBusinessPartnerDto) => ({
              item: partner.businessPartnerId,
              i18n: partner.name
            }))
          },
          {
            category: 'status',
            type: 'multiSelect',
            i18n: 'i18n.overview.filter.status',
            items: Object.values(AuditStatus).map(status => ({
              item: status,
              i18n: this.tableValueI18n('status', status)
            }))
          },
          {
            category: 'businessId',
            type: 'freeText',
            i18n: 'i18n.overview.filter.businessId',
            items: []
          },
          {
            category: 'auditOrigin',
            type: 'multiSelect',
            i18n: 'i18n.overview.filter.auditOrigin',
            items: [
              {
                item: 'MANUAL',
                i18n: this.tableValueI18n('auditOrigin', 'MANUAL')
              },
              {
                item: 'APPLICATION_NEW_REGISTRATION_MELTERS_LICENCE',
                i18n: this.tableValueI18n('auditOrigin', 'APPLICATION_NEW_REGISTRATION_MELTERS_LICENCE')
              },
              {
                item: 'APPLICATION_NEW_REGISTRATION_ASSAYER_LICENCE',
                i18n: this.tableValueI18n('auditOrigin', 'APPLICATION_NEW_REGISTRATION_ASSAYER_LICENCE')
              },
              {
                item: 'APPLICATION_RENEWAL_MELTERS_LICENCE',
                i18n: this.tableValueI18n('auditOrigin', 'APPLICATION_RENEWAL_MELTERS_LICENCE')
              },
              {
                item: 'APPLICATION_DELETION_ASSAYERS_MARK',
                i18n: this.tableValueI18n('auditOrigin', 'APPLICATION_DELETION_ASSAYERS_MARK')
              },
              {
                item: 'APPLICATION_NEW_REGISTRATION_MELTERS_MARK',
                i18n: this.tableValueI18n('auditOrigin', 'APPLICATION_NEW_REGISTRATION_MELTERS_MARK')
              }
            ]
          },
          {
            category: 'legalBasis',
            type: 'multiSelect',
            i18n: 'i18n.overview.filter.legalBasis',
            items: Object.values(LegalBasis).map(legalBasis => ({
              item: legalBasis,
              i18n: this.tableValueI18n('legalBasis', legalBasis)
            }))
          }
        ]
      : []
  }));

  readonly qdTableConfig = computed<QdTableConfig<OverviewColumn>>(() =>
    this.isEmployee() ? this.createEmployeeTableConfig() : this.createBusinessPartnerTableConfig()
  );

  private createEmployeeTableConfig(): QdTableConfig<OverviewColumn> {
    return {
      uid: 'audit-case-overview-employee',
      refresh: this.tableRefresh.asObservable(),
      columns: [
        { column: 'businessId', type: 'text', sort: {} },
        { column: 'status', type: 'text', options: { isTranslated: true }, sort: {} },
        { column: 'businessPartnerName', type: 'text', sort: {} },
        {
          column: 'lastAuditCase',
          type: 'link',
          options: { handler: params => this.openLastAuditCase(params) },
          sort: {}
        },
        {
          column: 'auditOn',
          type: 'date',
          options: { format: 'short', hasTime: false },
          sort: { direction: QdSortDirection.ASC }
        },
        this.openActionsColumn(),
        { column: 'auditOrigin', type: 'text', options: { isTranslated: true }, sort: {} },
        { column: 'legalBasis', type: 'text', options: { isTranslated: true }, sort: {} }
      ],
      i18ns: 'i18n.overview.table',
      sort: { connectWithRouter: true },
      pagination: { pageSizeDefault: 10, pageSizes: [10, 25, 50], connectWithRouter: true },
      primaryAction: {
        handler: ({ rowData }) => this.openAuditCase(rowData as OverviewTableRow),
        highlightOnRevisit: true
      },
      secondaryActions: [
        {
          type: 'delete',
          isDisabled: rowData => !this.canDelete(rowData),
          handler: ({ rowData }): void => this.openDeleteDialog(rowData as OverviewTableRow)
        }
      ],
      trackRowBy: row => row.uid ?? '',
      whichColumnFillsWidth: 'main',
      mainColumn: 'businessId'
    };
  }

  private createBusinessPartnerTableConfig(): QdTableConfig<OverviewColumn> {
    return {
      uid: 'audit-case-overview-business-partner',
      columns: [
        { column: 'businessId', type: 'text', sort: {} },
        {
          column: 'auditOn',
          type: 'date',
          options: { format: 'short', hasTime: false },
          sort: { direction: QdSortDirection.DESC }
        },
        { column: 'status', type: 'text', options: { isTranslated: true }, sort: {} },
        this.openActionsColumn()
      ],
      i18ns: 'i18n.overview.table',
      sort: { connectWithRouter: true },
      pagination: { pageSizeDefault: 10, pageSizes: [10, 25, 50], connectWithRouter: true },
      primaryAction: {
        handler: ({ rowData }) => this.openAuditCase(rowData as OverviewTableRow),
        highlightOnRevisit: true
      },
      trackRowBy: row => row.uid ?? '',
      whichColumnFillsWidth: 'main',
      mainColumn: 'businessId'
    };
  }

  private openActionsColumn(): QdTableConfig<OverviewColumn>['columns'][number] {
    return {
      column: 'openActions',
      type: 'chip',
      options: {
        isTranslated: true,
        state: {
          UPLOAD_DOCUMENTS: 'warning',
          REVIEW_DOCUMENTS: 'positive',
          SCHEDULE_AUDIT: 'neutral',
          CONFIRM_PROPOSED_DATES: 'neutral',
          RESPOND_TO_DATE_REQUEST: 'neutral'
        }
      },
      sort: {}
    };
  }

  private openAuditCase(rowData: OverviewTableRow): void {
    if (typeof rowData.auditCaseId === 'string') {
      void this.router.navigate([AppPaths.AuditCaseDetail.replace(':auditCaseId', rowData.auditCaseId)]);
    }
  }

  private canDelete(rowData: Pick<QdTableDataRow<OverviewColumn>, 'auditOrigin' | 'status' | 'openActions'>): boolean {
    const openActions = rowData.openActions;
    return (
      this.isEmployee() &&
      this.hasDeleteRole() &&
      rowData.auditOrigin === 'MANUAL' &&
      rowData.status === 'PLANNING' &&
      Array.isArray(openActions) &&
      openActions.includes('SCHEDULE_AUDIT')
    );
  }

  private openCreateDialog(): void {
    if (!this.isEmployee() || !this.hasCreateRole()) {
      return;
    }
    const dialogRef = this.dialogService.open(CreateManualAuditCaseDialog, {
      title: { i18n: 'i18n.overview.create.title' },
      dialogSize: QdDialogSize.Default,
      injector: this.injector,
      viewContainerRef: this.viewContainerRef
    });
    dialogRef.closed.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((id: unknown): void => {
      if (typeof id === 'string') {
        void this.router.navigate([AppPaths.AuditCaseDetail.replace(':auditCaseId', id)]);
      }
    });
  }

  private openDeleteDialog(rowData: OverviewTableRow): void {
    if (!this.canDelete(rowData) || typeof rowData.auditCaseId !== 'string') {
      return;
    }
    const dialogRef = this.dialogService.open(DeleteAuditCaseDialog, {
      title: { i18n: 'i18n.deleteAudit.title' },
      dialogSize: QdDialogSize.Default,
      data: { auditCaseId: rowData.auditCaseId },
      injector: this.injector,
      viewContainerRef: this.viewContainerRef
    });
    dialogRef.closed.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((result: unknown): void => {
      if (result === true) {
        this.tableRefresh.next(undefined);
      }
    });
  }

  private tableValueI18n(column: 'status' | 'auditOrigin' | 'legalBasis', value: string): string {
    return `i18n.overview.table.${column}.${value}`;
  }

  private openLastAuditCase(params: unknown): void {
    const rowData: OverviewTableRow | null = this.extractRowData(params);
    const lastAuditCaseId: string | undefined = rowData?.lastAuditCaseId;
    if (lastAuditCaseId) {
      void this.router.navigate([AppPaths.AuditCaseDetail.replace(':auditCaseId', lastAuditCaseId)]);
    }
  }

  private extractRowData(params: unknown): OverviewTableRow | null {
    if (typeof params !== 'object' || params === null) {
      return null;
    }
    const rowData: unknown = 'rowData' in params ? params.rowData : params;
    return typeof rowData === 'object' && rowData !== null ? (rowData as OverviewTableRow) : null;
  }
}
