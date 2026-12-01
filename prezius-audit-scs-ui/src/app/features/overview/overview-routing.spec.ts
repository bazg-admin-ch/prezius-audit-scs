import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { Component, DebugElement, NO_ERRORS_SCHEMA } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { NavigationEnd, Router, Routes, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { StoreModule } from '@ngrx/store';
import { TranslateModule } from '@ngx-translate/core';
import {
  QdAuthenticationService,
  QdAuthorizationGuard,
  QdAuthorizationService,
  QdConfigService
} from '@quadrel-enterprise-ui/auth';
import {
  QdDialogAuthSessionEndService,
  QdFilterComponent,
  QdFilterService,
  QdFrameworkModule,
  QdShellConfig,
  QdShellModule,
  QdTableDataRow
} from '@quadrel-enterprise-ui/framework';
import { filter, firstValueFrom, Observable, of, Subject, take } from 'rxjs';
import { appRoutes } from '../../app-routing.module';
import { AppPaths } from '../../app-routing-paths';
import {
  AuditCaseLifecycleService,
  AuditCaseListItemDto,
  AuditOrigin,
  AuditStatus,
  EligibleBusinessPartnerDto,
  GetAuditCasesPageResponseDto,
  LegalBasis,
  UIInfoService
} from '../../modules/openapi';
import { AuthorizationService } from '../../shared/services/authorization.service';
import { FeatureFlagStore } from '../../shared/store/feature-flag.store';
import { appEnvironment } from '../../../environments/environment';
import { Overview } from './overview';
import { OverviewColumn, OverviewStore } from './overview.store';

const overviewPath = `/${AppPaths.Overview}`;
const overviewTableId = 'audit-case-overview-employee';
const overviewFilterId = 'audit-case-overview-filter';
const overviewFilterParam = `${overviewTableId}.filter`;
const overviewPageParam = `${overviewTableId}.page`;
const overviewSortParam = `${overviewTableId}.sort`;

const layoutRoute = appRoutes.find(route => route.path === '');
const detailRoute = layoutRoute?.children?.find(route => route.path === AppPaths.AuditCaseDetail);

if (!layoutRoute || !detailRoute) {
  throw new Error('Audit case detail route is not configured');
}

@Component({
  standalone: true,
  imports: [QdShellModule],
  template: '<qd-shell [config]="shellConfig"></qd-shell>'
})
class ShellRouteHost {
  readonly shellConfig: QdShellConfig = {
    title: { i18n: 'test.title' },
    hasSearch: false,
    isInternal: true
  };
}

@Component({
  standalone: true,
  template: ''
})
class DetailRouteStub {}

const routes: Routes = [
  {
    path: '',
    component: ShellRouteHost,
    children: appRoutes.map(route => {
      if (route.path !== '') {
        return route;
      }
      return {
        ...route,
        children: route.children?.map(childRoute =>
          childRoute.path === AppPaths.AuditCaseDetail
            ? {
                path: childRoute.path,
                canActivate: childRoute.canActivate,
                data: childRoute.data,
                providers: childRoute.providers,
                component: DetailRouteStub
              }
            : childRoute
        )
      };
    })
  }
];

function createTableResponse(page: number, size: number): GetAuditCasesPageResponseDto {
  const content: AuditCaseListItemDto[] = Array.from({ length: size }, (_value, index) => {
    const rowNumber: number = page * size + index + 1;
    return {
      id: `audit-case-${rowNumber}`,
      businessId: `business-${rowNumber}`,
      status: AuditStatus.Planning,
      businessPartnerName: 'Gold AG',
      auditOrigin: AuditOrigin.Manual,
      legalBasis: LegalBasis.Emkg
    };
  });
  return { content, pageNumber: page, pageSize: size, totalElements: 30, totalPages: 3 };
}

async function stabilize(harness: RouterTestingHarness): Promise<void> {
  await harness.fixture.whenStable();
  harness.fixture.detectChanges();
  await harness.fixture.whenStable();
  harness.fixture.detectChanges();
}

function activeRoute(harness: RouterTestingHarness): DebugElement {
  const route: DebugElement | null = harness.routeDebugElement;
  if (!route) {
    throw new Error('No active route component');
  }
  return route;
}

function activeOverview(harness: RouterTestingHarness): Overview {
  const route: DebugElement = activeRoute(harness);
  const overviewComponent: Overview | undefined =
    route.componentInstance instanceof Overview
      ? route.componentInstance
      : (route.query(By.directive(Overview))?.componentInstance as Overview | undefined);
  if (!overviewComponent) {
    throw new Error('Audit case overview is not active');
  }
  return overviewComponent;
}

function overviewFilter(harness: RouterTestingHarness): QdFilterComponent {
  const filterComponent = activeRoute(harness)
    .queryAll(By.directive(QdFilterComponent))
    .map((element: DebugElement) => element.componentInstance as QdFilterComponent)
    .find((filterComponent: QdFilterComponent) => filterComponent.filterId === overviewFilterId);
  if (!filterComponent) {
    throw new Error('Audit case overview filter is not rendered');
  }
  return filterComponent;
}

async function applyFilterAndAdvancePage(harness: RouterTestingHarness, router: Router): Promise<void> {
  const filterComponent = overviewFilter(harness);
  const filterService = TestBed.inject(QdFilterService);
  await firstValueFrom(
    filterService.selectFilterDataById$(overviewFilterId).pipe(
      filter(categories => categories?.length > 0),
      take(1)
    )
  );
  filterService.setFilterSelection(overviewFilterId, { status: [AuditStatus.Planning] });
  filterComponent.clickFilter();
  await stabilize(harness);

  const sortUrlTree = router.parseUrl(router.url);
  sortUrlTree.queryParams[overviewSortParam] = 'businessId.desc';
  await router.navigateByUrl(sortUrlTree);
  await stabilize(harness);

  const pageUrlTree = router.parseUrl(router.url);
  pageUrlTree.queryParams[overviewPageParam] = '3';
  await router.navigateByUrl(pageUrlTree);
  await stabilize(harness);
}

function returnToOverview(harness: RouterTestingHarness, router: Router): Promise<void> {
  const backButton = activeRoute(harness).query(By.css('button.back-link'));
  if (!backButton) {
    throw new Error('Overview back button is not rendered');
  }
  const overviewNavigation = firstValueFrom(
    router.events.pipe(
      filter(
        (event): event is NavigationEnd =>
          event instanceof NavigationEnd && event.urlAfterRedirects.startsWith(overviewPath)
      ),
      take(1)
    )
  );
  backButton.nativeElement.click();
  return overviewNavigation.then(async (): Promise<void> => {
    await stabilize(harness);
  });
}

describe('Audit case overview router state', (): void => {
  let router: Router;
  let harness: RouterTestingHarness;
  let getEligibleBusinessPartners: jest.Mock;
  let searchAuditCases: jest.Mock;

  beforeEach(async (): Promise<void> => {
    getEligibleBusinessPartners = jest.fn().mockReturnValue(of([]));
    searchAuditCases = jest.fn(
      (_filter: string, _sort: string, page: number, size: number): Observable<GetAuditCasesPageResponseDto> =>
        of(createTableResponse(page, size))
    );

    await TestBed.configureTestingModule({
      imports: [TranslateModule.forRoot(), StoreModule.forRoot({}), QdFrameworkModule.forRoot(appEnvironment)],
      providers: [
        provideRouter(routes),
        {
          provide: QdAuthorizationGuard,
          useValue: { canActivate: (): boolean => true }
        },
        { provide: QdAuthorizationService, useValue: {} },
        {
          provide: QdAuthenticationService,
          useValue: {
            registerBeforeSessionLogoutHandler: jest.fn(),
            getClaims: jest.fn().mockReturnValue(of(null))
          }
        },
        { provide: QdConfigService, useValue: { config$: of({ pamsEnvironment: 'DEV' }) } },
        {
          provide: QdDialogAuthSessionEndService,
          useValue: { getLogoutHandler: jest.fn().mockReturnValue(jest.fn()) }
        },
        {
          provide: AuthorizationService,
          useValue: {
            isAuthorizedAsEmployee: jest.fn().mockReturnValue(of(true)),
            canCreateAuditCase: jest.fn().mockReturnValue(of(false)),
            canDeleteAuditCase: jest.fn().mockReturnValue(of(false))
          }
        },
        { provide: FeatureFlagStore, useValue: { load: jest.fn() } },
        {
          provide: UIInfoService,
          useValue: { getEligibleBusinessPartners, searchAuditCases }
        },
        { provide: AuditCaseLifecycleService, useValue: {} },
        provideHttpClient(),
        provideHttpClientTesting()
      ],
      schemas: [NO_ERRORS_SCHEMA]
    }).compileComponents();

    router = TestBed.inject(Router);
    harness = await RouterTestingHarness.create();
  });

  it('restores the filter and third page when returning from an audit case', async (): Promise<void> => {
    await harness.navigateByUrl(overviewPath, ShellRouteHost);
    await stabilize(harness);
    await applyFilterAndAdvancePage(harness, router);
    const partnersResponse = new Subject<EligibleBusinessPartnerDto[]>();
    const partnersRequestStarted = new Subject<void>();
    getEligibleBusinessPartners.mockImplementation(() => {
      partnersRequestStarted.next();
      return partnersResponse;
    });

    const paramsBeforeLeaving = router.parseUrl(router.url).queryParams;
    expect(paramsBeforeLeaving).toEqual(
      expect.objectContaining({
        [overviewFilterParam]: expect.stringContaining(AuditStatus.Planning),
        [overviewPageParam]: '3',
        [overviewSortParam]: 'businessId.desc'
      })
    );
    const overviewComponent: Overview = activeOverview(harness);
    const rowData: QdTableDataRow<OverviewColumn> & {
      readonly auditCaseId: string;
      readonly lastAuditCaseId?: string;
    } = {
      uid: 'audit-case-21',
      auditCaseId: 'audit-case-21',
      businessId: 'business-21',
      status: AuditStatus.Planning,
      businessPartnerName: 'Gold AG',
      lastAuditCase: '',
      auditOn: '2026-01-21',
      openActions: [],
      auditOrigin: AuditOrigin.Manual,
      legalBasis: LegalBasis.Emkg
    };
    const detailNavigation = firstValueFrom(
      router.events.pipe(
        filter(
          (event): event is NavigationEnd =>
            event instanceof NavigationEnd && event.urlAfterRedirects.startsWith('/views/audit-case/')
        ),
        take(1)
      )
    );
    overviewComponent.qdTableConfig().primaryAction?.handler?.({ rowData, index: 0 });
    await detailNavigation;
    await stabilize(harness);

    const partnerRequest = firstValueFrom(partnersRequestStarted.pipe(take(1)));
    const overviewNavigation = returnToOverview(harness, router);
    await partnerRequest;
    expect(getEligibleBusinessPartners).toHaveBeenCalledTimes(2);
    partnersResponse.next([{ businessPartnerId: '1000131412', name: 'Gold AG' }]);
    await overviewNavigation;

    expect(router.parseUrl(router.url).queryParams).toMatchObject({
      [overviewFilterParam]: paramsBeforeLeaving[overviewFilterParam],
      [overviewPageParam]: '3',
      [overviewSortParam]: 'businessId.desc'
    });
    expect(searchAuditCases).toHaveBeenLastCalledWith(
      expect.stringContaining(AuditStatus.Planning),
      'sort=businessId,desc',
      2,
      10
    );
    expect(await firstValueFrom(overviewFilter(harness).getCurrentFilterUrlParameterString())).toContain(
      AuditStatus.Planning
    );
  }, 15000);
});
