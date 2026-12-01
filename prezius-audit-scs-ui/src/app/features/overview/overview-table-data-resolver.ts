import { Injectable, inject } from '@angular/core';
import {
  QdFilterPostBodyData,
  QdTableDataResolver,
  QdTableDataResolverProps,
  QdTableDataRow,
  QdTableResolvedData
} from '@quadrel-enterprise-ui/framework';
import { map, Observable, of } from 'rxjs';
import { AuditCaseListItemDto, AuditOrigin, GetAuditCasesPageResponseDto, OpenActionDto } from '../../modules/openapi';
import { OverviewColumn, OverviewSearchParameters, OverviewStore } from './overview.store';

export type OverviewTableRow = Omit<QdTableDataRow<OverviewColumn>, 'auditOn'> & {
  readonly auditCaseId: string;
  readonly lastAuditCaseId?: string;
  readonly auditOn: string | null;
};

type OverviewTableResolvedData = Omit<QdTableResolvedData<OverviewColumn>, 'data'> & {
  readonly data: OverviewTableRow[];
};

@Injectable()
export class OverviewTableDataResolver implements QdTableDataResolver<OverviewColumn> {
  private readonly overviewStore = inject(OverviewStore);

  resolve(props: QdTableDataResolverProps<OverviewColumn>): Observable<QdTableResolvedData<OverviewColumn>> {
    const page: number = props.page ?? 0;
    const size: number = props.size ?? 0;
    const filter: QdFilterPostBodyData = props.filter ?? {
      uid: 'audit-case-overview-filter',
      categories: []
    };
    const sort = props.sort ?? [];

    if (!size) {
      return of(
        this.toQdTableResolvedData({
          data: [],
          page: 0,
          size: 0,
          totalElements: 0
        })
      );
    }

    const searchParameters: OverviewSearchParameters = {
      filter,
      page,
      size,
      sort
    };
    return this.overviewStore.searchAuditCases(searchParameters).pipe(
      map((response: GetAuditCasesPageResponseDto) => {
        const data: OverviewTableRow[] = (response.content ?? []).map((item: AuditCaseListItemDto) =>
          this.mapToTableRow(item)
        );
        return this.toQdTableResolvedData({
          data,
          page: response.pageNumber ?? 0,
          size: response.pageSize ?? size,
          totalElements: response.totalElements ?? 0
        });
      })
    );
  }

  private mapToTableRow(item: AuditCaseListItemDto): OverviewTableRow {
    return {
      uid: item.id,
      auditCaseId: item.id,
      businessId: item.businessId,
      status: item.status,
      businessPartnerName: item.businessPartnerName,
      lastAuditCase: item.lastAuditCase?.auditOn ?? '',
      lastAuditCaseId: item.lastAuditCase?.id,
      auditOn: item.auditOn ?? null,
      openActions: (item.openActions ?? []).map((action: OpenActionDto) => action.openActionKey),
      auditOrigin: this.auditOriginKey(item),
      legalBasis: item.legalBasis
    };
  }

  private auditOriginKey(item: AuditCaseListItemDto): string {
    if (item.auditOrigin === AuditOrigin.Manual) {
      return AuditOrigin.Manual;
    }
    if (item.auditOrigin === AuditOrigin.Application) {
      if (!item.applicationType || !item.registrationDetailType) {
        throw new Error(
          `Audit case ${item.id} with origin ${AuditOrigin.Application} requires applicationType and registrationDetailType`
        );
      }
      return `${AuditOrigin.Application}_${item.applicationType}_${item.registrationDetailType}`;
    }
    return item.auditOrigin;
  }

  private toQdTableResolvedData(data: OverviewTableResolvedData): QdTableResolvedData<OverviewColumn> {
    return {
      ...data,
      data: data.data as QdTableDataRow<OverviewColumn>[]
    };
  }
}
