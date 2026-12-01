import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NO_ERRORS_SCHEMA, signal, WritableSignal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, provideRouter, Router } from '@angular/router';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import de from '../../../assets/i18n/de.json';
import { BehaviorSubject, Observable, of, Subject, throwError } from 'rxjs';
import { StoreModule } from '@ngrx/store';
import { QdAuthenticationService, QdAuthorizationService, QdConfigService } from '@quadrel-enterprise-ui/auth';
import {
  QdDialogAuthSessionEndService,
  QdDialogService,
  QdDialogSize,
  QdNotificationsService
} from '@quadrel-enterprise-ui/framework';
import {
  ActionItemDto,
  AuditCaseDetailDto,
  AuditOrigin,
  AuditStatus,
  LegalBasis,
  InfoBannerKey,
  ProgressStepDto,
  SchedulingMode,
  ServiceURLsService,
  ServiceUrlsResponseDto,
  SchedulingStatus
} from '../../modules/openapi';
import { AuthorizationService } from '../../shared/services/authorization.service';
import { AuditCaseDetail } from './audit-case-detail';
import { AuditCaseDetailStore } from './audit-case-detail.store';
import { UpdateAuditDateDialog } from './dialog/update-audit-date/update-audit-date-dialog';
import { StartAuditDialog } from './dialog/start-audit/start-audit-dialog';
import { StartAuditSchedulingDialog } from './dialog/start-audit-scheduling/start-audit-scheduling-dialog';
import { ProposeAuditDatesDialog } from './dialog/propose-audit-dates/propose-audit-dates-dialog';
import { AcceptAuditDateDialog } from './dialog/accept-audit-date/accept-audit-date-dialog';
import { BindingAlternativeDatesDialog } from './dialog/binding-alternative-dates/binding-alternative-dates-dialog';
import { ConfirmAuditDateDialog } from './dialog/confirm-audit-date/confirm-audit-date-dialog';
import { CancelAuditDialog } from './dialog/cancel-audit/cancel-audit-dialog';
import { CloseAuditDialog } from './dialog/close-audit/close-audit-dialog';
import { RequestDocumentsDialog } from './dialog/request-documents/request-documents-dialog';
import { DeleteAuditCaseDialog } from './dialog/delete-audit-case/delete-audit-case-dialog';
import { AuditProgressTable } from './progress-table/audit-progress-table';
import { AuditProgressStore } from './progress-table/audit-progress.store';
import { APP_BROWSER_LOCATION } from '../../shared/browser-location';

interface ProgressStoreMock {
  readonly steps: WritableSignal<ProgressStepDto[]>;
  readonly loading: WritableSignal<boolean>;
  readonly error: WritableSignal<HttpErrorResponse | null>;
  readonly load: jest.Mock<void, [string]>;
}

describe(AuditCaseDetail.name, () => {
  let component: AuditCaseDetail;
  let fixture: ComponentFixture<AuditCaseDetail>;
  let employeeSubject: BehaviorSubject<boolean>;
  let router: Router;
  let businessPartnerSubject: BehaviorSubject<string | null>;
  let dialogService: { open: jest.Mock };
  let progressStore: ProgressStoreMock;
  let currentRouteAuditCaseId: string;
  let serviceUrlsResponse: Observable<ServiceUrlsResponseDto>;
  let browserLocation: { href: string };
  let notificationsService: { add: jest.Mock };
  let store: {
    auditCaseId: ReturnType<typeof signal<string>>;
    detail: ReturnType<typeof signal<AuditCaseDetailDto | null>>;
    actions: ReturnType<typeof signal<ActionItemDto[]>>;
    detailLoaded: ReturnType<typeof signal<boolean>>;
    actionsLoaded: ReturnType<typeof signal<boolean>>;
    detailError: WritableSignal<HttpErrorResponse | null>;
    actionsError: ReturnType<typeof signal<null>>;
    bannerKeys: ReturnType<typeof signal<InfoBannerKey[]>>;
    bannerLoaded: ReturnType<typeof signal<boolean>>;
    bannerError: ReturnType<typeof signal<HttpErrorResponse | null>>;
    auditDateUpdatePending: ReturnType<typeof signal<boolean>>;
    auditDateUpdateError: ReturnType<typeof signal<null>>;
    setAuditCaseId: jest.Mock;
    loadDetail: jest.Mock;
    loadActions: jest.Mock;
    loadBanner: jest.Mock;
    reload: jest.Mock;
    updateAuditDate: jest.Mock;
    submitDocumentsForReview: jest.Mock;
  };

  const detail: AuditCaseDetailDto = {
    id: '11111111-1111-4111-8111-111111111111',
    status: AuditStatus.Planning,
    businessId: '270217-PMAC-00-123456',
    businessPartner: {
      id: 'bp-1',
      name: 'Goldschmelze AG',
      addressStreet: 'Bundesgasse',
      addressNumber: '3',
      addressCity: 'Bern',
      addressZipCode: '3003'
    },
    legalBasis: LegalBasis.Emkg,
    auditOrigin: AuditOrigin.Manual,
    auditOn: '2026-09-15',
    auditDuration: 2.5,
    scheduling: {
      mode: SchedulingMode.DateRange,
      status: SchedulingStatus.AwaitingBpResponse
    }
  };

  const progressSteps: ProgressStepDto[] = [
    { labelKey: 'scheduleAuditDate', stepState: ProgressStepDto.StepStateEnum.Completed },
    { labelKey: 'submitAuditDocuments', stepState: ProgressStepDto.StepStateEnum.Active },
    { labelKey: 'performAudit', stepState: ProgressStepDto.StepStateEnum.Upcoming }
  ];

  beforeEach(async () => {
    employeeSubject = new BehaviorSubject<boolean>(true);
    businessPartnerSubject = new BehaviorSubject<string | null>(null);
    currentRouteAuditCaseId = detail.id;
    serviceUrlsResponse = of({
      preziusInputServiceBaseUrl: 'https://example.test/prezius-input/',
      charteraOutputBaseUrl: 'https://chartera.example.test'
    } as ServiceUrlsResponseDto);
    browserLocation = { href: 'https://example.test/prezius-audit/' };
    notificationsService = { add: jest.fn() };
    dialogService = {
      open: jest.fn()
    };
    dialogService = { open: jest.fn().mockReturnValue({ closed: of(false) }) };
    progressStore = {
      steps: signal(progressSteps),
      loading: signal(false),
      error: signal<HttpErrorResponse | null>(null),
      load: jest.fn()
    };
    store = {
      auditCaseId: signal(detail.id),
      detail: signal<AuditCaseDetailDto | null>(detail),
      actions: signal<ActionItemDto[]>([]),
      detailLoaded: signal(true),
      actionsLoaded: signal(true),
      detailError: signal<HttpErrorResponse | null>(null),
      actionsError: signal<null>(null),
      bannerKeys: signal<InfoBannerKey[]>([InfoBannerKey.AwaitingAuditProposal]),
      bannerLoaded: signal(true),
      bannerError: signal<HttpErrorResponse | null>(null),
      auditDateUpdatePending: signal(false),
      auditDateUpdateError: signal<null>(null),
      setAuditCaseId: jest.fn(),
      loadDetail: jest.fn(),
      loadActions: jest.fn(),
      loadBanner: jest.fn(),
      updateAuditDate: jest.fn(),
      reload: jest.fn(),
      submitDocumentsForReview: jest.fn().mockReturnValue(of(undefined))
    };

    await TestBed.configureTestingModule({
      imports: [AuditCaseDetail, StoreModule.forRoot({}), TranslateModule.forRoot()],
      providers: [
        { provide: AuditCaseDetailStore, useValue: store },
        {
          provide: ServiceURLsService,
          useValue: {
            getServiceUrls: (): Observable<ServiceUrlsResponseDto> => serviceUrlsResponse
          }
        },
        { provide: APP_BROWSER_LOCATION, useValue: browserLocation },
        { provide: QdNotificationsService, useValue: notificationsService },
        {
          provide: AuthorizationService,
          useValue: {
            isAuthorizedAsEmployee: (): typeof employeeSubject => employeeSubject,
            getAuthorizedBusinessPartnerId: (): typeof businessPartnerSubject => businessPartnerSubject
          }
        },
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: {
            data: of({}),
            params: of({ auditCaseId: detail.id }),
            queryParams: of({}),
            url: of([]),
            snapshot: {
              paramMap: {
                get: jest.fn((): string => currentRouteAuditCaseId)
              }
            }
          }
        },
        {
          provide: QdAuthenticationService,
          useValue: { getClaims: () => of({} as object) }
        },
        {
          provide: QdAuthorizationService,
          useValue: {
            hasRole: (): typeof employeeSubject => employeeSubject,
            hasRoleForAllPartners: (): typeof employeeSubject => employeeSubject,
            getPartnersMatchingRole: () => of([] as string[])
          }
        },
        { provide: QdConfigService, useValue: { config$: of({}) } },
        { provide: QdDialogService, useValue: dialogService },
        {
          provide: QdDialogAuthSessionEndService,
          useValue: { getLogoutHandler: jest.fn().mockReturnValue(() => undefined) }
        },
        { provide: QdDialogService, useValue: dialogService }
      ],
      schemas: [NO_ERRORS_SCHEMA]
    })
      .overrideComponent(AuditProgressTable, {
        remove: { providers: [AuditProgressStore] },
        add: { providers: [{ provide: AuditProgressStore, useValue: progressStore }] }
      })
      .compileComponents();

    router = TestBed.inject(Router);
    jest.spyOn(router, 'navigate').mockResolvedValue(true);
    fixture = TestBed.createComponent(AuditCaseDetail);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it.each([true, false])(
    'givenDeleteActionEnabledByBackend_whenSelectingDelete_thenMenuAndDialogRespectEnabledFlag (%s)',
    (enabled: boolean): void => {
      const action: ActionItemDto = { key: ActionItemDto.KeyEnum.DeleteManualAuditCase, enabled, primary: false };
      store.actions.set([action]);
      fixture.detectChanges();

      expect(component['topActions']()[0].isDisabled).toBe(!enabled);
      component['selectAction'](action);

      expect(dialogService.open).toHaveBeenCalledTimes(enabled ? 1 : 0);
      if (enabled) {
        expect(dialogService.open).toHaveBeenCalledWith(
          DeleteAuditCaseDialog,
          expect.objectContaining({
            data: { auditCaseId: detail.id },
            title: { i18n: 'i18n.deleteAudit.title' }
          })
        );
      }
    }
  );

  it.each([true, false])(
    'givenDeleteDialogResult_whenDialogCloses_thenNavigatesOnlyAfterSuccessfulDelete (%s)',
    (success: boolean): void => {
      store.detail.set({ ...detail, scheduling: undefined, auditOn: undefined });
      const action: ActionItemDto = { key: ActionItemDto.KeyEnum.DeleteManualAuditCase, enabled: true, primary: false };
      store.actions.set([action]);
      dialogService.open.mockReturnValue({ closed: of(success) });
      fixture.detectChanges();
      component['selectAction'](action);
      expect(router.navigate).toHaveBeenCalledTimes(success ? 1 : 0);
      if (success) {
        expect(router.navigate).toHaveBeenCalledWith(['overview']);
      }
      expect(store.reload).not.toHaveBeenCalled();
    }
  );

  it('givenRouteChangedDuringDelete_whenDialogSucceeds_thenDoesNotNavigateForStaleCase', (): void => {
    store.detail.set({ ...detail, scheduling: undefined, auditOn: undefined });
    const action: ActionItemDto = { key: ActionItemDto.KeyEnum.DeleteManualAuditCase, enabled: true, primary: false };
    store.actions.set([action]);
    const closed = new Subject<boolean>();
    dialogService.open.mockReturnValue({ closed });
    fixture.detectChanges();
    component['selectAction'](action);
    currentRouteAuditCaseId = 'another-case';
    closed.next(true);
    expect(router.navigate).not.toHaveBeenCalled();
  });

  it('creates the detail component', () => {
    expect(component).toBeTruthy();
  });

  it.each([AuditStatus.Planning, AuditStatus.ReviewingDocuments, AuditStatus.AuditOngoing, AuditStatus.Closed])(
    'should display progress below the appointment for the owning partner in status %s',
    (status: AuditStatus): void => {
      const translations: TranslateService = TestBed.inject(TranslateService);
      translations.setTranslation('de', de);
      translations.use('de');
      employeeSubject.next(false);
      businessPartnerSubject.next('bp-1');
      store.detail.set({ ...detail, status });
      fixture.detectChanges();
      const element: HTMLElement = fixture.nativeElement;
      const rows: NodeListOf<HTMLTableRowElement> = element.querySelectorAll(
        '[data-test-id="audit-progress-section"] tbody tr'
      );
      expect(rows).toHaveLength(3);
      expect(rows[0].textContent).toContain('Termin vereinbaren');
      expect(rows[1].textContent).toContain('Audit-Nachweise einreichen');
      expect(rows[2].textContent).toContain('Audit durchführen');
      expect(progressStore.load).toHaveBeenCalledTimes(1);
      expect(progressStore.load).toHaveBeenCalledWith(detail.id);
      const appointment: HTMLElement = element.querySelector(
        '[data-test-id="audit-case-appointment-details"]'
      ) as HTMLElement;
      const progressTable: HTMLElement = element.querySelector('app-audit-progress-table') as HTMLElement;
      expect(appointment.compareDocumentPosition(progressTable)).toBe(Node.DOCUMENT_POSITION_FOLLOWING);
    }
  );

  it.each([
    { employee: true, partner: 'bp-1', status: AuditStatus.ReviewingDocuments },
    { employee: false, partner: null, status: AuditStatus.ReviewingDocuments },
    { employee: false, partner: 'bp-1', status: AuditStatus.Canceled }
  ])('should hide progress and not load the store for an excluded view (%j)', ({ employee, partner, status }): void => {
    employeeSubject.next(employee);
    businessPartnerSubject.next(partner);
    store.detail.set({ ...detail, status });
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('app-audit-progress-table')).toBeNull();
    expect(progressStore.load).not.toHaveBeenCalled();
  });

  it('should hide progress when the backend has denied access to the audit detail', (): void => {
    employeeSubject.next(false);
    businessPartnerSubject.next('foreign-bp');
    store.detail.set(null);
    store.detailLoaded.set(false);
    store.detailError.set(new HttpErrorResponse({ status: 403 }));
    fixture.detectChanges();

    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('[data-test-id="audit-case-detail-error"]')?.textContent).toContain('(403)');
    expect(element.querySelector('app-audit-progress-table')).toBeNull();
    expect(progressStore.load).not.toHaveBeenCalled();
  });

  it('should load and render fresh progress when the audit detail reloads', (): void => {
    const translations: TranslateService = TestBed.inject(TranslateService);
    translations.setTranslation('de', de);
    translations.use('de');
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('[data-test-id="table-row-1-cell-details"]')?.textContent).toContain(
      'Bitte laden Sie die geforderten Nachweise hoch'
    );
    store.detailLoaded.set(false);
    fixture.detectChanges();
    expect(element.querySelector('app-audit-progress-table')).toBeNull();

    progressStore.steps.set([]);
    progressStore.loading.set(true);
    store.detailLoaded.set(true);
    fixture.detectChanges();
    expect(element.querySelector('[data-test-id="audit-progress-loading"]')).not.toBeNull();
    expect(element.querySelector('[data-test-id="audit-progress-section"] table')).toBeNull();
    expect(progressStore.load).toHaveBeenNthCalledWith(2, detail.id);

    progressStore.steps.set([
      progressSteps[0],
      { labelKey: 'submitAuditDocuments', stepState: ProgressStepDto.StepStateEnum.Completed },
      progressSteps[2]
    ]);
    progressStore.loading.set(false);
    fixture.detectChanges();
    expect(element.querySelector('[data-test-id="table-row-1-cell-details"]')?.textContent?.trim()).toBe(
      'Dieser Schritt wurde abgeschlossen.'
    );
  });

  it('should hide progress while loading another audit and pass its ID to the store once loaded', (): void => {
    progressStore.steps.set([]);
    progressStore.loading.set(true);
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('[data-test-id="audit-progress-loading"]')).not.toBeNull();
    expect(progressStore.load).toHaveBeenCalledWith(detail.id);

    currentRouteAuditCaseId = '22222222-2222-4222-8222-222222222222';
    store.auditCaseId.set(currentRouteAuditCaseId);
    store.detailLoaded.set(false);
    store.detail.set(null);
    fixture.detectChanges();
    expect(element.querySelector('app-audit-progress-table')).toBeNull();
    expect(progressStore.load).toHaveBeenCalledTimes(1);

    store.detail.set({ ...detail, id: currentRouteAuditCaseId });
    store.detailLoaded.set(true);
    fixture.detectChanges();
    expect(progressStore.load).toHaveBeenNthCalledWith(2, currentRouteAuditCaseId);
    progressStore.steps.set(progressSteps);
    progressStore.loading.set(false);
    fixture.detectChanges();
    expect(element.querySelectorAll('[data-test-id="audit-progress-section"] tbody tr')).toHaveLength(3);
  });

  it('given_a_confirmation_banner_when_clicking_the_inline_link_then_opens_the_existing_confirmation_modal_without_duplicate_link', (): void => {
    const translations: TranslateService = TestBed.inject(TranslateService);
    translations.setTranslation('de', de);
    translations.use('de');
    store.bannerKeys.set([InfoBannerKey.AuditDateConfirmationRequired]);
    store.detail.set({
      ...detail,
      auditOn: undefined,
      scheduling: { mode: SchedulingMode.DateRange, status: SchedulingStatus.AwaitingEmkConfirmation }
    });
    store.actions.set([{ key: ActionItemDto.KeyEnum.ConfirmAuditDate, enabled: true, primary: true }]);
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    const button: HTMLAnchorElement | null = element.querySelector('app-info-banner .info-banner-text a');
    expect(button?.textContent).toBe('prüfen');
    expect(element.querySelector('app-info-banner .info-banner-text')?.textContent).toBe(
      'Es liegen Terminvorschläge vor, bitte prüfen'
    );
    expect(element.querySelector('app-info-banner .info-banner-link')).toBeNull();
    expect(element.querySelectorAll('app-info-banner a[href]')).toHaveLength(1);
    expect(button?.getAttribute('href')).toBe('#audit-info-banner-action');
    expect(button?.tabIndex).toBe(0);
    const click: MouseEvent = new MouseEvent('click', { bubbles: true, cancelable: true });
    button?.dispatchEvent(click);
    expect(click.defaultPrevented).toBe(true);

    expect(dialogService.open).toHaveBeenCalledTimes(1);
    expect(dialogService.open).toHaveBeenCalledWith(ConfirmAuditDateDialog, expect.anything());
  });

  it('given_banner_action_when_clicking_plain_text_or_action_becomes_disabled_then_does_not_open_modal', (): void => {
    const translations: TranslateService = TestBed.inject(TranslateService);
    translations.setTranslation('de', de);
    translations.use('de');
    store.bannerKeys.set([InfoBannerKey.AuditDateConfirmationRequired]);
    store.detail.set({
      ...detail,
      auditOn: undefined,
      scheduling: { mode: SchedulingMode.DateRange, status: SchedulingStatus.AwaitingEmkConfirmation }
    });
    store.actions.set([{ key: ActionItemDto.KeyEnum.ConfirmAuditDate, enabled: true, primary: true }]);
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    const text: HTMLElement | null = element.querySelector('.info-banner-text');
    const link: HTMLAnchorElement | null = text?.querySelector('a') ?? null;
    text?.click();
    expect(dialogService.open).not.toHaveBeenCalled();

    store.actions.set([{ key: ActionItemDto.KeyEnum.ConfirmAuditDate, enabled: false, primary: true }]);
    const click: MouseEvent = new MouseEvent('click', { bubbles: true, cancelable: true });
    link?.dispatchEvent(click);
    expect(click.defaultPrevented).toBe(true);
    expect(dialogService.open).not.toHaveBeenCalled();
  });

  it('given_a_binding_banner_when_clicking_the_inline_link_then_reuses_navigation_without_duplicate_auto_open', (): void => {
    const translations: TranslateService = TestBed.inject(TranslateService);
    translations.setTranslation('de', de);
    translations.use('de');
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    store.bannerKeys.set([InfoBannerKey.AuditDateAcceptanceRequired]);
    store.detail.set({
      ...detail,
      auditOn: undefined,
      scheduling: { mode: SchedulingMode.BindingRequest, status: SchedulingStatus.AwaitingBpResponse }
    });
    store.actions.set([{ key: ActionItemDto.KeyEnum.ReviewAuditRequest, enabled: true, primary: true }]);
    fixture.detectChanges();
    fixture.detectChanges();
    expect(dialogService.open).toHaveBeenCalledTimes(1);

    const closed: Subject<unknown> = new Subject<unknown>();
    dialogService.open.mockReturnValue({ closed });
    const element: HTMLElement = fixture.nativeElement;
    const button: HTMLAnchorElement | null = element.querySelector('app-info-banner .info-banner-text a');
    expect(button?.textContent).toBe('bestätigen Sie den Empfang des Termins');
    expect(element.querySelector('app-info-banner .info-banner-link')).toBeNull();
    button?.click();
    expect(dialogService.open).toHaveBeenLastCalledWith(AcceptAuditDateDialog, expect.anything());
    closed.next('alternatives');
    expect(dialogService.open).toHaveBeenLastCalledWith(BindingAlternativeDatesDialog, expect.anything());
  });

  it('given_unloaded_or_disabled_actions_when_displaying_a_banner_then_preserves_plain_action_text_without_link', (): void => {
    const translations: TranslateService = TestBed.inject(TranslateService);
    translations.setTranslation('de', de);
    translations.use('de');
    store.bannerKeys.set([InfoBannerKey.AuditDateConfirmationRequired]);
    store.actions.set([{ key: ActionItemDto.KeyEnum.ConfirmAuditDate, enabled: true, primary: true }]);
    store.actionsLoaded.set(false);
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('app-info-banner a')).toBeNull();
    expect(element.querySelector('.info-banner-text a')).toBeNull();
    expect(element.querySelector('app-info-banner .info-banner-text')?.textContent).toBe(
      'Es liegen Terminvorschläge vor, bitte prüfen'
    );

    store.actionsLoaded.set(true);
    store.actions.set([{ key: ActionItemDto.KeyEnum.ConfirmAuditDate, enabled: false, primary: true }]);
    fixture.detectChanges();
    expect(element.querySelector('app-info-banner a')).toBeNull();
    expect(element.querySelector('.info-banner-text a')).toBeNull();
    expect(dialogService.open).not.toHaveBeenCalled();
  });

  it('should render a normal Chartera navigation link in the closed GwG BP banner without an enabled inline action', (): void => {
    const translations = TestBed.inject(TranslateService);
    translations.setTranslation('de', de);
    translations.use('de');
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    store.detail.set({ ...detail, status: AuditStatus.Closed, legalBasis: LegalBasis.Gwg });
    store.bannerKeys.set([InfoBannerKey.Closed]);
    store.actions.set([]);
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    const banner = element.querySelector('app-info-banner');
    const link = banner?.querySelector('a');
    expect(banner?.classList).toContain('info-banner-positive');
    expect(banner?.textContent).toContain('Ihren Bericht können Sie hier abrufen: Bericht');
    expect(link?.getAttribute('href')).toBe(
      `https://chartera.example.test/output/view/dossiergroup?correlationId=${detail.id}`
    );
    const click = new MouseEvent('click', { bubbles: true, cancelable: true });
    link?.dispatchEvent(click);
    expect(click.defaultPrevented).toBe(false);
    expect(dialogService.open).not.toHaveBeenCalled();
  });

  it.each([
    { partner: false, basis: LegalBasis.Gwg },
    { partner: true, basis: LegalBasis.Emkg }
  ])(
    'should keep the closed banner without a report link for partner $partner and legal basis $basis',
    ({ partner, basis }) => {
      const translations = TestBed.inject(TranslateService);
      translations.setTranslation('de', de);
      translations.use('de');
      employeeSubject.next(!partner);
      businessPartnerSubject.next(partner ? 'bp-1' : null);
      store.detail.set({ ...detail, status: AuditStatus.Closed, legalBasis: basis });
      store.bannerKeys.set([InfoBannerKey.Closed]);
      fixture.detectChanges();
      expect((fixture.nativeElement as HTMLElement).querySelector('app-info-banner a')).toBeNull();
    }
  );

  it('should stack employee banners with rich text and escaped file names without duplicate ids', (): void => {
    const translations = TestBed.inject(TranslateService);
    translations.setTranslation('de', de);
    translations.use('de');
    store.detail.set({
      ...detail,
      status: AuditStatus.AuditOngoing,
      documentReview: {
        status: 'DOCUMENTS_REQUIRED',
        flaggedFileNames: ['<b>proof.pdf</b>'],
        uploadedFileNames: [],
        lastRequestRemark: '<p>Bitte <strong>erneuern</strong></p><script>alert(1)</script>',
        lastRequestedAt: '2026-10-20T12:00:00'
      }
    });
    store.bannerKeys.set([InfoBannerKey.DocumentsRequired, InfoBannerKey.UploadReport]);
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    const banners = element.querySelectorAll('app-info-banner');
    expect(banners).toHaveLength(2);
    expect(banners[0].classList).toContain('info-banner-info');
    expect(banners[1].classList).toContain('info-banner-warning');
    expect(banners[0].querySelector('strong')?.textContent).toBe('erneuern');
    expect(banners[0].querySelector('li')?.textContent).toBe('<b>proof.pdf</b>');
    expect(banners[0].querySelector('li b')).toBeNull();
    expect(banners[0].querySelector('script')).toBeNull();
    expect(banners[1].querySelector('.info-banner-title')?.textContent).toBe('Bericht hochladen');
    expect(element.querySelectorAll('app-info-banner [id]')).toHaveLength(0);
  });

  it('should keep inline scheduling actions attached to their own banner in a stack', (): void => {
    const translations = TestBed.inject(TranslateService);
    translations.setTranslation('de', de);
    translations.use('de');
    store.detail.set({
      ...detail,
      auditOn: undefined,
      scheduling: { mode: SchedulingMode.DateRange, status: SchedulingStatus.AwaitingEmkConfirmation }
    });
    store.actions.set([{ key: ActionItemDto.KeyEnum.ConfirmAuditDate, enabled: true, primary: true }]);
    store.bannerKeys.set([InfoBannerKey.InitialDocumentsSubmitted, InfoBannerKey.AuditDateConfirmationRequired]);
    fixture.detectChanges();
    const banners = (fixture.nativeElement as HTMLElement).querySelectorAll('app-info-banner');
    expect(banners[0].querySelector('a')).toBeNull();
    banners[1].querySelector('a')?.click();
    expect(dialogService.open).toHaveBeenCalledWith(ConfirmAuditDateDialog, expect.anything());
  });

  it('given a successful empty selection when displaying details then renders no banner slot', (): void => {
    store.bannerKeys.set([]);
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('[data-test-id="audit-case-info-banner-slot"]')).toBeNull();
    expect(element.querySelector('[data-test-id="audit-case-info-banner-loading"]')).toBeNull();
    expect(element.querySelector('[data-test-id="audit-case-info-banner-error"]')).toBeNull();
  });

  it('given_language_change_when_displaying_banner_then_updates_title_text_and_inline_link', (): void => {
    const translations: TranslateService = TestBed.inject(TranslateService);
    translations.setTranslation('de', de);
    translations.setTranslation('en', {
      'i18n.detail.infoBanner.emk.AUDIT_DATE_CONFIRMATION_REQUIRED.title': 'Check date',
      'i18n.detail.infoBanner.emk.AUDIT_DATE_CONFIRMATION_REQUIRED.text':
        '<p>Please <a href="#audit-info-banner-action">check</a> the dates</p>'
    });
    translations.use('de');
    store.bannerKeys.set([InfoBannerKey.AuditDateConfirmationRequired]);
    store.actions.set([{ key: ActionItemDto.KeyEnum.ConfirmAuditDate, enabled: true, primary: true }]);
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('.info-banner-title')?.textContent).toBe('Termin prüfen');
    expect(element.querySelector('.info-banner-text a')?.textContent).toBe('prüfen');

    translations.use('en');
    fixture.detectChanges();
    expect(element.querySelector('.info-banner-title')?.textContent).toBe('Check date');
    expect(element.querySelector('.info-banner-text')?.textContent).toBe('Please check the dates');
    expect(element.querySelector('.info-banner-text a')?.textContent).toBe('check');
    expect(element.querySelector('.info-banner-link')).toBeNull();
  });

  it.each([false, true])(
    'given_canceled_audit_for_partner_%s_when_rendering_then_shows_red_banner_and_literal_reason',
    (partner: boolean): void => {
      const translations: TranslateService = TestBed.inject(TranslateService);
      translations.setTranslation('de', de);
      translations.use('de');
      employeeSubject.next(!partner);
      businessPartnerSubject.next(partner ? 'bp-1' : null);
      store.bannerKeys.set([InfoBannerKey.Canceled]);
      store.detail.set({
        ...detail,
        status: AuditStatus.Canceled,
        cancelReason: '<strong>Grund</strong>\n<script>alert(1)</script>'
      });
      fixture.detectChanges();
      const element: HTMLElement = fixture.nativeElement;
      expect(element.querySelector('app-info-banner')?.classList).toContain('info-banner-critical');
      expect(element.querySelector('.info-banner-title')?.textContent).toBe('Audit abgebrochen');
      expect(element.querySelector('.info-banner-text')?.textContent).toContain(
        'Begründung: <strong>Grund</strong>\n<script>alert(1)</script>'
      );
      expect(element.querySelector('.info-banner-text script')).toBeNull();
      expect(element.querySelector('.info-banner-text strong')).toBeNull();
      expect(element.querySelector('.info-banner-text p:last-child')?.textContent).toContain('\n');
      expect(element.querySelector('.info-banner-link')).toBeNull();
    }
  );

  it.each([
    {
      legalBasis: LegalBasis.Gwg,
      paragraphs: [
        'Guten Tag',
        'Als Inhaber der Zusatzbewilligung für den Handel mit Bankedelmetallen nach Artikel 42bis\u00a0EMKG (Finanzintermediäre im Sinne von Art. 2 Abs. 2, Bst. g des GwG) unterliegen Sie den allgemeinen Pflichten des GwG (Art. 9–10,a) sowie den spezifischen Sorgfaltspflichten (Art. 3–8 GwG), die in der GwV-BAZG konkretisiert sind. Gemäß Artikel 12 Bst. bter\u00a0GwG ist das Zentralamt die Aufsichtsbehörde.',
        'Um die GwG-Prüfungen planen zu können, bitten wir Sie, uns\u00a0innerhalb von 14 Tagen\u00a0drei mögliche Terminvorschläge mitzuteilen, die für Sie in Frage kommen und in denen die verantwortlichen Personen verfügbar sind'
      ]
    },
    {
      legalBasis: LegalBasis.Emkg,
      paragraphs: [
        'Guten Tag',
        'Für ihr ein geplantes Audit liegt wurde ein Zeitraum definiert. Wir bitten Sie, uns\u00a0innerhalb von 14 Tagen\u00a0drei mögliche Terminvorschläge mitzuteilen, die für Sie in Frage kommen und in denen die verantwortlichen Personen verfügbar sind'
      ]
    }
  ])(
    'given_proposals($legalBasis)_when_rendering_then_preserves_complete_text_and_literal_multiline_message',
    ({ legalBasis, paragraphs }: { legalBasis: LegalBasis; paragraphs: readonly string[] }): void => {
      const translations: TranslateService = TestBed.inject(TranslateService);
      translations.setTranslation('de', de);
      translations.use('de');
      employeeSubject.next(false);
      businessPartnerSubject.next('bp-1');
      store.bannerKeys.set([InfoBannerKey.AuditDateProposalsRequired]);
      const message: string = '<img src=x onerror=alert(1)>\n[strong]Text[/strong] & [action]keine Aktion[/action]';
      store.detail.set({
        ...detail,
        legalBasis,
        scheduling: {
          mode: SchedulingMode.DateRange,
          status: SchedulingStatus.AwaitingBpResponse,
          messageToBp: message
        }
      });
      fixture.detectChanges();
      const element: HTMLElement = fixture.nativeElement;
      expect(
        Array.from(
          element.querySelectorAll('.info-banner-text p'),
          (paragraph: Element): string | null => paragraph.textContent
        )
      ).toEqual([...paragraphs, `Weitere Informationen: ${message}`]);
      expect(element.querySelector('.info-banner-text a')).toBeNull();
      expect(element.querySelector('.info-banner-text img')).toBeNull();
      expect(element.querySelector('.info-banner-text strong')?.textContent).toBe('innerhalb von 14 Tagen');
      if (legalBasis === LegalBasis.Gwg) {
        expect(
          Array.from(
            element.querySelectorAll('.info-banner-text sup'),
            (suffix: Element): string | null => suffix.textContent
          )
        ).toEqual(['bis', 'ter']);
        expect(element.querySelector('.info-banner-text em')?.textContent).toBe('a');
        expect(element.querySelector('.info-banner-text p:last-child strong')?.textContent).toBe(
          'Weitere Informationen:'
        );
      } else {
        expect(element.querySelector('.info-banner-text sup')).toBeNull();
        expect(element.querySelector('.info-banner-text p:last-child strong')).toBeNull();
      }
    }
  );

  it('given_updated_translations_when_rendering_then_refreshes_title_and_inline_action_without_manual_subscription', (): void => {
    const translations: TranslateService = TestBed.inject(TranslateService);
    translations.setTranslation('de', de);
    translations.use('de');
    store.bannerKeys.set([InfoBannerKey.AuditDateConfirmationRequired]);
    store.actions.set([{ key: ActionItemDto.KeyEnum.ConfirmAuditDate, enabled: true, primary: true }]);
    fixture.detectChanges();
    translations.setTranslation(
      'de',
      {
        'i18n.detail.infoBanner.emk.AUDIT_DATE_CONFIRMATION_REQUIRED.title': 'Aktualisierter Titel',
        'i18n.detail.infoBanner.emk.AUDIT_DATE_CONFIRMATION_REQUIRED.text':
          '<p>Es liegen Terminvorschläge vor, bitte <a href="#audit-info-banner-action">jetzt prüfen</a></p>'
      },
      true
    );
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('.info-banner-title')?.textContent).toBe('Aktualisierter Titel');
    expect(element.querySelector('.info-banner-text a')?.textContent).toBe('jetzt prüfen');
  });

  it('given_changed_fallback_language_when_rendering_then_refreshes_translated_title_and_inline_action', (): void => {
    const translations: TranslateService = TestBed.inject(TranslateService);
    translations.setTranslation('en', {});
    translations.setTranslation('de', de);
    translations.setTranslation('fr', {
      'i18n.detail.infoBanner.emk.AUDIT_DATE_CONFIRMATION_REQUIRED.title': 'Titre de secours',
      'i18n.detail.infoBanner.emk.AUDIT_DATE_CONFIRMATION_REQUIRED.text':
        '<p>Veuillez <a href="#audit-info-banner-action">vérifier</a></p>'
    });
    translations.setFallbackLang('de');
    translations.use('en');
    store.bannerKeys.set([InfoBannerKey.AuditDateConfirmationRequired]);
    store.actions.set([{ key: ActionItemDto.KeyEnum.ConfirmAuditDate, enabled: true, primary: true }]);
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('.info-banner-title')?.textContent).toBe('Termin prüfen');

    translations.setFallbackLang('fr');
    fixture.detectChanges();
    expect(element.querySelector('.info-banner-title')?.textContent).toBe('Titre de secours');
    expect(element.querySelector('.info-banner-text')?.textContent).toBe('Veuillez vérifier');
    expect(element.querySelector('.info-banner-text a')?.textContent).toBe('vérifier');
  });

  it('given_gwg_proposals_when_rendering_then_preserves_feature_formatting_and_literal_partner_message', (): void => {
    const translations: TranslateService = TestBed.inject(TranslateService);
    translations.setTranslation('de', de);
    translations.use('de');
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    store.bannerKeys.set([InfoBannerKey.AuditDateProposalsRequired]);
    store.detail.set({
      ...detail,
      legalBasis: LegalBasis.Gwg,
      scheduling: {
        mode: SchedulingMode.DateRange,
        status: SchedulingStatus.AwaitingBpResponse,
        messageToBp: '<img src=x onerror=alert(1)>'
      }
    });
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('app-info-banner')?.classList).toContain('info-banner-warning');
    expect(element.querySelector('.info-banner-text')?.textContent).toContain(
      'Weitere Informationen: <img src=x onerror=alert(1)>'
    );
    expect(element.querySelector('.info-banner-text sup')?.textContent).toBe('bis');
    expect(element.querySelector('.info-banner-text strong')?.textContent).toBe('innerhalb von 14 Tagen');
    expect(element.querySelector('.info-banner-text img')).toBeNull();
  });

  it('given a new loading cycle when displaying details then waits for current detail and banner data', (): void => {
    store.bannerLoaded.set(false);
    fixture.detectChanges();
    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('app-info-banner')).toBeNull();
    expect(element.querySelector('[data-test-id="audit-case-info-banner-loading"]')).not.toBeNull();

    store.bannerLoaded.set(true);
    store.detailLoaded.set(false);
    fixture.detectChanges();
    expect(element.querySelector('app-info-banner')).toBeNull();
  });

  it('given previous audit data when recreating for another route then does not display the previous banner', (): void => {
    fixture.destroy();
    currentRouteAuditCaseId = '22222222-2222-4222-8222-222222222222';
    fixture = TestBed.createComponent(AuditCaseDetail);
    fixture.detectChanges();

    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('app-info-banner')).toBeNull();
  });

  it('given a banner failure without loaded details when rendering then still exposes the banner error', (): void => {
    store.detailLoaded.set(false);
    store.bannerLoaded.set(false);
    store.bannerError.set(new HttpErrorResponse({ status: 403 }));
    fixture.detectChanges();

    const element: HTMLElement = fixture.nativeElement;
    expect(element.querySelector('[data-test-id="audit-case-info-banner-error"]')?.textContent).toContain('(403)');
  });

  it.each([403, 404, 500])(
    'given a banner HTTP %s when displaying details then renders the explicit error',
    (status: number): void => {
      store.bannerKeys.set([]);
      store.bannerLoaded.set(false);
      store.bannerError.set(new HttpErrorResponse({ status }));
      fixture.detectChanges();
      const element: HTMLElement = fixture.nativeElement;
      expect(element.querySelector('app-info-banner')).toBeNull();
      expect(element.querySelector('[data-test-id="audit-case-info-banner-error"]')?.textContent).toContain(
        `(${status})`
      );
    }
  );

  it('renders the loaded detail shell and employee business partner tile', () => {
    expect(fixture.nativeElement.querySelector('[data-test-id="audit-case-info-banner-slot"]')).toBeTruthy();
    expect(fixture.nativeElement.querySelector('[data-test-id="audit-case-appointment-details"]')).toBeTruthy();
    expect(fixture.nativeElement.querySelector('[data-test-id="audit-case-business-partner"]')).toBeTruthy();
  });

  it('configures the appointment section and labels according to the feature definition', () => {
    expect(component['appointmentSectionConfig']).toEqual({
      title: { i18n: 'i18n.detail.appointment.title' }
    });

    const labels = Array.from(
      fixture.nativeElement.querySelectorAll('[data-test-id="audit-case-appointment-details"] .detail-label'),
      (label: Element) => label.textContent?.trim()
    );
    expect(labels).toEqual([
      'i18n.detail.appointment.date',
      'i18n.detail.appointment.requestedRange',
      'i18n.detail.appointment.duration',
      'i18n.detail.appointment.status.label'
    ]);
  });

  it('renders the audit duration with its day unit', () => {
    const durationField = fixture.nativeElement.querySelectorAll(
      '[data-test-id="audit-case-appointment-details"] .detail-field'
    )[2] as HTMLElement;

    expect(durationField.querySelectorAll('span')[1]?.textContent?.trim()).toBe(
      '2.5 i18n.detail.appointment.durationUnit'
    );
  });

  it('includes the business partner house number in the contact address', () => {
    expect(component['contactData']().address?.street).toBe('Bundesgasse 3');
  });

  it('does not render the employee business partner tile for a business partner view', () => {
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[data-test-id="audit-case-business-partner"]')).toBeFalsy();
  });

  it('shows a disabled primary action in the Quadrel page footer when the backend disables it', async () => {
    store.actions.set([
      {
        key: ActionItemDto.KeyEnum.ConfirmAuditDate,
        enabled: false,
        primary: true
      }
    ]);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const footer = fixture.nativeElement.querySelector(
      'footer [data-test-id="audit-case-primary-action"]'
    ) as HTMLElement | null;
    expect(footer).toBeTruthy();

    const primaryButton = footer?.querySelector('button') as HTMLButtonElement | undefined;
    expect(primaryButton?.disabled).toBe(true);
    expect(component['actionLabel'](store.actions()[0])).toBe('i18n.detail.action.CONFIRM_AUDIT_DATE');
  });

  it('givenEnabledEmkAction_whenEmployeeSelectsIt_thenOpensSeparateConfirmationDialog', () => {
    const action: ActionItemDto = { key: ActionItemDto.KeyEnum.ConfirmAuditDate, enabled: true, primary: true };
    store.detail.set({
      ...detail,
      scheduling: {
        mode: SchedulingMode.BindingRequest,
        status: SchedulingStatus.AwaitingEmkConfirmation,
        proposedAuditDates: ['2026-10-20']
      }
    });
    store.actions.set([action]);
    fixture.detectChanges();
    const emitSpy = jest.spyOn(component['actionSelected'], 'emit');

    component['selectAction'](action);

    expect(dialogService.open).toHaveBeenCalledWith(ConfirmAuditDateDialog, {
      title: { i18n: 'i18n.detail.confirmDate.title' },
      dialogSize: QdDialogSize.Default,
      injector: expect.anything(),
      viewContainerRef: expect.anything()
    });
    expect(emitSpy).not.toHaveBeenCalled();
  });

  it('givenPartnerOrDisabledOrStaleAction_whenSelectingConfirmation_thenDoesNotOpenDialog', () => {
    const action: ActionItemDto = { key: ActionItemDto.KeyEnum.ConfirmAuditDate, enabled: true, primary: true };
    store.detail.set({
      ...detail,
      scheduling: { mode: SchedulingMode.DateRange, status: SchedulingStatus.AwaitingEmkConfirmation }
    });
    store.actions.set([action]);
    fixture.detectChanges();

    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    fixture.detectChanges();
    component['selectAction'](action);
    employeeSubject.next(true);
    component['selectAction']({ ...action, enabled: false });
    store.actions.set([]);
    component['selectAction'](action);
    store.actions.set([action]);
    store.detail.set(detail);
    component['selectAction'](action);

    expect(dialogService.open).not.toHaveBeenCalled();
  });

  it('uses a single secondary action for a business partner', () => {
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    store.actions.set([
      {
        key: ActionItemDto.KeyEnum.ViewDocuments,
        enabled: false,
        primary: false
      }
    ]);
    fixture.detectChanges();

    const actions = component['topActions']();
    expect(actions).toHaveLength(1);
    expect(actions[0].isDisabled).toBe(true);
  });

  it('selects the manage documents label for a business partner in editable document statuses', () => {
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    const viewDocumentsAction: ActionItemDto = {
      key: ActionItemDto.KeyEnum.ViewDocuments,
      enabled: false,
      primary: false
    };
    const editableDocumentStatuses: AuditStatus[] = [AuditStatus.ReviewingDocuments, AuditStatus.AuditOngoing];

    editableDocumentStatuses.forEach((status: AuditStatus) => {
      store.detail.set({ ...detail, status });
      fixture.detectChanges();

      expect(component['actionLabel'](viewDocumentsAction)).toBe('i18n.detail.action.MANAGE_DOCUMENTS');
    });
  });

  it('selects the view documents label for employees and terminal business partner cases', () => {
    const viewDocumentsAction: ActionItemDto = {
      key: ActionItemDto.KeyEnum.ViewDocuments,
      enabled: false,
      primary: false
    };

    store.detail.set({ ...detail, status: AuditStatus.ReviewingDocuments });
    fixture.detectChanges();
    expect(component['actionLabel'](viewDocumentsAction)).toBe('i18n.detail.action.VIEW_DOCUMENTS');

    store.detail.set({ ...detail, status: AuditStatus.AuditOngoing });
    fixture.detectChanges();
    expect(component['actionLabel'](viewDocumentsAction)).toBe('i18n.detail.action.VIEW_DOCUMENTS');

    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    [AuditStatus.Closed, AuditStatus.Canceled].forEach((status: AuditStatus) => {
      store.detail.set({ ...detail, status });
      fixture.detectChanges();
      expect(component['actionLabel'](viewDocumentsAction)).toBe('i18n.detail.action.VIEW_DOCUMENTS');
    });
  });

  describe('view documents action', () => {
    const viewDocumentsAction: ActionItemDto = {
      key: ActionItemDto.KeyEnum.ViewDocuments,
      enabled: true,
      primary: false
    };

    it('should navigate to the audit input view with correlation ID and legal basis when selected from the menu', (): void => {
      store.detail.set({ ...detail, status: AuditStatus.AuditOngoing, legalBasis: LegalBasis.Gwg });
      store.actions.set([viewDocumentsAction]);

      component['topActions']()[0].handler();

      expect(browserLocation.href).toBe(
        `https://example.test/prezius-input/views/audit-inputs?correlationId=${detail.id}&legalBasis=GWG`
      );
      expect(notificationsService.add).not.toHaveBeenCalled();
    });

    it('should not navigate when the action is disabled', (): void => {
      component['selectAction']({ ...viewDocumentsAction, enabled: false });

      expect(browserLocation.href).toBe('https://example.test/prezius-audit/');
    });

    it('should not navigate when the loaded detail belongs to another route', (): void => {
      currentRouteAuditCaseId = '22222222-2222-4222-8222-222222222222';

      component['selectAction'](viewDocumentsAction);

      expect(browserLocation.href).toBe('https://example.test/prezius-audit/');
    });

    it.each([
      [
        'an invalid input root',
        (): Observable<ServiceUrlsResponseDto> =>
          of({ preziusInputServiceBaseUrl: 'javascript:alert(1)' } as ServiceUrlsResponseDto)
      ],
      ['a service URL error', (): Observable<ServiceUrlsResponseDto> => throwError(() => new Error('unavailable'))]
    ])(
      'should notify instead of navigating for %s',
      (_: string, response: () => Observable<ServiceUrlsResponseDto>): void => {
        serviceUrlsResponse = response();

        component['selectAction'](viewDocumentsAction);

        expect(browserLocation.href).toBe('https://example.test/prezius-audit/');
        expect(notificationsService.add).toHaveBeenCalledWith('shell', {
          state: 'critical',
          i18n: 'i18n.navigation.destinationUnavailable',
          showAsSnackbar: true
        });
      }
    );
  });

  it('forces a dropdown for one employee secondary action', () => {
    store.actions.set([
      {
        key: ActionItemDto.KeyEnum.CancelAudit,
        enabled: true,
        primary: false
      }
    ]);
    fixture.detectChanges();

    const actions = component['topActions']();
    expect(actions).toHaveLength(2);
    expect(actions[1].isHidden).toBe(true);
  });

  it('opens the start audit dialog and reloads after a successful confirmation', () => {
    dialogService.open.mockReturnValue({ closed: of(true) });
    const action: ActionItemDto = {
      key: ActionItemDto.KeyEnum.StartAudit,
      enabled: true,
      primary: false
    };

    component['selectAction'](action);

    expect(dialogService.open).toHaveBeenCalledWith(
      StartAuditDialog,
      expect.objectContaining({
        title: { i18n: 'i18n.detail.startAudit.title' },
        viewContainerRef: expect.anything()
      })
    );
    expect(store.reload).toHaveBeenCalled();
  });

  it('givenEnabledCloseAuditAction_whenEmployeeSelectsIt_thenOpensConfirmationAndReloadsAfterSuccess', (): void => {
    store.detail.set({ ...detail, status: AuditStatus.AuditOngoing });
    const action: ActionItemDto = { key: ActionItemDto.KeyEnum.CloseAudit, enabled: true, primary: false };
    store.actions.set([action]);
    fixture.detectChanges();
    dialogService.open.mockReturnValue({ closed: of(true) });
    const emitSpy = jest.spyOn(component['actionSelected'], 'emit');

    component['selectAction'](action);

    expect(dialogService.open).toHaveBeenCalledWith(
      CloseAuditDialog,
      expect.objectContaining({
        title: { i18n: 'i18n.detail.closeAudit.title' },
        dialogSize: QdDialogSize.Small,
        data: { auditCaseId: detail.id },
        viewContainerRef: expect.anything()
      })
    );
    expect(store.reload).toHaveBeenCalledTimes(1);
    expect(emitSpy).not.toHaveBeenCalled();
  });

  it('givenUnauthorizedStaleOrDisabledCloseAction_whenSelected_thenDoesNotOpenDialog', (): void => {
    store.detail.set({ ...detail, status: AuditStatus.AuditOngoing });
    const action: ActionItemDto = { key: ActionItemDto.KeyEnum.CloseAudit, enabled: true, primary: false };
    store.actions.set([action]);
    fixture.detectChanges();

    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    component['selectAction'](action);
    employeeSubject.next(true);
    businessPartnerSubject.next(null);
    component['selectAction']({ ...action, enabled: false });
    store.actions.set([]);
    component['selectAction'](action);
    store.actions.set([action]);
    store.detail.set({ ...detail, status: AuditStatus.Closed });
    component['selectAction'](action);
    store.detail.set({ ...detail, status: AuditStatus.AuditOngoing });
    store.detailLoaded.set(false);
    component['selectAction'](action);
    store.detailLoaded.set(true);
    currentRouteAuditCaseId = '22222222-2222-4222-8222-222222222222';
    component['selectAction'](action);

    expect(dialogService.open).not.toHaveBeenCalled();
  });

  it('givenRouteChangesWhileCloseDialogIsOpen_whenConfirmationReturns_thenDoesNotReloadAnotherAudit', (): void => {
    store.detail.set({ ...detail, status: AuditStatus.AuditOngoing });
    const action: ActionItemDto = { key: ActionItemDto.KeyEnum.CloseAudit, enabled: true, primary: false };
    store.actions.set([action]);
    fixture.detectChanges();
    const closed: Subject<unknown> = new Subject<unknown>();
    dialogService.open.mockReturnValue({ closed });

    component['selectAction'](action);
    currentRouteAuditCaseId = '22222222-2222-4222-8222-222222222222';
    store.auditCaseId.set(currentRouteAuditCaseId);
    closed.next(true);

    expect(store.reload).not.toHaveBeenCalled();
  });

  it('given the update audit date action when selected then opens its dialog without emitting', () => {
    const updateAction: ActionItemDto = {
      key: ActionItemDto.KeyEnum.UpdateAuditDate,
      enabled: true,
      primary: false
    };
    const emitSpy = jest.spyOn(component['actionSelected'], 'emit');

    component['selectAction'](updateAction);

    expect(dialogService.open).toHaveBeenCalledWith(UpdateAuditDateDialog, {
      title: { i18n: 'i18n.detail.action.UPDATE_AUDIT_DATE' },
      dialogSize: QdDialogSize.Small,
      injector: expect.anything()
    });
    expect(emitSpy).not.toHaveBeenCalled();
  });

  it('given an enabled cancel audit action when selected by an employee then opens its dialog without emitting', () => {
    const cancelAction: ActionItemDto = {
      key: ActionItemDto.KeyEnum.CancelAudit,
      enabled: true,
      primary: false
    };
    const emitSpy = jest.spyOn(component['actionSelected'], 'emit');

    component['selectAction'](cancelAction);

    expect(dialogService.open).toHaveBeenCalledWith(CancelAuditDialog, {
      title: { i18n: 'i18n.detail.cancelAudit.title' },
      dialogSize: QdDialogSize.Default,
      injector: expect.anything(),
      viewContainerRef: expect.anything()
    });
    expect(emitSpy).not.toHaveBeenCalled();
  });

  it('should open the request documents dialog when an employee selects the enabled action', (): void => {
    const requestAction: ActionItemDto = {
      key: ActionItemDto.KeyEnum.RequestDocuments,
      enabled: true,
      primary: false
    };
    const emitSpy = jest.spyOn(component['actionSelected'], 'emit');

    component['selectAction'](requestAction);

    expect(dialogService.open).toHaveBeenCalledWith(RequestDocumentsDialog, {
      title: { i18n: 'i18n.detail.requestDocuments.title' },
      dialogSize: QdDialogSize.Default,
      injector: expect.anything(),
      viewContainerRef: expect.anything()
    });
    expect(emitSpy).not.toHaveBeenCalled();
  });

  it('should not open the request documents dialog when the action is disabled', (): void => {
    component['selectAction']({ key: ActionItemDto.KeyEnum.RequestDocuments, enabled: false, primary: false });

    expect(dialogService.open).not.toHaveBeenCalled();
  });

  it('should not open the request documents dialog for a non-employee', (): void => {
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');

    component['selectAction']({ key: ActionItemDto.KeyEnum.RequestDocuments, enabled: true, primary: false });

    expect(dialogService.open).not.toHaveBeenCalled();
  });

  it('should submit the documents for review when a business partner selects the enabled action', (): void => {
    const submitAction: ActionItemDto = {
      key: ActionItemDto.KeyEnum.SubmitAuditDocuments,
      enabled: true,
      primary: true
    };
    const emitSpy = jest.spyOn(component['actionSelected'], 'emit');

    component['selectAction'](submitAction);

    expect(store.submitDocumentsForReview).toHaveBeenCalledTimes(1);
    expect(dialogService.open).not.toHaveBeenCalled();
    expect(emitSpy).not.toHaveBeenCalled();
  });

  it('given the schedule audit action when selected then opens the scheduling dialog with the rescheduling title', () => {
    const scheduleAction: ActionItemDto = {
      key: ActionItemDto.KeyEnum.ScheduleAudit,
      enabled: true,
      primary: false
    };

    component['selectAction'](scheduleAction);

    expect(dialogService.open).toHaveBeenCalledWith(StartAuditSchedulingDialog, {
      title: { i18n: 'i18n.detail.startScheduling.changeTitle' },
      dialogSize: QdDialogSize.Default,
      injector: expect.anything(),
      viewContainerRef: expect.anything()
    });
  });

  it('given no existing scheduling when selecting the schedule audit action then opens the initial scheduling dialog', () => {
    store.detail.set({ ...detail, scheduling: undefined });
    fixture.detectChanges();
    const scheduleAction: ActionItemDto = {
      key: ActionItemDto.KeyEnum.ScheduleAudit,
      enabled: true,
      primary: false
    };

    component['selectAction'](scheduleAction);

    expect(dialogService.open).toHaveBeenCalledWith(StartAuditSchedulingDialog, {
      title: { i18n: 'i18n.detail.startScheduling.title' },
      dialogSize: QdDialogSize.Default,
      injector: expect.anything(),
      viewContainerRef: expect.anything()
    });
  });

  it('given the API returns a null scheduling when selecting the schedule audit action then opens the initial scheduling dialog', () => {
    store.detail.set({ ...detail, scheduling: null } as unknown as AuditCaseDetailDto);
    fixture.detectChanges();
    const scheduleAction: ActionItemDto = {
      key: ActionItemDto.KeyEnum.ScheduleAudit,
      enabled: true,
      primary: false
    };

    component['selectAction'](scheduleAction);

    expect(dialogService.open).toHaveBeenCalledWith(StartAuditSchedulingDialog, {
      title: { i18n: 'i18n.detail.startScheduling.title' },
      dialogSize: QdDialogSize.Default,
      injector: expect.anything(),
      viewContainerRef: expect.anything()
    });
  });

  it('shows business partner and legal basis facets only in the employee view', () => {
    const facetNames = component['pageConfig']().headerFacets?.map(facet => facet.name);

    expect(facetNames).toEqual(['status', 'businessId', 'businessPartnerName', 'legalBasis']);
  });

  it('shows the application business ID facet for application-origin cases in the employee view', () => {
    store.detail.set({
      ...detail,
      auditOrigin: AuditOrigin.Application,
      applicationId: '22222222-2222-4222-8222-222222222222',
      applicationBusinessId: '251031-PMAP-00-000123',
      applicationType: 'NEW_REGISTRATION'
    });
    fixture.detectChanges();

    const facetNames = component['pageConfig']().headerFacets?.map(facet => facet.name);
    expect(facetNames).toEqual(['status', 'businessId', 'businessPartnerName', 'legalBasis', 'applicationBusinessId']);
  });

  it('shows only status, business ID and application business ID to business partners for application-origin cases', () => {
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    store.detail.set({
      ...detail,
      auditOrigin: AuditOrigin.Application,
      applicationId: '22222222-2222-4222-8222-222222222222',
      applicationBusinessId: '251031-PMAP-00-000123',
      applicationType: 'NEW_REGISTRATION'
    });
    fixture.detectChanges();

    const facetNames = component['pageConfig']().headerFacets?.map(facet => facet.name);
    expect(facetNames).toEqual(['status', 'businessId', 'applicationBusinessId']);
  });

  it('shows only status and business ID to business partners for manual cases', () => {
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    fixture.detectChanges();

    const facetNames = component['pageConfig']().headerFacets?.map(facet => facet.name);
    expect(facetNames).toEqual(['status', 'businessId']);
  });

  it('uses the business partner address country in the contact card', () => {
    store.detail.set({
      ...detail,
      businessPartner: { ...detail.businessPartner, addressCountry: 'DE' }
    });
    fixture.detectChanges();

    expect(component['contactData']().address?.countryCode).toBe('DE');
  });

  it('maps a date-range response to the appointment status translation key', () => {
    store.detail.set({
      ...detail,
      auditOn: undefined,
      scheduling: {
        mode: SchedulingMode.DateRange,
        status: SchedulingStatus.AwaitingBpResponse
      }
    });
    fixture.detectChanges();

    expect(component['appointmentStatusKey']()).toBe('i18n.detail.appointment.status.awaitingProposals');
  });

  it('renders the requested date range in the appointment details', () => {
    store.detail.set({
      ...detail,
      auditOn: undefined,
      scheduling: {
        mode: SchedulingMode.DateRange,
        status: SchedulingStatus.AwaitingBpResponse,
        requestedRangeStartOn: '2026-10-01',
        requestedRangeEndOn: '2026-10-14'
      }
    });
    fixture.detectChanges();

    const request = fixture.nativeElement.querySelector(
      '[data-test-id="audit-case-appointment-request"]'
    ) as HTMLElement;
    expect(request.textContent).toContain('i18n.detail.appointment.requestedRange');
    expect(request.textContent).toContain('01.10.2026');
    expect(request.textContent).toContain('14.10.2026');
  });

  it('renders the requested binding date in the appointment details', () => {
    store.detail.set({
      ...detail,
      auditOn: undefined,
      scheduling: {
        mode: SchedulingMode.BindingRequest,
        status: SchedulingStatus.AwaitingBpResponse,
        requestedAuditOn: '2026-10-20'
      }
    });
    fixture.detectChanges();

    const request = fixture.nativeElement.querySelector(
      '[data-test-id="audit-case-appointment-request"]'
    ) as HTMLElement;
    expect(request.textContent).toContain('i18n.detail.appointment.requestedDate');
    expect(request.textContent).toContain('20.10.2026');
  });

  it('givenOpenDateRangeForBusinessPartner_whenLoadingDetailAndActions_thenOpensProposalDialogOnce', () => {
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    store.detail.set({
      ...detail,
      scheduling: {
        mode: SchedulingMode.DateRange,
        status: SchedulingStatus.AwaitingBpResponse,
        requestedRangeStartOn: '2026-10-01',
        requestedRangeEndOn: '2026-10-14'
      }
    });
    store.actions.set([{ key: ActionItemDto.KeyEnum.ProposeAuditDates, enabled: true, primary: true }]);
    fixture.detectChanges();

    expect(dialogService.open).toHaveBeenCalledWith(ProposeAuditDatesDialog, {
      title: { i18n: 'i18n.detail.proposeDates.title' },
      dialogSize: QdDialogSize.Default,
      injector: expect.anything(),
      viewContainerRef: expect.anything()
    });
    store.reload();
    store.detailLoaded.set(false);
    store.detailLoaded.set(true);
    store.actionsLoaded.set(false);
    store.actionsLoaded.set(true);
    fixture.detectChanges();

    expect(dialogService.open).toHaveBeenCalledTimes(1);
  });

  it('givenNewAuditCaseNavigation_whenLoadingAnotherOpenDateRange_thenOpensAgain', () => {
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    store.actions.set([{ key: ActionItemDto.KeyEnum.ProposeAuditDates, enabled: true, primary: true }]);
    fixture.detectChanges();
    expect(dialogService.open).toHaveBeenCalledTimes(1);

    const nextCaseId: string = '22222222-2222-4222-8222-222222222222';
    currentRouteAuditCaseId = nextCaseId;
    store.auditCaseId.set(nextCaseId);
    store.detail.set({ ...detail, id: nextCaseId });
    fixture.detectChanges();

    expect(dialogService.open).toHaveBeenCalledTimes(2);
  });

  it('givenClosedAuditAfterLeavingPlanningDetail_whenOldProposalActionIsEnabled_thenDoesNotAutoOpen', () => {
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    store.actions.set([{ key: ActionItemDto.KeyEnum.ProposeAuditDates, enabled: true, primary: true }]);
    fixture.detectChanges();
    expect(dialogService.open).toHaveBeenCalledTimes(1);

    fixture.destroy();
    dialogService.open.mockClear();

    const closedCaseId: string = '22222222-2222-4222-8222-222222222222';
    currentRouteAuditCaseId = closedCaseId;
    store.auditCaseId.set(closedCaseId);
    store.detail.set({ ...detail, id: closedCaseId, status: AuditStatus.Closed });
    fixture = TestBed.createComponent(AuditCaseDetail);
    fixture.detectChanges();

    expect(dialogService.open).not.toHaveBeenCalled();
  });

  it('givenPreviousAuditState_whenOpeningAnotherAuditViaOverview_thenDoesNotReopenOldDialog', () => {
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    store.actions.set([{ key: ActionItemDto.KeyEnum.ProposeAuditDates, enabled: true, primary: true }]);
    fixture.detectChanges();
    expect(dialogService.open).toHaveBeenCalledTimes(1);

    fixture.destroy();
    dialogService.open.mockClear();
    const nextCaseId: string = '22222222-2222-4222-8222-222222222222';
    currentRouteAuditCaseId = nextCaseId;

    fixture = TestBed.createComponent(AuditCaseDetail);
    fixture.detectChanges();

    expect(dialogService.open).not.toHaveBeenCalled();

    store.auditCaseId.set(nextCaseId);
    store.detail.set({ ...detail, id: nextCaseId, status: AuditStatus.Closed });
    store.actions.set([{ key: ActionItemDto.KeyEnum.ViewDocuments, enabled: false, primary: false }]);
    fixture.detectChanges();

    expect(dialogService.open).not.toHaveBeenCalled();
  });

  it('givenCanceledAudit_whenOldProposalActionIsStillEnabled_thenDoesNotAutoOpen', () => {
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    store.detail.set({ ...detail, status: AuditStatus.Canceled });
    store.actions.set([{ key: ActionItemDto.KeyEnum.ProposeAuditDates, enabled: true, primary: true }]);
    fixture.detectChanges();

    expect(dialogService.open).not.toHaveBeenCalled();
  });

  it('givenDetailFromAnotherAudit_whenProposalActionIsEnabled_thenDoesNotAutoOpen', () => {
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    store.detail.set({ ...detail, id: '22222222-2222-4222-8222-222222222222' });
    store.actions.set([{ key: ActionItemDto.KeyEnum.ProposeAuditDates, enabled: true, primary: true }]);
    fixture.detectChanges();

    expect(dialogService.open).not.toHaveBeenCalled();
  });

  it('givenReviewingAuditWithOpenProposals_whenLoaded_thenAutoOpensOnce', () => {
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    store.detail.set({ ...detail, status: AuditStatus.ReviewingDocuments });
    store.actions.set([{ key: ActionItemDto.KeyEnum.ProposeAuditDates, enabled: true, primary: true }]);
    fixture.detectChanges();

    expect(dialogService.open).toHaveBeenCalledTimes(1);
  });

  it('givenClosedAudit_whenNavigatingToAnotherEligibleAudit_thenAutoOpensForNewAudit', () => {
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    store.detail.set({ ...detail, status: AuditStatus.Closed });
    store.actions.set([{ key: ActionItemDto.KeyEnum.ProposeAuditDates, enabled: true, primary: true }]);
    fixture.detectChanges();
    expect(dialogService.open).not.toHaveBeenCalled();

    const nextCaseId: string = '22222222-2222-4222-8222-222222222222';
    currentRouteAuditCaseId = nextCaseId;
    store.auditCaseId.set(nextCaseId);
    store.detail.set({ ...detail, id: nextCaseId });
    fixture.detectChanges();

    expect(dialogService.open).toHaveBeenCalledTimes(1);
  });

  it('givenOpenDateRange_whenActionsNotLoadedOrNotEnabled_thenDoesNotAutoOpen', () => {
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    store.actionsLoaded.set(false);
    store.actions.set([{ key: ActionItemDto.KeyEnum.ProposeAuditDates, enabled: true, primary: true }]);
    fixture.detectChanges();
    expect(dialogService.open).not.toHaveBeenCalled();

    store.actionsLoaded.set(true);
    store.actions.set([{ key: ActionItemDto.KeyEnum.ProposeAuditDates, enabled: false, primary: true }]);
    fixture.detectChanges();
    expect(dialogService.open).not.toHaveBeenCalled();
  });

  it('givenEmployeeOrDifferentPartnerOrBindingRequest_whenLoading_thenDoesNotAutoOpen', () => {
    store.actions.set([{ key: ActionItemDto.KeyEnum.ProposeAuditDates, enabled: true, primary: true }]);
    fixture.detectChanges();
    expect(dialogService.open).not.toHaveBeenCalled();

    employeeSubject.next(false);
    businessPartnerSubject.next('bp-other');
    fixture.detectChanges();
    expect(dialogService.open).not.toHaveBeenCalled();

    businessPartnerSubject.next('bp-1');
    store.detail.set({
      ...detail,
      scheduling: { mode: SchedulingMode.BindingRequest, status: SchedulingStatus.AwaitingBpResponse }
    });
    fixture.detectChanges();
    expect(dialogService.open).not.toHaveBeenCalled();
  });

  it('givenProposalAction_whenManuallySelected_thenOpensOnlyDateRangeDialog', () => {
    const action: ActionItemDto = { key: ActionItemDto.KeyEnum.ProposeAuditDates, enabled: true, primary: true };
    const emitSpy = jest.spyOn(component['actionSelected'], 'emit');

    component['selectAction'](action);
    expect(dialogService.open).toHaveBeenCalledWith(ProposeAuditDatesDialog, expect.anything());
    expect(emitSpy).not.toHaveBeenCalled();

    dialogService.open.mockClear();
    store.detail.set({
      ...detail,
      scheduling: { mode: SchedulingMode.BindingRequest, status: SchedulingStatus.AwaitingBpResponse }
    });
    fixture.detectChanges();
    component['selectAction'](action);
    expect(dialogService.open).not.toHaveBeenCalled();
  });

  it('givenOwnedBindingRequest_whenDetailAndEnabledActionLoaded_thenOpensAcceptanceOnce', () => {
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    store.actionsLoaded.set(false);
    store.detail.set({
      ...detail,
      scheduling: {
        mode: SchedulingMode.BindingRequest,
        status: SchedulingStatus.AwaitingBpResponse,
        requestedAuditOn: '2026-10-20'
      }
    });
    store.actions.set([{ key: ActionItemDto.KeyEnum.ReviewAuditRequest, enabled: true, primary: true }]);
    fixture.detectChanges();
    expect(dialogService.open).not.toHaveBeenCalled();

    store.actionsLoaded.set(true);
    fixture.detectChanges();
    expect(dialogService.open).toHaveBeenCalledWith(
      AcceptAuditDateDialog,
      expect.objectContaining({ title: { i18n: 'i18n.detail.acceptDate.title' } })
    );
    store.detailLoaded.set(false);
    store.detailLoaded.set(true);
    fixture.detectChanges();
    expect(dialogService.open).toHaveBeenCalledTimes(1);
  });

  it('givenPreviousBindingRequest_whenOpeningClosedAuditViaOverview_thenDoesNotReopenAcceptance', () => {
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    store.detail.set({
      ...detail,
      scheduling: { mode: SchedulingMode.BindingRequest, status: SchedulingStatus.AwaitingBpResponse }
    });
    store.actions.set([{ key: ActionItemDto.KeyEnum.ReviewAuditRequest, enabled: true, primary: true }]);
    fixture.detectChanges();
    expect(dialogService.open).toHaveBeenCalledWith(AcceptAuditDateDialog, expect.anything());

    fixture.destroy();
    dialogService.open.mockClear();
    const closedCaseId: string = '22222222-2222-4222-8222-222222222222';
    currentRouteAuditCaseId = closedCaseId;
    fixture = TestBed.createComponent(AuditCaseDetail);
    fixture.detectChanges();
    expect(dialogService.open).not.toHaveBeenCalled();

    store.auditCaseId.set(closedCaseId);
    store.detail.set({ ...detail, id: closedCaseId, status: AuditStatus.Closed });
    fixture.detectChanges();
    expect(dialogService.open).not.toHaveBeenCalled();
  });

  it('givenInvalidBindingOwnershipActionOrStatus_whenLoading_thenDoesNotOpen', () => {
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-other');
    store.detail.set({
      ...detail,
      scheduling: { mode: SchedulingMode.BindingRequest, status: SchedulingStatus.AwaitingBpResponse }
    });
    store.actions.set([{ key: ActionItemDto.KeyEnum.ReviewAuditRequest, enabled: true, primary: true }]);
    fixture.detectChanges();
    expect(dialogService.open).not.toHaveBeenCalled();

    businessPartnerSubject.next('bp-1');
    store.actions.set([{ key: ActionItemDto.KeyEnum.ReviewAuditRequest, enabled: false, primary: true }]);
    fixture.detectChanges();
    expect(dialogService.open).not.toHaveBeenCalled();

    store.actions.set([{ key: ActionItemDto.KeyEnum.ReviewAuditRequest, enabled: true, primary: true }]);
    store.detail.set({
      ...detail,
      scheduling: { mode: SchedulingMode.BindingRequest, status: SchedulingStatus.AwaitingEmkConfirmation }
    });
    fixture.detectChanges();
    expect(dialogService.open).not.toHaveBeenCalled();
  });

  it('givenBindingAction_whenSelectedByOwner_thenOpensAcceptanceButNeverForEmployee', () => {
    const action: ActionItemDto = { key: ActionItemDto.KeyEnum.ReviewAuditRequest, enabled: true, primary: true };
    store.detail.set({
      ...detail,
      scheduling: { mode: SchedulingMode.BindingRequest, status: SchedulingStatus.AwaitingBpResponse }
    });
    store.actions.set([action]);
    fixture.detectChanges();
    component['selectAction'](action);
    expect(dialogService.open).not.toHaveBeenCalled();

    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    fixture.detectChanges();
    dialogService.open.mockClear();
    component['selectAction'](action);
    expect(dialogService.open).toHaveBeenCalledWith(AcceptAuditDateDialog, expect.anything());
  });

  it('givenAcceptance_whenRequestingAlternativesAndGoingBack_thenNavigatesWithoutPosting', () => {
    employeeSubject.next(false);
    businessPartnerSubject.next('bp-1');
    store.detail.set({
      ...detail,
      scheduling: { mode: SchedulingMode.BindingRequest, status: SchedulingStatus.AwaitingBpResponse }
    });
    const action: ActionItemDto = { key: ActionItemDto.KeyEnum.ReviewAuditRequest, enabled: true, primary: true };
    store.actions.set([action]);
    const acceptanceClosed = new Subject<unknown>();
    const alternativesClosed = new Subject<unknown>();
    dialogService.open
      .mockReturnValueOnce({ closed: acceptanceClosed })
      .mockReturnValueOnce({ closed: alternativesClosed })
      .mockReturnValueOnce({ closed: of(undefined) });
    fixture.detectChanges();

    acceptanceClosed.next('alternatives');
    expect(dialogService.open).toHaveBeenNthCalledWith(
      2,
      BindingAlternativeDatesDialog,
      expect.objectContaining({ title: { i18n: 'i18n.detail.bindingAlternatives.title' } })
    );
    alternativesClosed.next('back');
    expect(dialogService.open).toHaveBeenNthCalledWith(3, AcceptAuditDateDialog, expect.anything());
    expect(store.reload).not.toHaveBeenCalled();
  });
});
