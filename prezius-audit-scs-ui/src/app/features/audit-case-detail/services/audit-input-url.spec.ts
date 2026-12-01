import { LegalBasis } from '../../../modules/openapi';
import { buildAuditInputsUrl } from './audit-input-url';

describe('buildAuditInputsUrl', () => {
  const urlWithUserInfo: URL = new URL('https://input.example.test');
  urlWithUserInfo.username = 'user';
  urlWithUserInfo.password = 'pass';

  it.each(['https://input.example.test/prezius-input', 'https://input.example.test/prezius-input/?old=1#hash'])(
    'should build the audit input view URL from root %s',
    (root: string): void => {
      const url: string | null = buildAuditInputsUrl(root, 'audit & 1', LegalBasis.Gwg);

      expect(url).toBe(
        'https://input.example.test/prezius-input/views/audit-inputs?correlationId=audit+%26+1&legalBasis=GWG'
      );
    }
  );

  it.each([undefined, '', 'invalid', 'javascript:alert(1)', urlWithUserInfo.href])(
    'should return null for unusable root %s',
    (root: string | undefined): void => {
      expect(buildAuditInputsUrl(root, 'audit-1', LegalBasis.Emkg)).toBeNull();
    }
  );
});
