import de from '../assets/i18n/de.json';
import en from '../assets/i18n/en.json';
import fr from '../assets/i18n/fr.json';
import itTranslations from '../assets/i18n/it.json';

const translations: Readonly<Record<string, Readonly<Record<string, string>>>> = { de, en, fr, it: itTranslations };
const navigationKeys: readonly string[] = [
  'i18n.navigation.preziusInfo',
  'i18n.navigation.application',
  'i18n.navigation.matchmaking',
  'i18n.navigation.invoices',
  'i18n.navigation.reporting',
  'i18n.navigation.orders',
  'i18n.navigation.protocols',
  'i18n.navigation.audit',
  'i18n.navigation.destinationUnavailable'
];

describe('Navigation translations', () => {
  it.each(Object.entries(translations))(
    'given the %s language when showing the shell then all navigation labels are translated',
    (_language, dictionary) => {
      for (const key of navigationKeys) {
        expect(dictionary[key]).toEqual(expect.any(String));
        expect(dictionary[key]).not.toBe('');
      }
    }
  );
});

describe('Proposed audit dates translations', () => {
  const keys: readonly string[] = [
    'i18n.detail.action.PROPOSE_AUDIT_DATES',
    'i18n.detail.proposeDates.title',
    'i18n.detail.proposeDates.notice',
    'i18n.detail.proposeDates.requestedRange',
    'i18n.detail.proposeDates.duration',
    'i18n.detail.proposeDates.option1',
    'i18n.detail.proposeDates.option2',
    'i18n.detail.proposeDates.option3',
    'i18n.detail.proposeDates.until',
    'i18n.detail.proposeDates.outsideRange',
    'i18n.detail.proposeDates.duplicateDates',
    'i18n.detail.proposeDates.confirmation',
    'i18n.detail.proposeDates.cancel',
    'i18n.detail.proposeDates.submit',
    'i18n.detail.proposeDates.error'
  ];

  it.each(Object.entries(translations))(
    'given the %s language_whenShowingDateRangeProposal_thenAllLabelsAreTranslated',
    (_language: string, dictionary: Readonly<Record<string, string>>): void => {
      for (const key of keys) {
        expect(dictionary[key]).toEqual(expect.any(String));
        expect(dictionary[key]).not.toBe('');
      }
    }
  );

  it('givenGermanDateRange_whenShowingProposal_thenAk53CopyMatchesFeature', (): void => {
    expect(de['i18n.detail.proposeDates.title']).toBe('Terminvorschläge zurückmelden');
    expect(
      [1, 2, 3].map((option: number) => de[`i18n.detail.proposeDates.option${option}` as keyof typeof de])
    ).toEqual(['Option 1 Termin', 'Option 2 Termin', 'Option 3 Termin']);
    expect(de['i18n.detail.proposeDates.confirmation']).toBe('Möchten sie die drei gewählten Optionen absenden?');
  });

  it.each(Object.entries(translations))(
    'givenThe%sLanguage_whenRenderingDateRangeNotice_thenBothDatesCanBeInterpolated',
    (_language: string, dictionary: Readonly<Record<string, string>>): void => {
      expect(dictionary['i18n.detail.proposeDates.notice']).toContain('{{rangeStart}}');
      expect(dictionary['i18n.detail.proposeDates.notice']).toContain('{{rangeEnd}}');
    }
  );
});

describe('Close audit translations', () => {
  const closeAuditCopy: Readonly<Record<string, string>> = {
    'i18n.detail.closeAudit.title': 'Audit abschliessen',
    'i18n.detail.closeAudit.notice': 'Hinweis: Dieser Vorgang ist unwiderruflich.',
    'i18n.detail.closeAudit.question': 'Audit abschliessen?',
    'i18n.detail.closeAudit.cancel': 'Abbrechen',
    'i18n.detail.closeAudit.confirm': 'Bestätigen',
    'i18n.detail.closeAudit.error': 'Das Audit konnte nicht abgeschlossen werden.'
  };

  it.each(Object.entries(translations))(
    'givenThe%sLanguage_whenRenderingCloseDialog_thenAllLabelsExist',
    (_language: string, dictionary: Readonly<Record<string, string>>): void => {
      for (const key of Object.keys(closeAuditCopy)) {
        expect(dictionary[key]).toEqual(expect.any(String));
        expect(dictionary[key]).not.toBe('');
      }
    }
  );

  it('givenGermanCloseDialog_whenRendering_thenCopyMatchesFeature', (): void => {
    expect(de).toMatchObject(closeAuditCopy);
  });

  it.each(['fr', 'it', 'en'])(
    'given%sLanguage_whenRenderingCloseDialog_thenUsesGermanPlaceholder',
    (language: string): void => {
      expect(translations[language]).toMatchObject(closeAuditCopy);
    }
  );
});
