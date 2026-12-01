import { AsyncPipe } from '@angular/common';
import { Component, DestroyRef, inject, OnInit } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router } from '@angular/router';
import { QdAuthConfigFull, QdAuthenticationService, QdClaims, QdConfigService } from '@quadrel-enterprise-ui/auth';
import {
  QdDialogAuthSessionEndService,
  QdNotificationsModule,
  QdNotificationsService,
  QdShellConfig,
  QdShellModule
} from '@quadrel-enterprise-ui/framework';
import { combineLatestWith, map, Observable, startWith } from 'rxjs';
import { ServiceUrlsResponseDto, ServiceURLsService } from './modules/openapi';
import { AppPaths } from './app-routing-paths';
import { APP_BROWSER_LOCATION } from './shared/browser-location';

type NavigationItem = NonNullable<QdShellConfig['navigation']>[number];

@Component({
  selector: 'app-root',
  templateUrl: './app.html',
  styleUrls: ['./app.scss'],
  standalone: true,
  imports: [QdShellModule, QdNotificationsModule, AsyncPipe]
})
export class App implements OnInit {
  private readonly qdAuthenticationService = inject(QdAuthenticationService);
  private readonly authSupport = inject(QdDialogAuthSessionEndService);
  private readonly qdConfigService = inject(QdConfigService);
  private readonly browserLocation = inject(APP_BROWSER_LOCATION);
  private readonly notificationsService = inject(QdNotificationsService);
  private readonly serviceUrlsService = inject(ServiceURLsService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  shellConfig$!: Observable<QdShellConfig>;

  ngOnInit(): void {
    this.qdAuthenticationService.registerBeforeSessionLogoutHandler(this.authSupport.getLogoutHandler());
    this.shellConfig$ = this.qdAuthenticationService.getClaims().pipe(
      startWith(null),
      combineLatestWith(this.qdConfigService.config$),
      map(([claims, config]: [QdClaims | null, QdAuthConfigFull]): QdShellConfig => ({
        title: { i18n: 'i18n.application.title' },
        hasSearch: false,
        isInternal: true,
        serviceNavigation: {
          pamsAppId: 'APP05778',
          pamsEnvironment: config.pamsEnvironment as NonNullable<QdShellConfig['serviceNavigation']>['pamsEnvironment'],
          languageList: ['de', 'fr', 'it', 'en'],
          showLanguages: true,
          showNotifications: true,
          showEportalServices: true,
          showProfile: true
        },
        navigation: this.createNavigation(claims?.bproles ?? {}, claims?.userroles ?? []),
        isFooterSticky: true,
        copyrightInfo: {
          i18n: 'i18n.application.copyrightInfo',
          showYear: true
        }
      }))
    );
  }

  private createNavigation(bpRoles: { [bpId: string]: string[] }, userroles: string[]): NavigationItem[] {
    const isGP = Object.keys(bpRoles).length > 0;
    const isEMK = userroles.length > 0;
    const allRoles = [...userroles, ...Object.values(bpRoles).flat()];
    const hasRole = (role: string): boolean => allRoles.some(r => r.includes(role));
    const entries: Array<[boolean, NavigationItem]> = [
      [
        true,
        {
          i18n: 'i18n.navigation.preziusInfo',
          icon: 'circleInfo',
          handler: this.serviceUrlHandler('preziusRegisterServiceBaseUrl')
        }
      ],
      [
        hasRole('marklicence-application') || hasRole('agreement-application') || hasRole('application'),
        {
          i18n: 'i18n.navigation.application',
          icon: 'licenseDraft',
          handler: this.serviceUrlHandler('preziusApplicationServiceBaseUrl')
        }
      ],
      [
        isEMK && hasRole('bpmatching'),
        {
          i18n: 'i18n.navigation.matchmaking',
          icon: 'circleArrow',
          handler: this.serviceUrlHandler('preziusMatchmakingServiceBaseUrl')
        }
      ],
      [
        (isGP || isEMK) && hasRole('billing'),
        {
          i18n: 'i18n.navigation.invoices',
          icon: 'fileText',
          handler: this.serviceUrlHandler('preziusBillingServiceBaseUrl')
        }
      ],
      [
        isEMK && hasRole('reporting'),
        {
          i18n: 'i18n.navigation.reporting',
          icon: 'analytics',
          handler: this.serviceUrlHandler('preziusReportingServiceBaseUrl')
        }
      ],
      [
        (isGP || isEMK) && hasRole('order'),
        { i18n: 'i18n.navigation.orders', icon: 'cube', handler: this.serviceUrlHandler('preziusOrderServiceBaseUrl') }
      ],
      [
        isEMK && hasRole('analysis'),
        {
          i18n: 'i18n.navigation.protocols',
          icon: 'task',
          handler: this.serviceUrlHandler('preziusAnalysisServiceBaseUrl')
        }
      ],
      [
        allRoles.includes('prezius_@auditcase_#read'),
        {
          i18n: 'i18n.navigation.audit',
          icon: 'eye',
          isCurrent: true,
          handler: () => {
            void this.router.navigate([AppPaths.Overview]);
          }
        }
      ]
    ];

    return entries.filter(([visible]) => visible).map(([, item]) => item);
  }

  private serviceUrlHandler(urlKey: keyof ServiceUrlsResponseDto): () => void {
    return (): void => {
      this.serviceUrlsService
        .getServiceUrls()
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe({
          next: urls => {
            const url = urls[urlKey];
            if (!url || !/^https?:\/\/[^/\s]+/.test(url)) {
              this.notifyUnavailableDestination();
              return;
            }
            this.browserLocation.href = url;
          },
          error: () => this.notifyUnavailableDestination()
        });
    };
  }

  private notifyUnavailableDestination(): void {
    this.notificationsService.add('shell', {
      state: 'critical',
      i18n: 'i18n.navigation.destinationUnavailable',
      showAsSnackbar: true
    });
  }
}
