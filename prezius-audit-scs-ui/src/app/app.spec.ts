import { AsyncPipe } from '@angular/common';
import { NO_ERRORS_SCHEMA } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { QdAuthenticationService, QdClaims, QdConfigService } from '@quadrel-enterprise-ui/auth';
import { QdDialogAuthSessionEndService, QdNotificationsService, QdShellConfig } from '@quadrel-enterprise-ui/framework';
import { TranslateModule } from '@ngx-translate/core';
import { of, throwError } from 'rxjs';
import { App } from './app';
import { APP_BROWSER_LOCATION } from './shared/browser-location';
import { AppPaths } from './app-routing-paths';
import { ServiceURLsService } from './modules/openapi';

type NavigationItem = NonNullable<QdShellConfig['navigation']>[number];

describe(App.name, () => {
  let component: App;
  let authenticationServiceMock: { registerBeforeSessionLogoutHandler: jest.Mock; getClaims: jest.Mock };
  let authSupportMock: { getLogoutHandler: jest.Mock };
  let serviceUrlsServiceMock: { getServiceUrls: jest.Mock };
  let notificationsServiceMock: { add: jest.Mock };
  let routerMock: { navigate: jest.Mock };
  let browserLocationMock: { href: string };

  beforeEach(async () => {
    authenticationServiceMock = {
      registerBeforeSessionLogoutHandler: jest.fn(),
      getClaims: jest.fn().mockReturnValue(of(createClaims()))
    };
    authSupportMock = { getLogoutHandler: jest.fn().mockReturnValue(() => {}) };
    serviceUrlsServiceMock = {
      getServiceUrls: jest.fn().mockReturnValue(
        of({
          preziusRegisterServiceBaseUrl: 'https://example.ch/prezius-register/',
          preziusApplicationServiceBaseUrl: 'https://example.ch/prezius-application/',
          preziusMatchmakingServiceBaseUrl: 'https://example.ch/prezius-matchmaking/',
          preziusBillingServiceBaseUrl: 'https://example.ch/prezius-billing/',
          preziusReportingServiceBaseUrl: 'https://example.ch/prezius-reporting/',
          preziusOrderServiceBaseUrl: 'https://example.ch/prezius-order/',
          preziusAnalysisServiceBaseUrl: 'https://example.ch/prezius-analysis/'
        })
      )
    };
    notificationsServiceMock = { add: jest.fn() };
    routerMock = { navigate: jest.fn() };
    browserLocationMock = { href: 'https://example.ch/prezius-audit/' };

    await TestBed.configureTestingModule({
      imports: [App, TranslateModule.forRoot()],
      providers: [
        { provide: APP_BROWSER_LOCATION, useValue: browserLocationMock },
        { provide: QdAuthenticationService, useValue: authenticationServiceMock },
        { provide: QdDialogAuthSessionEndService, useValue: authSupportMock },
        { provide: QdConfigService, useValue: { config$: of({ pamsEnvironment: 'DEV' }) } },
        { provide: QdNotificationsService, useValue: notificationsServiceMock },
        { provide: ServiceURLsService, useValue: serviceUrlsServiceMock },
        { provide: Router, useValue: routerMock }
      ],
      schemas: [NO_ERRORS_SCHEMA]
    })
      .overrideComponent(App, { set: { imports: [AsyncPipe] } })
      .compileComponents();

    component = TestBed.createComponent(App).componentInstance;
    component.ngOnInit();
  });

  function shellConfig(): QdShellConfig {
    let config: QdShellConfig | undefined;
    component.shellConfig$.subscribe(value => (config = value)).unsubscribe();
    if (!config) {
      throw new Error('Shell configuration was not emitted');
    }
    return config;
  }

  function navigationItem(key: string): NavigationItem {
    const item = shellConfig().navigation?.find(entry => entry.i18n === key);
    if (!item) {
      throw new Error(`Missing navigation item: ${key}`);
    }
    return item;
  }

  function setRoles(userroles: string[] = [], bpRoles: Record<string, string[]> = {}): void {
    authenticationServiceMock.getClaims.mockReturnValue(of(createClaims({ userroles, bproles: bpRoles })));
    component.ngOnInit();
  }

  it('given app initialization when shell loads then keeps the reference shell settings and logout handler', () => {
    const config = shellConfig();
    expect(config.title).toEqual({ i18n: 'i18n.application.title' });
    expect(config.serviceNavigation).toEqual({
      pamsAppId: 'APP05778',
      pamsEnvironment: 'DEV',
      languageList: ['de', 'fr', 'it', 'en'],
      showLanguages: true,
      showNotifications: true,
      showEportalServices: true,
      showProfile: true
    });
    expect(config.isInternal).toBe(true);
    expect(config.isFooterSticky).toBe(true);
    expect(authSupportMock.getLogoutHandler).toHaveBeenCalled();
    expect(authenticationServiceMock.registerBeforeSessionLogoutHandler).toHaveBeenCalled();
  });

  it('given no roles when shell loads then shows only Prezius Info without a feature flag', () => {
    expect(shellConfig().navigation?.map(item => item.i18n)).toEqual(['i18n.navigation.preziusInfo']);
  });

  it('given all employee roles when shell loads then shows all links in reference order with reference icons', () => {
    setRoles([
      'prezius_@marklicence-application_#read',
      'prezius_@bpmatching_#read',
      'prezius_@billing_#read',
      'prezius_@reporting_#read',
      'prezius_@order_#read',
      'prezius_@analysis_#read',
      'prezius_@auditcase_#read'
    ]);
    expect(shellConfig().navigation?.map(item => [item.i18n, item.icon])).toEqual([
      ['i18n.navigation.preziusInfo', 'circleInfo'],
      ['i18n.navigation.application', 'licenseDraft'],
      ['i18n.navigation.matchmaking', 'circleArrow'],
      ['i18n.navigation.invoices', 'fileText'],
      ['i18n.navigation.reporting', 'analytics'],
      ['i18n.navigation.orders', 'cube'],
      ['i18n.navigation.protocols', 'task'],
      ['i18n.navigation.audit', 'eye']
    ]);
    expect(navigationItem('i18n.navigation.audit').isCurrent).toBe(true);
    expect(navigationItem('i18n.navigation.application').isCurrent).toBeUndefined();
  });

  it('given business partner roles when shell loads then excludes employee-only services', () => {
    setRoles([], {
      bp1: [
        'prezius_@application_#read',
        'prezius_@bpmatching_#read',
        'prezius_@billing_#read',
        'prezius_@reporting_#read',
        'prezius_@order_#read',
        'prezius_@analysis_#read',
        'prezius_@auditcase_#read'
      ]
    });
    expect(shellConfig().navigation?.map(item => item.i18n)).toEqual([
      'i18n.navigation.preziusInfo',
      'i18n.navigation.application',
      'i18n.navigation.invoices',
      'i18n.navigation.orders',
      'i18n.navigation.audit'
    ]);
  });

  it.each(['marklicence-application', 'agreement-application', 'application'])(
    'given %s read role when shell loads then shows Applications',
    role => {
      setRoles([`prezius_@${role}_#read`]);
      expect(navigationItem('i18n.navigation.application').icon).toBe('licenseDraft');
    }
  );

  it('given only auditcase write role when shell loads then hides the guarded Audit link', () => {
    setRoles(['prezius_@auditcase_#write']);
    expect(shellConfig().navigation?.map(item => item.i18n)).toEqual(['i18n.navigation.preziusInfo']);
  });

  it('given auditcase read role when Audit is selected then routes internally to the overview', () => {
    setRoles(['prezius_@auditcase_#read']);
    navigationItem('i18n.navigation.audit').handler();
    expect(routerMock.navigate).toHaveBeenCalledWith([AppPaths.Overview]);
    expect(serviceUrlsServiceMock.getServiceUrls).not.toHaveBeenCalled();
  });

  it('given Application access when Applications is selected then opens Application-SCS instead of Audit-SCS', () => {
    setRoles(['prezius_@marklicence-application_#read']);
    navigationItem('i18n.navigation.application').handler();
    expect(browserLocationMock.href).toBe('https://example.ch/prezius-application/');
    expect(serviceUrlsServiceMock.getServiceUrls).toHaveBeenCalledTimes(1);
  });

  it.each([
    ['i18n.navigation.matchmaking', 'bpmatching', 'prezius-matchmaking'],
    ['i18n.navigation.invoices', 'billing', 'prezius-billing'],
    ['i18n.navigation.reporting', 'reporting', 'prezius-reporting'],
    ['i18n.navigation.orders', 'order', 'prezius-order'],
    ['i18n.navigation.protocols', 'analysis', 'prezius-analysis']
  ])('given %s access when its destination is selected then opens its configured service', (key, role, destination) => {
    setRoles([`prezius_@${role}_#read`]);
    navigationItem(key).handler();
    expect(browserLocationMock.href).toBe(`https://example.ch/${destination}/`);
  });

  it('given no roles when Prezius Info is selected then opens Register-SCS', () => {
    navigationItem('i18n.navigation.preziusInfo').handler();
    expect(browserLocationMock.href).toBe('https://example.ch/prezius-register/');
  });

  it('given a missing service URL when a destination is selected then notifies without redirecting', () => {
    serviceUrlsServiceMock.getServiceUrls.mockReturnValue(of({}));
    navigationItem('i18n.navigation.preziusInfo').handler();
    expect(browserLocationMock.href).toBe('https://example.ch/prezius-audit/');
    expect(notificationsServiceMock.add).toHaveBeenCalledWith('shell', {
      state: 'critical',
      i18n: 'i18n.navigation.destinationUnavailable',
      showAsSnackbar: true
    });
  });

  it('given an invalid service URL when a destination is selected then notifies without redirecting', () => {
    serviceUrlsServiceMock.getServiceUrls.mockReturnValue(of({ preziusRegisterServiceBaseUrl: 'javascript:alert(1)' }));
    navigationItem('i18n.navigation.preziusInfo').handler();
    expect(browserLocationMock.href).toBe('https://example.ch/prezius-audit/');
    expect(notificationsServiceMock.add).toHaveBeenCalled();
  });

  it('given a failed service URL request when a destination is selected then notifies without redirecting', () => {
    serviceUrlsServiceMock.getServiceUrls.mockReturnValue(throwError(() => new Error('Service unavailable')));
    navigationItem('i18n.navigation.preziusInfo').handler();
    expect(browserLocationMock.href).toBe('https://example.ch/prezius-audit/');
    expect(notificationsServiceMock.add).toHaveBeenCalled();
  });
});

function createClaims(roles: Pick<QdClaims, 'userroles' | 'bproles'> = { userroles: [], bproles: {} }): QdClaims {
  return {
    acr: '',
    at_hash: '',
    aud: '',
    auth_time: 0,
    azp: '',
    email_verified: false,
    exp: 0,
    family_name: '',
    given_name: '',
    iat: 0,
    iss: '',
    jti: '',
    name: '',
    nbf: 0,
    nonce: '',
    preferred_username: '',
    userroles: roles.userroles,
    bproles: roles.bproles,
    s_hash: '',
    session_state: '',
    sub: '',
    typ: ''
  };
}
