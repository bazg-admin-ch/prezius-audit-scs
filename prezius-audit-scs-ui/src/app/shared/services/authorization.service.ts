import { inject, Injectable } from '@angular/core';
import { QdApplicationRoleFilter, QdAuthorizationService, QdRoleFilter } from '@quadrel-enterprise-ui/auth';
import { Observable, combineLatest, map } from 'rxjs';
import { authConfig } from '../../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class AuthorizationService {
  private readonly qdAuthorizationService = inject(QdAuthorizationService);

  getAuthorizedBusinessPartnerId(): Observable<string | null> {
    return this.qdAuthorizationService
      .getPartnersMatchingRole(this.auditCaseRoleFilter())
      .pipe(map((businessPartnerIds: string[]) => (businessPartnerIds.length === 1 ? businessPartnerIds[0] : null)));
  }

  isAuthorizedAsEmployee(): Observable<boolean> {
    return this.hasGlobalAuditCaseRole('read');
  }

  canCreateAuditCase(): Observable<boolean> {
    return this.hasGlobalAuditCaseRole('create');
  }

  canDeleteAuditCase(): Observable<boolean> {
    return this.hasGlobalAuditCaseRole('delete');
  }

  private hasGlobalAuditCaseRole(operation: 'read' | 'create' | 'delete'): Observable<boolean> {
    return this.qdAuthorizationService.hasRoleForAllPartners(
      QdApplicationRoleFilter.hasRoleForAllPartners({ ...this.auditCaseRoleFilter(), operation })
    );
  }

  isAuthorized(): Observable<boolean> {
    return combineLatest([this.isAuthorizedAsEmployee(), this.getAuthorizedBusinessPartnerId()]).pipe(
      map(
        ([authorizedAsEmployee, authorizedBusinessPartnerId]: [boolean, string | null]) =>
          authorizedAsEmployee || authorizedBusinessPartnerId !== null
      )
    );
  }

  private auditCaseRoleFilter(): QdRoleFilter {
    return {
      system: authConfig.systemName,
      resource: 'auditcase',
      operation: 'read'
    };
  }
}
