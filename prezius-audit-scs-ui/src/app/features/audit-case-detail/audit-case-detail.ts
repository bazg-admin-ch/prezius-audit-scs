import { CommonModule, DatePipe } from '@angular/common';
import {
  Component,
  computed,
  DestroyRef,
  effect,
  inject,
  Injector,
  output,
  Signal,
  ViewContainerRef
} from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import {
  QD_PAGE_OBJECT_RESOLVER_TOKEN,
  QdButtonModule,
  QdContactCardModule,
  QdContactData,
  QdDialogService,
  QdDialogSize,
  QdMenuButtonConfig,
  QdNotificationsService,
  QdPageConfigCustom,
  QdPageHeaderFacetConfig,
  QdPageModule,
  QdSectionConfig,
  QdSectionModule,
  QdSpinnerModule
} from '@quadrel-enterprise-ui/framework';
import { TranslateModule } from '@ngx-translate/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { take } from 'rxjs';
import {
  ActionItemDto,
  AuditCaseDetailDto,
  AuditOrigin,
  AuditStatus,
  InfoBannerKey,
  SchedulingMode,
  SchedulingStatus,
  ServiceUrlsResponseDto,
  ServiceURLsService
} from '../../modules/openapi';
import { AuthorizationService } from '../../shared/services/authorization.service';
import { AuditCaseDetailResolver, AuditCaseDetailPageObject } from './audit-case-detail.resolver';
import { AuditCaseDetailStore } from './audit-case-detail.store';
import { StartAuditSchedulingDialog } from './dialog/start-audit-scheduling/start-audit-scheduling-dialog';
import { ProposeAuditDatesDialog } from './dialog/propose-audit-dates/propose-audit-dates-dialog';
import { UpdateAuditDateDialog } from './dialog/update-audit-date/update-audit-date-dialog';
import { StartAuditDialog } from './dialog/start-audit/start-audit-dialog';
import { AcceptAuditDateDialog } from './dialog/accept-audit-date/accept-audit-date-dialog';
import { BindingAlternativeDatesDialog } from './dialog/binding-alternative-dates/binding-alternative-dates-dialog';
import { ConfirmAuditDateDialog } from './dialog/confirm-audit-date/confirm-audit-date-dialog';
import { CancelAuditDialog } from './dialog/cancel-audit/cancel-audit-dialog';
import { CloseAuditDialog } from './dialog/close-audit/close-audit-dialog';
import { RequestDocumentsDialog } from './dialog/request-documents/request-documents-dialog';
import { InfoBanner } from './info-banner/info-banner';
import { AuditInfoBannerConfig, AuditInfoBannerService } from './services/audit-info-banner.service';
import { DeleteAuditCaseDialog } from './dialog/delete-audit-case/delete-audit-case-dialog';
import { AppPaths } from '../../app-routing-paths';
import { AuditProgressTable } from './progress-table/audit-progress-table';
import { buildAuditInputsUrl } from './services/audit-input-url';
import { APP_BROWSER_LOCATION } from '../../shared/browser-location';

@Component({
  selector: 'app-audit-case-detail',
  templateUrl: './audit-case-detail.html',
  styleUrls: ['./audit-case-detail.scss'],
  standalone: true,
  providers: [
    {
      provide: QD_PAGE_OBJECT_RESOLVER_TOKEN,
      useClass: AuditCaseDetailResolver
    }
  ],
  imports: [
    CommonModule,
    DatePipe,
    QdButtonModule,
    QdContactCardModule,
    QdPageModule,
    QdSectionModule,
    QdSpinnerModule,
    TranslateModule,
    InfoBanner,
    AuditProgressTable
  ]
})
export class AuditCaseDetail {
  protected readonly AuditStatus = AuditStatus;
  protected readonly SchedulingMode = SchedulingMode;
  private readonly authorizationService = inject(AuthorizationService);
  private readonly dialogService = inject(QdDialogService);
  private readonly viewContainerRef = inject(ViewContainerRef);
  private readonly injector = inject(Injector);
  private readonly activeRoute = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly serviceUrlsService = inject(ServiceURLsService);
  private readonly browserLocation = inject(APP_BROWSER_LOCATION);
  private readonly notificationsService = inject(QdNotificationsService);
  protected readonly detailStore = inject(AuditCaseDetailStore);
  private readonly infoBannerService: AuditInfoBannerService = inject(AuditInfoBannerService);
  protected readonly infoBanners = computed((): AuditInfoBannerConfig[] => {
    const detail: AuditCaseDetailDto | null = this.loadedDetail();
    const keys: InfoBannerKey[] = this.detailStore.bannerKeys();
    if (
      !detail ||
      !this.detailStore.bannerLoaded() ||
      detail.id !== this.detailStore.auditCaseId() ||
      this.activeRoute.snapshot.paramMap.get('auditCaseId') !== detail.id ||
      (!this.authorizedAsEmployee() && !this.businessPartnerView())
    ) {
      return [];
    }
    return keys.map(key => this.infoBannerService.resolve(key, this.businessPartnerView(), detail));
  });
  protected infoBannerAction(banner: AuditInfoBannerConfig): ActionItemDto | null {
    const key: ActionItemDto.KeyEnum | undefined = banner.actionKey;
    return this.detailStore.actionsLoaded()
      ? (this.detailStore.actions().find((action: ActionItemDto): boolean => action.key === key && action.enabled) ??
          null)
      : null;
  }
  private schedulingDialogOpenedAutomatically = false;
  private lastVisitedCaseId: string | null = null;

  protected readonly actionSelected = output<ActionItemDto>();
  protected readonly authorizedAsEmployee: Signal<boolean> = toSignal(
    this.authorizationService.isAuthorizedAsEmployee(),
    {
      initialValue: false
    }
  );
  private readonly authorizedBusinessPartnerId: Signal<string | null> = toSignal(
    this.authorizationService.getAuthorizedBusinessPartnerId(),
    { initialValue: null }
  );

  protected readonly businessPartnerView = computed(
    () => !this.authorizedAsEmployee() && this.authorizedBusinessPartnerId() !== null
  );
  private readonly autoOpenSchedulingDialog = effect((): void => {
    const auditCaseId: string = this.detailStore.auditCaseId();
    if (auditCaseId !== this.lastVisitedCaseId) {
      this.lastVisitedCaseId = auditCaseId;
      this.schedulingDialogOpenedAutomatically = false;
    }
    if (this.schedulingDialogOpenedAutomatically) {
      return;
    }
    const mode: SchedulingMode | null = this.autoOpenSchedulingMode(auditCaseId);
    if (!mode) {
      return;
    }
    this.schedulingDialogOpenedAutomatically = true;
    if (mode === SchedulingMode.BindingRequest) {
      this.openAcceptAuditDateDialog();
    } else {
      this.openProposeAuditDatesDialog();
    }
  });
  protected readonly loadedDetail = computed(() =>
    this.detailStore.detailLoaded() ? this.detailStore.detail() : null
  );
  protected readonly primaryAction = computed(
    () => this.detailStore.actions().find((action: ActionItemDto) => action.primary) ?? null
  );
  protected readonly appointmentStatusKey = computed<string>(() => {
    const detail: AuditCaseDetailDto | null = this.detailStore.detail();
    if (detail?.auditOn) {
      return 'i18n.detail.appointment.status.confirmed';
    }
    if (!detail?.scheduling) {
      return 'i18n.detail.appointment.status.notScheduled';
    }
    if (detail.scheduling.status === SchedulingStatus.AwaitingEmkConfirmation) {
      return 'i18n.detail.appointment.status.awaitingEmkConfirmation';
    }
    return detail.scheduling.mode === SchedulingMode.DateRange
      ? 'i18n.detail.appointment.status.awaitingProposals'
      : 'i18n.detail.appointment.status.awaitingAcceptance';
  });
  protected readonly appointmentRequestLabelKey = computed<string>(() => {
    const scheduling = this.detailStore.detail()?.scheduling;
    return scheduling?.mode === SchedulingMode.DateRange
      ? 'i18n.detail.appointment.requestedRange'
      : 'i18n.detail.appointment.requestedDate';
  });

  protected readonly contactData: Signal<QdContactData> = computed(() => {
    const businessPartner = this.detailStore.detail()?.businessPartner;
    return {
      contactFunction: { i18n: 'i18n.detail.businessPartner.contactFunction' },
      companyName: businessPartner?.name ?? '',
      businessPartnerId: businessPartner?.id,
      address: {
        street: [businessPartner?.addressStreet, businessPartner?.addressNumber]
          .filter((value): value is string => Boolean(value))
          .join(' '),
        countryCode: businessPartner?.addressCountry ?? '',
        postalCode: businessPartner?.addressZipCode ?? '',
        city: businessPartner?.addressCity ?? ''
      },
      phoneNumber: businessPartner?.phoneNumber ?? '',
      emailAddress: businessPartner?.email ?? ''
    };
  });

  protected readonly appointmentSectionConfig: QdSectionConfig = {
    title: { i18n: 'i18n.detail.appointment.title' }
  };

  protected readonly pageConfig: Signal<QdPageConfigCustom<AuditCaseDetailPageObject>> = computed(() => {
    const detail: AuditCaseDetailDto | null = this.detailStore.detail();
    const employeeFacets = this.authorizedAsEmployee()
      ? [
          {
            name: 'businessPartnerName' as const,
            label: { i18n: 'i18n.detail.businessPartner.name' },
            options: { type: 'value' as const }
          },
          {
            name: 'legalBasis' as const,
            label: { i18n: 'i18n.detail.legalBasis' },
            options: { type: 'value' as const, i18ns: 'i18n.detail.legalBasis' }
          }
        ]
      : [];
    const applicationFacets =
      detail?.auditOrigin === AuditOrigin.Application
        ? [
            {
              name: 'applicationBusinessId' as const,
              label: { i18n: 'i18n.detail.applicationBusinessId' },
              options: { type: 'value' as const }
            }
          ]
        : [];
    const headerFacets: QdPageHeaderFacetConfig<AuditCaseDetailPageObject>[] = detail
      ? [
          {
            name: 'status' as const,
            label: { i18n: 'i18n.detail.auditCase.status' },
            options: {
              type: 'status' as const,
              state: {
                PLANNING: 'warning',
                REVIEWING_DOCUMENTS: 'warning',
                AUDIT_ONGOING: 'info',
                CLOSED: 'positive',
                CANCELED: 'critical'
              },
              i18ns: 'i18n.detail.auditCase.status'
            }
          },
          {
            name: 'businessId' as const,
            label: { i18n: 'i18n.detail.auditCase.businessId' },
            options: { type: 'value' as const }
          },
          ...employeeFacets,
          ...applicationFacets
        ]
      : [];
    return {
      title: { i18n: 'i18n.detail.page.title' },
      pageType: 'custom',
      headerFacets,
      pageTypeConfig: {
        customActions: this.topActions()
      }
    };
  });

  protected selectInfoBannerAction(banner: AuditInfoBannerConfig): void {
    const action: ActionItemDto | null = this.infoBannerAction(banner);
    if (action) {
      this.selectAction(action);
    }
  }

  protected actionLabel(action: ActionItemDto): string {
    if (action.key === ActionItemDto.KeyEnum.ScheduleAudit) {
      return this.detailStore.detail()?.scheduling
        ? 'i18n.detail.action.changeSchedule'
        : 'i18n.detail.action.schedule';
    }
    const status: AuditStatus | undefined = this.detailStore.detail()?.status;
    if (
      action.key === ActionItemDto.KeyEnum.ViewDocuments &&
      this.businessPartnerView() &&
      (status === AuditStatus.ReviewingDocuments || status === AuditStatus.AuditOngoing)
    ) {
      return 'i18n.detail.action.MANAGE_DOCUMENTS';
    }
    return `i18n.detail.action.${action.key}`;
  }

  protected selectAction(action: ActionItemDto): void {
    if (action.key === ActionItemDto.KeyEnum.DeleteManualAuditCase) {
      if (action.enabled) {
        this.openDeleteDialog(this.detailStore.auditCaseId());
      }
      return;
    }
    if (action.key === ActionItemDto.KeyEnum.CloseAudit) {
      if (action.enabled) {
        const auditCaseId: string = this.detailStore.auditCaseId();
        if (this.canCloseAuditCase(auditCaseId)) {
          this.openCloseAuditDialog(auditCaseId);
        }
      }
      return;
    }
    if (action.key === ActionItemDto.KeyEnum.SubmitAuditDocuments) {
      this.detailStore.submitDocumentsForReview().pipe(takeUntilDestroyed(this.destroyRef)).subscribe();
      return;
    }
    if (action.key === ActionItemDto.KeyEnum.ConfirmAuditDate) {
      if (
        action.enabled &&
        this.authorizedAsEmployee() &&
        this.detailStore.detail()?.scheduling?.status === SchedulingStatus.AwaitingEmkConfirmation &&
        this.detailStore
          .actions()
          .some((item: ActionItemDto): boolean => item.key === ActionItemDto.KeyEnum.ConfirmAuditDate && item.enabled)
      ) {
        this.dialogService.open(ConfirmAuditDateDialog, {
          title: { i18n: 'i18n.detail.confirmDate.title' },
          dialogSize: QdDialogSize.Default,
          injector: this.injector,
          viewContainerRef: this.viewContainerRef
        });
      }
      return;
    }
    if (action.key === ActionItemDto.KeyEnum.ReviewAuditRequest) {
      if (action.enabled && this.canReviewBindingRequest()) {
        this.schedulingDialogOpenedAutomatically = true;
        this.openAcceptAuditDateDialog();
      }
      return;
    }
    if (action.key === ActionItemDto.KeyEnum.ProposeAuditDates) {
      if (this.detailStore.detail()?.scheduling?.mode === SchedulingMode.DateRange) {
        this.schedulingDialogOpenedAutomatically = true;
        this.openProposeAuditDatesDialog();
      }
      return;
    }
    if (action.key === ActionItemDto.KeyEnum.ScheduleAudit) {
      this.openStartAuditSchedulingDialog();
      return;
    }
    if (action.key === ActionItemDto.KeyEnum.StartAudit) {
      this.openStartAuditDialog();
      return;
    }
    if (action.key === ActionItemDto.KeyEnum.UpdateAuditDate) {
      this.dialogService.open(UpdateAuditDateDialog, {
        title: { i18n: 'i18n.detail.action.UPDATE_AUDIT_DATE' },
        dialogSize: QdDialogSize.Small,
        injector: this.injector
      });
      return;
    }
    if (action.key === ActionItemDto.KeyEnum.CancelAudit) {
      if (action.enabled && this.authorizedAsEmployee()) {
        this.dialogService.open(CancelAuditDialog, {
          title: { i18n: 'i18n.detail.cancelAudit.title' },
          dialogSize: QdDialogSize.Default,
          injector: this.injector,
          viewContainerRef: this.viewContainerRef
        });
      }
      return;
    }
    if (action.key === ActionItemDto.KeyEnum.RequestDocuments) {
      if (action.enabled && this.authorizedAsEmployee()) {
        this.dialogService.open(RequestDocumentsDialog, {
          title: { i18n: 'i18n.detail.requestDocuments.title' },
          dialogSize: QdDialogSize.Default,
          injector: this.injector,
          viewContainerRef: this.viewContainerRef
        });
      }
      return;
    }
    if (action.key === ActionItemDto.KeyEnum.ViewDocuments) {
      if (action.enabled) {
        this.navigateToAuditInputs();
      }
      return;
    }
    this.actionSelected.emit(action);
  }

  private navigateToAuditInputs(): void {
    const detail: AuditCaseDetailDto | null = this.detailStore.detail();
    const auditCaseId: string = this.detailStore.auditCaseId();
    if (
      !this.detailStore.detailLoaded() ||
      detail?.id !== auditCaseId ||
      this.activeRoute.snapshot.paramMap.get('auditCaseId') !== auditCaseId
    ) {
      return;
    }
    this.serviceUrlsService
      .getServiceUrls()
      .pipe(take(1), takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (urls: ServiceUrlsResponseDto): void => {
          const url: string | null = buildAuditInputsUrl(urls.preziusInputServiceBaseUrl, detail.id, detail.legalBasis);
          if (!url) {
            this.notifyUnavailableDestination();
            return;
          }
          this.browserLocation.href = url;
        },
        error: (): void => this.notifyUnavailableDestination()
      });
  }

  private notifyUnavailableDestination(): void {
    this.notificationsService.add('shell', {
      state: 'critical',
      i18n: 'i18n.navigation.destinationUnavailable',
      showAsSnackbar: true
    });
  }

  private openDeleteDialog(auditCaseId: string): void {
    const dialogRef = this.dialogService.open(DeleteAuditCaseDialog, {
      title: { i18n: 'i18n.deleteAudit.title' },
      dialogSize: QdDialogSize.Default,
      data: { auditCaseId },
      injector: this.injector,
      viewContainerRef: this.viewContainerRef
    });
    dialogRef.closed.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((result: unknown): void => {
      if (
        result === true &&
        this.detailStore.auditCaseId() === auditCaseId &&
        this.activeRoute.snapshot.paramMap.get('auditCaseId') === auditCaseId
      ) {
        void this.router.navigate([AppPaths.Overview]);
      }
    });
  }

  private canCloseAuditCase(auditCaseId: string): boolean {
    const detail: AuditCaseDetailDto | null = this.detailStore.detail();
    return (
      this.authorizedAsEmployee() &&
      this.detailStore.detailLoaded() &&
      this.detailStore.actionsLoaded() &&
      detail?.id === auditCaseId &&
      detail.status === AuditStatus.AuditOngoing &&
      this.activeRoute.snapshot.paramMap.get('auditCaseId') === auditCaseId &&
      this.detailStore
        .actions()
        .some((item: ActionItemDto): boolean => item.key === ActionItemDto.KeyEnum.CloseAudit && item.enabled)
    );
  }

  private openCloseAuditDialog(auditCaseId: string): void {
    const dialogRef = this.dialogService.open(CloseAuditDialog, {
      title: { i18n: 'i18n.detail.closeAudit.title' },
      dialogSize: QdDialogSize.Small,
      data: { auditCaseId },
      injector: this.injector,
      viewContainerRef: this.viewContainerRef
    });
    dialogRef.closed.subscribe((result: unknown): void => {
      if (
        result === true &&
        this.detailStore.auditCaseId() === auditCaseId &&
        this.activeRoute.snapshot.paramMap.get('auditCaseId') === auditCaseId
      ) {
        this.detailStore.reload();
      }
    });
  }

  private autoOpenSchedulingMode(auditCaseId: string): SchedulingMode | null {
    const detail: AuditCaseDetailDto | null = this.detailStore.detail();
    // The route-scoped store can still contain the previous audit when this component is recreated.
    if (
      !this.detailStore.detailLoaded() ||
      !this.detailStore.actionsLoaded() ||
      detail?.id !== auditCaseId ||
      this.activeRoute.snapshot.paramMap.get('auditCaseId') !== auditCaseId
    ) {
      return null;
    }

    const isOpenAudit: boolean =
      detail.status === AuditStatus.Planning || detail.status === AuditStatus.ReviewingDocuments;
    const isAuthorizedPartner: boolean =
      !this.authorizedAsEmployee() && this.authorizedBusinessPartnerId() === detail.businessPartner.id;
    if (!isOpenAudit || !isAuthorizedPartner || detail.scheduling?.status !== SchedulingStatus.AwaitingBpResponse) {
      return null;
    }

    const mode: SchedulingMode = detail.scheduling.mode;
    const actionKey: ActionItemDto.KeyEnum =
      mode === SchedulingMode.DateRange
        ? ActionItemDto.KeyEnum.ProposeAuditDates
        : ActionItemDto.KeyEnum.ReviewAuditRequest;
    const action: ActionItemDto | undefined = this.detailStore
      .actions()
      .find((item: ActionItemDto): boolean => item.key === actionKey);

    return action?.enabled ? mode : null;
  }

  private openStartAuditSchedulingDialog(): void {
    const isRescheduling: boolean = Boolean(this.detailStore.detail()?.scheduling);
    this.dialogService.open(StartAuditSchedulingDialog, {
      title: {
        i18n: isRescheduling ? 'i18n.detail.startScheduling.changeTitle' : 'i18n.detail.startScheduling.title'
      },
      dialogSize: QdDialogSize.Default,
      injector: this.injector,
      viewContainerRef: this.viewContainerRef
    });
  }

  private openProposeAuditDatesDialog(): void {
    this.dialogService.open(ProposeAuditDatesDialog, {
      title: { i18n: 'i18n.detail.proposeDates.title' },
      dialogSize: QdDialogSize.Default,
      injector: this.injector,
      viewContainerRef: this.viewContainerRef
    });
  }

  private canReviewBindingRequest(): boolean {
    const detail: AuditCaseDetailDto | null = this.detailStore.detail();
    return (
      !this.authorizedAsEmployee() &&
      this.authorizedBusinessPartnerId() === detail?.businessPartner.id &&
      detail?.scheduling?.mode === SchedulingMode.BindingRequest &&
      detail.scheduling.status === SchedulingStatus.AwaitingBpResponse &&
      this.detailStore
        .actions()
        .some(
          (action: ActionItemDto): boolean => action.key === ActionItemDto.KeyEnum.ReviewAuditRequest && action.enabled
        )
    );
  }

  private openAcceptAuditDateDialog(): void {
    const dialogRef = this.dialogService.open(AcceptAuditDateDialog, {
      title: { i18n: 'i18n.detail.acceptDate.title' },
      dialogSize: QdDialogSize.Default,
      injector: this.injector,
      viewContainerRef: this.viewContainerRef
    });
    dialogRef.closed.subscribe((result: unknown): void => {
      if (result === 'alternatives' && this.canReviewBindingRequest()) {
        this.openBindingAlternativeDatesDialog();
      }
    });
  }

  private openBindingAlternativeDatesDialog(): void {
    const dialogRef = this.dialogService.open(BindingAlternativeDatesDialog, {
      title: { i18n: 'i18n.detail.bindingAlternatives.title' },
      dialogSize: QdDialogSize.Default,
      injector: this.injector,
      viewContainerRef: this.viewContainerRef
    });
    dialogRef.closed.subscribe((result: unknown): void => {
      if (result === 'back' && this.canReviewBindingRequest()) {
        this.openAcceptAuditDateDialog();
      }
    });
  }

  private openStartAuditDialog(): void {
    const dialogRef = this.dialogService.open(StartAuditDialog, {
      title: { i18n: 'i18n.detail.startAudit.title' },
      dialogSize: QdDialogSize.Small,
      viewContainerRef: this.viewContainerRef
    });
    dialogRef.closed.subscribe((result: unknown) => {
      if (result === true) {
        this.detailStore.reload();
      }
    });
  }

  private topActions(): QdMenuButtonConfig['actions'] {
    const actions: QdMenuButtonConfig['actions'] = this.detailStore
      .actions()
      .filter((action: ActionItemDto) => !action.primary)
      .map((action: ActionItemDto) => ({
        label: { i18n: this.actionLabel(action) },
        handler: (): void => this.selectAction(action),
        isDisabled: !action.enabled
      }));

    if (!this.businessPartnerView() && actions.length === 1) {
      actions.push({
        label: { i18n: 'i18n.detail.action.hiddenMenuEntry' },
        handler: (): void => undefined,
        isHidden: true
      });
    }
    return actions;
  }
}
