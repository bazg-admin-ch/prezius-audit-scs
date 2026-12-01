import de from '../../../assets/i18n/de.json';
import en from '../../../assets/i18n/en.json';
import fr from '../../../assets/i18n/fr.json';
import itTranslations from '../../../assets/i18n/it.json';

const translations: Readonly<Record<string, Readonly<Record<string, string>>>> = { de, en, fr, it: itTranslations };

const expectedOverviewValueKeys: readonly string[] = [
  'i18n.overview.table.status.PLANNING',
  'i18n.overview.table.status.REVIEWING_DOCUMENTS',
  'i18n.overview.table.status.AUDIT_ONGOING',
  'i18n.overview.table.status.CLOSED',
  'i18n.overview.table.status.CANCELED',
  'i18n.overview.table.openActions.SCHEDULE_AUDIT',
  'i18n.overview.table.openActions.UPLOAD_DOCUMENTS',
  'i18n.overview.table.openActions.REVIEW_DOCUMENTS',
  'i18n.overview.table.openActions.CONFIRM_PROPOSED_DATES',
  'i18n.overview.table.openActions.RESPOND_TO_DATE_REQUEST',
  'i18n.overview.table.auditOrigin.MANUAL',
  'i18n.overview.table.auditOrigin.APPLICATION_NEW_REGISTRATION_MELTERS_LICENCE',
  'i18n.overview.table.auditOrigin.APPLICATION_NEW_REGISTRATION_ASSAYER_LICENCE',
  'i18n.overview.table.auditOrigin.APPLICATION_RENEWAL_MELTERS_LICENCE',
  'i18n.overview.table.auditOrigin.APPLICATION_DELETION_ASSAYERS_MARK',
  'i18n.overview.table.auditOrigin.APPLICATION_NEW_REGISTRATION_MELTERS_MARK',
  'i18n.overview.table.legalBasis.EMKG',
  'i18n.overview.table.legalBasis.GWG'
];

describe('Overview translations', () => {
  it.each(Object.entries(translations))(
    'givenManualLifecycleTranslations_whenCheckingLanguage_thenContainsAllNonemptyKeys (%s)',
    (_language: string, dictionary: Readonly<Record<string, string>>): void => {
      const keys: string[] = Object.keys(de).filter((key: string): boolean =>
        /^i18n\.(overview\.(create|partners)|deleteAudit)\./.test(key)
      );
      expect(keys).toHaveLength(18);
      for (const key of keys) {
        expect(dictionary[key]).toEqual(expect.any(String));
        expect(dictionary[key]?.trim()).not.toBe('');
      }
    }
  );
  it.each(Object.entries(translations))(
    'given the %s language then all Overview values are translated',
    (_language, dictionary) => {
      for (const key of expectedOverviewValueKeys) {
        expect(dictionary[key]).toEqual(expect.any(String));
        expect(dictionary[key]).not.toBe('');
      }
    }
  );

  it.each(Object.entries(translations))(
    'given the %s language then obsolete Overview key variants are absent',
    (_language, dictionary) => {
      const keys: readonly string[] = Object.keys(dictionary);

      expect(keys).not.toEqual(
        expect.arrayContaining([
          'i18n.overview.table.openAction.SCHEDULE_AUDIT',
          'i18n.overview.table.openAction.CONFIRM_PROPOSED_DATES',
          'i18n.overview.table.openAction.RESPOND_TO_DATE_REQUEST'
        ])
      );
      expect(keys.some(key => /(?:status|auditOrigin|legalBasis)\.(?:status|auditOrigin|legalBasis)\./.test(key))).toBe(
        false
      );
    }
  );
});
