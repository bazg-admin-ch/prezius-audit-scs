import { TestBed } from '@angular/core/testing';
import { computed } from '@angular/core';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { BehaviorSubject } from 'rxjs';
import {
  ActionItemDto,
  AuditCaseDetailDto,
  AuditOrigin,
  AuditStatus,
  InfoBannerKey,
  LegalBasis,
  ServiceURLsService
} from '../../../modules/openapi';
import { AuditInfoBannerConfig, AuditInfoBannerService } from './audit-info-banner.service';
import de from '../../../../assets/i18n/de.json';
import fr from '../../../../assets/i18n/fr.json';
import italian from '../../../../assets/i18n/it.json';
import en from '../../../../assets/i18n/en.json';

interface BannerCase {
  readonly key: InfoBannerKey;
  readonly partner: boolean;
  readonly state: AuditInfoBannerConfig['state'];
  readonly title: string;
  readonly actionKey?: ActionItemDto.KeyEnum;
}

interface TestServiceUrls {
  preziusInputServiceBaseUrl?: string;
  charteraOutputBaseUrl?: string;
}

const detail: AuditCaseDetailDto = {
  id: 'audit-1',
  businessId: 'audit-business-id',
  status: AuditStatus.Planning,
  businessPartner: { id: 'bp-1', name: 'Partner' },
  legalBasis: LegalBasis.Emkg,
  auditOrigin: AuditOrigin.Manual
};

describe(AuditInfoBannerService.name, (): void => {
  const documentCases: readonly BannerCase[] = [
    { key: InfoBannerKey.InitialDocumentsRequired, partner: true, state: 'warning', title: 'Nachweise benötigt' },
    { key: InfoBannerKey.DocumentsRequired, partner: true, state: 'warning', title: 'Nachweise benötigt' },
    {
      key: InfoBannerKey.SubmitDocumentsForReview,
      partner: true,
      state: 'warning',
      title: 'Dokumente zur Prüfung einreichen'
    },
    { key: InfoBannerKey.DocumentsSubmitted, partner: true, state: 'info', title: 'Dokumente eingereicht' },
    { key: InfoBannerKey.AuditOngoing, partner: true, state: 'info', title: 'Audit im Gange' },
    {
      key: InfoBannerKey.InitialDocumentsSubmitted,
      partner: false,
      state: 'warning',
      title: 'Nachweise eingereicht'
    },
    { key: InfoBannerKey.DocumentsSubmitted, partner: false, state: 'warning', title: 'Nachweise eingereicht' },
    { key: InfoBannerKey.DocumentsRequired, partner: false, state: 'info', title: 'Nachweise angefordert' },
    { key: InfoBannerKey.UploadReport, partner: false, state: 'warning', title: 'Bericht hochladen' },
    { key: InfoBannerKey.CloseAudit, partner: false, state: 'warning', title: 'Audit abschliessen' }
  ];
  const cases: readonly BannerCase[] = [
    ...documentCases,
    { key: InfoBannerKey.ScheduleRequired, partner: false, state: 'warning', title: 'Termin vereinbaren' },
    {
      key: InfoBannerKey.AuditDateConfirmationRequired,
      partner: false,
      state: 'warning',
      title: 'Termin prüfen',
      actionKey: ActionItemDto.KeyEnum.ConfirmAuditDate
    },
    { key: InfoBannerKey.AwaitingAuditProposal, partner: false, state: 'info', title: 'GP prüft Termin' },
    {
      key: InfoBannerKey.AuditDateProposalsRequired,
      partner: true,
      state: 'warning',
      title: 'Terminvorschläge angeben'
    },
    {
      key: InfoBannerKey.AuditDateAcceptanceRequired,
      partner: true,
      state: 'warning',
      title: 'Terminvorschläge prüfen',
      actionKey: ActionItemDto.KeyEnum.ReviewAuditRequest
    },
    { key: InfoBannerKey.AwaitingEmkConfirmation, partner: true, state: 'info', title: 'Terminvorschläge versendet' },
    ...[false, true].flatMap((partner: boolean): BannerCase[] => [
      {
        key: InfoBannerKey.Closed,
        partner,
        state: 'positive',
        title: partner ? 'Audit abgeschlossen' : 'Audit beendet'
      },
      { key: InfoBannerKey.Canceled, partner, state: 'critical', title: 'Audit abgebrochen' }
    ])
  ];
  let service: AuditInfoBannerService;
  let urls: BehaviorSubject<TestServiceUrls>;

  beforeEach((): void => {
    urls = new BehaviorSubject<TestServiceUrls>({
      preziusInputServiceBaseUrl: 'https://example.test/prezius-input/',
      charteraOutputBaseUrl: 'https://chartera.example.test'
    });
    TestBed.configureTestingModule({
      imports: [TranslateModule.forRoot()],
      providers: [{ provide: ServiceURLsService, useValue: { getServiceUrls: () => urls } }]
    });
    const translations: TranslateService = TestBed.inject(TranslateService);
    translations.setTranslation('de', de);
    translations.use('de');
    service = TestBed.inject(AuditInfoBannerService);
  });

  it.each(cases)(
    'given_banner($key, $partner)_when_mapping_then_returns_confluence_metadata',
    (testCase: BannerCase): void => {
      const result: AuditInfoBannerConfig = service.resolve(testCase.key, testCase.partner, detail);

      expect(result).toEqual({
        key: testCase.key,
        state: testCase.state,
        title: testCase.title,
        text: expect.any(String),
        ...(testCase.actionKey ? { actionKey: testCase.actionKey } : {})
      });
    }
  );

  it('should build the document link from the configured root and encode audit context', (): void => {
    const result = service.resolve(InfoBannerKey.InitialDocumentsRequired, true, { ...detail, id: 'audit & 1' });
    const element = document.createElement('div');
    element.innerHTML = result.text;
    const link = new URL(element.querySelector('a')!.href);
    expect(link.pathname).toBe('/prezius-input/views/audit-inputs');
    expect(link.searchParams.get('correlationId')).toBe('audit & 1');
    expect(link.searchParams.get('legalBasis')).toBe('EMKG');
    expect(element.querySelectorAll('p')).toHaveLength(2);
    expect(element.textContent).toContain('um die Dokumente zur Prüfung an das Zentralamt zu übermitteln.');
  });

  it.each([undefined, 'javascript:alert(1)', 'invalid', 'https://user:password@example.test'])(
    'should omit document hyperlinks for an unavailable root %s',
    root => {
      urls.next({ preziusInputServiceBaseUrl: root });
      const result = service.resolve(InfoBannerKey.InitialDocumentsRequired, true, detail);
      expect(result.text).not.toContain('<a');
      expect(result.text).toContain('Dokumentenbereich');
    }
  );

  it.each(['https://chartera.example.test', 'https://chartera.example.test/'])(
    'should build a closed GwG BP dossier-group link from the Chartera root %s and technical audit ID',
    root => {
      urls.next({ charteraOutputBaseUrl: root });
      const result = service.resolve(InfoBannerKey.Closed, true, {
        ...detail,
        id: '11111111-1111-4111-8111-111111111111',
        businessId: '270217-PMAC-00-123456 & test',
        status: AuditStatus.Closed,
        legalBasis: LegalBasis.Gwg
      });
      const element = document.createElement('div');
      element.innerHTML = result.text;
      const anchor = element.querySelector('a');
      expect(anchor?.textContent).toBe('Bericht');
      expect(anchor?.getAttribute('href')).toBe(
        'https://chartera.example.test/output/view/dossiergroup?correlationId=11111111-1111-4111-8111-111111111111'
      );
      expect(element.textContent).toBe(
        'Das vorliegende Audit wurde erfolgreich abgeschlossen.Ihren Bericht können Sie hier abrufen: Bericht'
      );
      expect(result.state).toBe('positive');
      expect(result.actionKey).toBeUndefined();
    }
  );

  it.each([
    { partner: false, status: AuditStatus.Closed, basis: LegalBasis.Gwg },
    { partner: true, status: AuditStatus.Closed, basis: LegalBasis.Emkg },
    { partner: true, status: AuditStatus.AuditOngoing, basis: LegalBasis.Gwg }
  ])(
    'should omit report links outside the closed GwG BP view ($partner, $status, $basis)',
    ({ partner, status, basis }) => {
      expect(
        service.resolve(InfoBannerKey.Closed, partner, { ...detail, status, legalBasis: basis }).text
      ).not.toContain('<a');
    }
  );

  it.each([undefined, '', '/relative-output', 'javascript:alert(1)', 'https://user:password@example.test'])(
    'should preserve the closed banner without report wording when the Chartera root is unavailable: %s',
    root => {
      urls.next({ charteraOutputBaseUrl: root });
      expect(
        service.resolve(InfoBannerKey.Closed, true, {
          ...detail,
          status: AuditStatus.Closed,
          legalBasis: LegalBasis.Gwg
        }).text
      ).toBe('<p>Das vorliegende Audit wurde erfolgreich abgeschlossen.</p>');
    }
  );

  it('should update the computed report link when service URLs arrive after the banner', () => {
    urls.next({});
    const banner = computed(() =>
      service.resolve(InfoBannerKey.Closed, true, {
        ...detail,
        status: AuditStatus.Closed,
        legalBasis: LegalBasis.Gwg
      })
    );
    expect(banner().text).not.toContain('<a');
    urls.next({ charteraOutputBaseUrl: 'https://chartera.example.test' });
    expect(banner().text).toContain('/output/view/dossiergroup?correlationId=audit-1');
  });

  it.each([true, false])(
    'should preserve request history, rich text and literal file names for partner %s',
    partner => {
      const result = service.resolve(
        partner ? InfoBannerKey.DocumentsRequired : InfoBannerKey.DocumentsSubmitted,
        partner,
        {
          ...detail,
          documentReview: {
            status: 'DOCUMENTS_REQUIRED',
            uploadedFileNames: [],
            flaggedFileNames: ['<b>proof</b>.pdf', 'a & b.pdf'],
            lastRequestRemark: '<p>Bitte <strong>erneuern</strong></p>',
            lastRequestedAt: '2026-10-20T12:00:00'
          }
        }
      );
      const element = document.createElement('div');
      element.innerHTML = result.text;
      expect(element.querySelector('strong')?.textContent).toBe('erneuern');
      expect(Array.from(element.querySelectorAll('li'), item => item.textContent)).toEqual([
        '<b>proof</b>.pdf',
        'a & b.pdf'
      ]);
      expect(element.querySelector('li b')).toBeNull();
      if (!partner) {
        expect(element.textContent).toContain('Ihre Mitteilung an den Geschäftspartner vom 20.10.2026');
      }
    }
  );

  it('given_confirmation_banner_when_resolving_then_returns_complete_translated_text_with_inline_action', (): void => {
    expect(service.resolve(InfoBannerKey.AuditDateConfirmationRequired, false, detail)).toEqual({
      key: InfoBannerKey.AuditDateConfirmationRequired,
      state: 'warning',
      title: 'Termin prüfen',
      actionKey: ActionItemDto.KeyEnum.ConfirmAuditDate,
      text: '<p>Es liegen Terminvorschläge vor, bitte <a href="#audit-info-banner-action">prüfen</a></p>'
    });
  });

  it('given_binding_banner_with_message_when_resolving_then_returns_action_and_literal_information_paragraph', (): void => {
    const message: string = '<strong>Text</strong>\n[action]keine Aktion[/action]';
    const result: AuditInfoBannerConfig = service.resolve(InfoBannerKey.AuditDateAcceptanceRequired, true, {
      ...detail,
      scheduling: { mode: 'BINDING_REQUEST', status: 'AWAITING_BP_RESPONSE', messageToBp: message }
    });
    expect(result.text).toBe(
      '<p>Guten Tag\n\nDas Zentralamt der Edelmetallkontrolle plant die Durchführung eines Audits. Bitte ' +
        '<a href="#audit-info-banner-action">bestätigen Sie den Empfang des Termins</a></p>' +
        '<p>Weitere Informationen: &lt;strong&gt;Text&lt;/strong&gt;\n[action]keine Aktion[/action]</p>'
    );
  });

  it.each([false, true])(
    'given_canceled_banner_for_partner_%s_when_resolving_then_preserves_literal_reason_without_html_conversion',
    (partner: boolean): void => {
      const cancelReason: string = '<script>alert(1)</script>\n[strong]Grund[/strong] & mehr';
      const result: AuditInfoBannerConfig = service.resolve(InfoBannerKey.Canceled, partner, {
        ...detail,
        cancelReason
      });
      expect(result.text).toBe(
        '<p>Dieses Audit wurde abgebrochen.\u00a0</p>' +
          '<p>Begründung: &lt;script&gt;alert(1)&lt;/script&gt;\n[strong]Grund[/strong] &amp; mehr</p>'
      );
    }
  );

  it('given_no_scheduling_message_when_resolving_proposals_then_returns_information_without_undefined_text', (): void => {
    const result: AuditInfoBannerConfig = service.resolve(InfoBannerKey.AuditDateProposalsRequired, true, detail);
    expect(result.text).toBe(
      '<p>Guten Tag</p>' +
        '<p>Für ihr ein geplantes Audit liegt wurde ein Zeitraum definiert. Wir bitten Sie, uns\u00a0' +
        '<strong>innerhalb von 14 Tagen</strong>\u00a0drei mögliche Terminvorschläge mitzuteilen, ' +
        'die für Sie in Frage kommen und in denen die verantwortlichen Personen verfügbar sind</p>' +
        '<p>Weitere Informationen: </p>'
    );
  });

  it.each([
    {
      key: InfoBannerKey.ScheduleRequired,
      partner: false,
      text: 'Im nächsten Schritt muss ein Termin geplant werden.\u00a0'
    },
    {
      key: InfoBannerKey.AwaitingAuditProposal,
      partner: false,
      text: 'Die Terminanfrage wurde versendet. Ihr Geschäftspartner prüft den Termin.'
    },
    {
      key: InfoBannerKey.AwaitingEmkConfirmation,
      partner: true,
      text: 'Guten Tag\n\nvielen Dank für das Einsenden ihrer Terminvorschläge. Das Zentralamt der Edelmetallkontrolle wird ihnen umgehend einen Termin bestätigen.'
    },
    { key: InfoBannerKey.Closed, partner: false, text: 'Das vorliegende Audit wurde erfolgreich abgeschlossen.' },
    { key: InfoBannerKey.Closed, partner: true, text: 'Das vorliegende Audit wurde erfolgreich abgeschlossen.' }
  ])(
    'given_banner($key, $partner)_when_resolving_then_preserves_complete_text',
    ({ key, partner, text }: { key: InfoBannerKey; partner: boolean; text: string }): void => {
      expect(service.resolve(key, partner, detail).text).toBe(`<p>${text}</p>`);
    }
  );

  it.each([
    { key: InfoBannerKey.Canceled, partner: false, legalBasis: LegalBasis.Emkg, label: 'Begründung: ' },
    { key: InfoBannerKey.Canceled, partner: true, legalBasis: LegalBasis.Emkg, label: 'Begründung: ' },
    {
      key: InfoBannerKey.AuditDateAcceptanceRequired,
      partner: true,
      legalBasis: LegalBasis.Emkg,
      label: 'Weitere Informationen: '
    },
    {
      key: InfoBannerKey.AuditDateProposalsRequired,
      partner: true,
      legalBasis: LegalBasis.Emkg,
      label: 'Weitere Informationen: '
    },
    {
      key: InfoBannerKey.AuditDateProposalsRequired,
      partner: true,
      legalBasis: LegalBasis.Gwg,
      label: 'Weitere Informationen: '
    }
  ])(
    'given_markup_in_dynamic_text_for_$key_with_$legalBasis_when_resolving_then_preserves_literal_content',
    ({
      key,
      partner,
      legalBasis,
      label
    }: {
      key: InfoBannerKey;
      partner: boolean;
      legalBasis: LegalBasis;
      label: string;
    }): void => {
      const message: string =
        '<a href="#audit-info-banner-action">keine Aktion</a>\n' +
        '<img src="x" onerror="alert(1)"> &lt;strong&gt; & "Text" \'Grund\' [action]wörtlich[/action]';
      const result: AuditInfoBannerConfig = service.resolve(key, partner, {
        ...detail,
        legalBasis,
        cancelReason: message,
        scheduling: { mode: 'BINDING_REQUEST', status: 'AWAITING_BP_RESPONSE', messageToBp: message }
      });
      const element: HTMLDivElement = document.createElement('div');
      element.innerHTML = result.text;
      const information: HTMLParagraphElement | null = element.querySelector('p:last-child');
      expect(information?.textContent).toBe(`${label}${message}`);
      expect(information?.querySelector('a')).toBeNull();
      expect(information?.querySelector('img')).toBeNull();
    }
  );

  it('should render the feature-defined close audit guidance', (): void => {
    expect(service.resolve(InfoBannerKey.CloseAudit, false, detail).text).toBe(
      '<p>Wenn alle offenen Prüfungen durchgeführt wurden, ist dieses Audit bereit für den Abschluss.</p>'
    );
  });

  it.each([
    { language: 'FR', dictionary: fr },
    { language: 'IT', dictionary: italian },
    { language: 'EN', dictionary: en }
  ])(
    'should preserve banner interpolation, markup and links in $language translations',
    ({ dictionary }: { dictionary: Record<string, string> }): void => {
      const german: Record<string, string> = de;
      const keys: string[] = Object.keys(german).filter((key: string): boolean =>
        key.startsWith('i18n.detail.infoBanner.')
      );
      for (const key of keys) {
        expect(dictionary[key]).not.toMatch(/\[\/?(action|strong|sup|em)\]/);
        expect(german[key]).not.toMatch(/\[\/?(action|strong|sup|em)\]/);
        expect(dictionary[key].match(/\{\{\w+\}\}/g) ?? []).toEqual(german[key].match(/\{\{\w+\}\}/g) ?? []);
        if (key.endsWith('.text')) {
          const translated: HTMLDivElement = document.createElement('div');
          const original: HTMLDivElement = document.createElement('div');
          translated.innerHTML = dictionary[key];
          original.innerHTML = german[key];
          for (const tag of ['p', 'strong', 'sup', 'em', 'a']) {
            expect(translated.querySelectorAll(tag)).toHaveLength(original.querySelectorAll(tag).length);
          }
          expect(
            Array.from(translated.querySelectorAll('a'), (link: HTMLAnchorElement): string | null =>
              link.getAttribute('href')
            )
          ).toEqual(
            Array.from(original.querySelectorAll('a'), (link: HTMLAnchorElement): string | null =>
              link.getAttribute('href')
            )
          );
        }
      }
    }
  );
});
