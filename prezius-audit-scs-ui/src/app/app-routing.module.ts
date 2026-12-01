import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { QdApplicationRoleFilter, QdAuthorizationGuard, QdRoleFilter } from '@quadrel-enterprise-ui/auth';
import { qdBackToOverview } from '@quadrel-enterprise-ui/framework';
import { AppPaths } from './app-routing-paths';
import { ForbiddenPage } from './features/forbidden-page/forbidden-page';
import { Layout } from './features/layout/layout';
import { OverviewStore } from './features/overview/overview.store';
import { overviewEligiblePartnersResolver } from './features/overview/overview-eligible-partners.resolver';
import { AuditCaseDetailStore } from './features/audit-case-detail/audit-case-detail.store';
import { authConfig } from '../environments/environment';

const readQdRoleFilter: QdRoleFilter = {
  system: authConfig.systemName,
  resource: 'auditcase',
  operation: 'read'
};

export const appRoutes: Routes = [
  {
    path: AppPaths.Forbidden,
    component: ForbiddenPage
  },
  {
    path: '',
    component: Layout,
    canActivate: [QdAuthorizationGuard],
    children: [
      {
        path: AppPaths.Overview,
        canActivate: [QdAuthorizationGuard],
        data: {
          roleFilter: [QdApplicationRoleFilter.hasRole(readQdRoleFilter)]
        },
        resolve: { eligiblePartners: overviewEligiblePartnersResolver },
        providers: [OverviewStore],
        loadComponent: () => import('./features/overview/overview').then(m => m.Overview)
      },
      {
        path: AppPaths.AuditCaseDetail,
        canActivate: [QdAuthorizationGuard],
        data: {
          roleFilter: [QdApplicationRoleFilter.hasRole(readQdRoleFilter)],
          previousHref: qdBackToOverview(`/${AppPaths.Overview}`)
        },
        providers: [AuditCaseDetailStore],
        loadComponent: () => import('./features/audit-case-detail/audit-case-detail').then(m => m.AuditCaseDetail)
      },
      {
        path: '',
        redirectTo: AppPaths.Overview,
        pathMatch: 'full'
      }
    ]
  },
  {
    path: '**',
    redirectTo: AppPaths.Overview
  }
];

@NgModule({
  imports: [RouterModule.forRoot(appRoutes)],
  exports: [RouterModule]
})
export class AppRoutingModule {}
