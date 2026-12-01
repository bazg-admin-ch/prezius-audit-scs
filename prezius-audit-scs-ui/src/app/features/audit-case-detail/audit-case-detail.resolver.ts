import { inject, Injectable, Injector } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { QdPageObjectResolver } from '@quadrel-enterprise-ui/framework';
import { toObservable } from '@angular/core/rxjs-interop';
import { combineLatest, filter, map, Observable } from 'rxjs';
import { AuditCaseDetailDto } from '../../modules/openapi';
import { AuditCaseDetailStore } from './audit-case-detail.store';

export type AuditCaseDetailPageObject = Partial<AuditCaseDetailDto> & {
  businessPartnerName: string;
};

@Injectable()
export class AuditCaseDetailResolver implements QdPageObjectResolver<AuditCaseDetailPageObject> {
  private readonly activeRoute = inject(ActivatedRoute);
  private readonly detailStore = inject(AuditCaseDetailStore);
  private readonly injector = inject(Injector);

  resolve(): Observable<AuditCaseDetailPageObject> {
    const auditCaseId: string = this.activeRoute.snapshot.paramMap.get('auditCaseId') ?? '';
    this.detailStore.setAuditCaseId(auditCaseId);
    this.detailStore.loadDetail();
    this.detailStore.loadActions();
    this.detailStore.loadBanner();

    return combineLatest([
      toObservable(this.detailStore.detail, { injector: this.injector }),
      toObservable(this.detailStore.detailError, { injector: this.injector })
    ]).pipe(
      filter(([detail, detailError]) => detail !== null || detailError !== null),
      map(([detail]): AuditCaseDetailPageObject =>
        detail
          ? {
              ...detail,
              businessPartnerName: detail.businessPartner.name
            }
          : { businessPartnerName: '' }
      )
    );
  }
}
