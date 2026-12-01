import { inject, Injectable, Signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import {
  FallbackLangChangeEvent,
  LangChangeEvent,
  TranslateService,
  TranslationChangeEvent
} from '@ngx-translate/core';
import { catchError, merge, of } from 'rxjs';
import {
  ActionItemDto,
  AuditCaseDetailDto,
  AuditStatus,
  InfoBannerKey,
  LegalBasis,
  ServiceURLsService
} from '../../../modules/openapi';
import { buildAuditInputsUrl, httpUrl } from './audit-input-url';

export interface AuditInfoBannerConfig {
  readonly key: InfoBannerKey;
  readonly state: 'warning' | 'info' | 'positive' | 'critical';
  readonly title: string;
  readonly text: string;
  readonly actionKey?: ActionItemDto.KeyEnum;
}

@Injectable({ providedIn: 'root' })
export class AuditInfoBannerService {
  private readonly translate: TranslateService = inject(TranslateService);
  private readonly serviceUrls = toSignal(
    inject(ServiceURLsService)
      .getServiceUrls()
      .pipe(catchError(() => of(null)))
  );
  private readonly translationChanges: Signal<
    LangChangeEvent | TranslationChangeEvent | FallbackLangChangeEvent | undefined
  > = toSignal(
    merge(this.translate.onLangChange, this.translate.onTranslationChange, this.translate.onFallbackLangChange)
  );

  resolve(key: InfoBannerKey, businessPartnerView: boolean, detail: AuditCaseDetailDto): AuditInfoBannerConfig {
    this.translationChanges();
    const perspective: string = businessPartnerView ? 'bp' : 'emk';
    const prefix: string = `i18n.detail.infoBanner.${perspective}.${key}`;
    const textSuffix: string =
      key === InfoBannerKey.AuditDateProposalsRequired
        ? `${detail.legalBasis === LegalBasis.Gwg ? 'gwg' : 'emkg'}.text`
        : 'text';
    let base: AuditInfoBannerConfig = {
      key,
      state: 'warning',
      title: this.translate.instant(`${prefix}.title`),
      text: this.translate.instant(`${prefix}.${textSuffix}`, {
        messageToBp: this.escapeHtml(detail.scheduling?.messageToBp ?? ''),
        cancelReason: this.escapeHtml(detail.cancelReason ?? ''),
        documentLink: this.documentLink(detail),
        requestedAt: this.requestDate(detail.documentReview?.lastRequestedAt)
      })
    };
    if (key === InfoBannerKey.DocumentsRequired || (key === InfoBannerKey.DocumentsSubmitted && !businessPartnerView)) {
      base = { ...base, text: base.text + this.requestHistory(prefix, detail) };
    }
    switch (key) {
      case InfoBannerKey.ScheduleRequired:
      case InfoBannerKey.AuditDateProposalsRequired:
      case InfoBannerKey.InitialDocumentsRequired:
      case InfoBannerKey.SubmitDocumentsForReview:
      case InfoBannerKey.InitialDocumentsSubmitted:
      case InfoBannerKey.UploadReport:
      case InfoBannerKey.CloseAudit:
        return base;
      case InfoBannerKey.DocumentsRequired:
        return { ...base, state: businessPartnerView ? 'warning' : 'info' };
      case InfoBannerKey.DocumentsSubmitted:
        return { ...base, state: businessPartnerView ? 'info' : 'warning' };
      case InfoBannerKey.AuditOngoing:
        return { ...base, state: 'info' };
      case InfoBannerKey.AuditDateConfirmationRequired:
        return { ...base, actionKey: ActionItemDto.KeyEnum.ConfirmAuditDate };
      case InfoBannerKey.AuditDateAcceptanceRequired:
        return { ...base, actionKey: ActionItemDto.KeyEnum.ReviewAuditRequest };
      case InfoBannerKey.AwaitingAuditProposal:
      case InfoBannerKey.AwaitingEmkConfirmation:
        return { ...base, state: 'info' };
      case InfoBannerKey.Closed:
        return this.closedBanner(base, businessPartnerView, detail);
      case InfoBannerKey.Canceled:
        return { ...base, state: 'critical' };
    }
  }

  private closedBanner(
    base: AuditInfoBannerConfig,
    businessPartnerView: boolean,
    detail: AuditCaseDetailDto
  ): AuditInfoBannerConfig {
    const banner: AuditInfoBannerConfig = { ...base, state: 'positive' };
    if (!businessPartnerView || detail.status !== AuditStatus.Closed || detail.legalBasis !== LegalBasis.Gwg) {
      return banner;
    }
    const root = httpUrl(this.serviceUrls()?.charteraOutputBaseUrl);
    if (!root) {
      return banner;
    }
    root.pathname = `${root.pathname.replace(/\/$/, '')}/output/view/dossiergroup`;
    root.search = '';
    root.hash = '';
    // The report publisher must use the technical audit ID as the Chartera Output group correlation ID.
    root.searchParams.set('correlationId', detail.id);
    return {
      ...banner,
      text:
        banner.text +
        this.translate.instant('i18n.detail.infoBanner.bp.CLOSED.report', {
          reportLink: this.escapeHtml(root.href)
        })
    };
  }

  private documentLink(detail: AuditCaseDetailDto): string {
    const label: string = this.translate.instant('i18n.detail.infoBanner.documentArea');
    const href: string | null = buildAuditInputsUrl(
      this.serviceUrls()?.preziusInputServiceBaseUrl,
      detail.id,
      detail.legalBasis
    );
    if (!href) {
      return this.escapeHtml(label);
    }
    return `<a href="${this.escapeHtml(href)}">${this.escapeHtml(label)}</a>`;
  }

  private requestDate(value: string | undefined): string {
    const date = new Date(value ?? '');
    return Number.isNaN(date.getTime())
      ? ''
      : new Intl.DateTimeFormat(this.translate.getCurrentLang() || 'de', {
          day: '2-digit',
          month: '2-digit',
          year: 'numeric'
        }).format(date);
  }

  private requestHistory(prefix: string, detail: AuditCaseDetailDto): string {
    const review = detail.documentReview;
    // Remarks originate from the rich-text editor. Angular sanitizes the complete banner when rendering.
    const remark = review?.lastRequestRemark
      ? `<div class="document-request-remark">${review.lastRequestRemark}</div>`
      : '';
    if (!review?.flaggedFileNames.length) {
      return remark;
    }
    const files = review.flaggedFileNames.map(name => `<li>${this.escapeHtml(name)}</li>`).join('');
    return remark + this.translate.instant(`${prefix}.files`) + `<ul>${files}</ul>`;
  }

  private escapeHtml(text: string): string {
    return text
      .replaceAll('&', '&amp;')
      .replaceAll('<', '&lt;')
      .replaceAll('>', '&gt;')
      .replaceAll('"', '&quot;')
      .replaceAll("'", '&#39;');
  }
}
