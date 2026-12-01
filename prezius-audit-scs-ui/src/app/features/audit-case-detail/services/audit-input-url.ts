import { LegalBasis } from '../../../modules/openapi';

export function httpUrl(value: string | undefined): URL | null {
  try {
    const url: URL = new URL(value ?? '');
    return ['http:', 'https:'].includes(url.protocol) && !url.username && !url.password ? url : null;
  } catch {
    return null;
  }
}

export function buildAuditInputsUrl(
  inputBaseUrl: string | undefined,
  auditCaseId: string,
  legalBasis: LegalBasis
): string | null {
  const root: URL | null = httpUrl(inputBaseUrl);
  if (!root) {
    return null;
  }
  root.pathname = `${root.pathname.replace(/\/$/, '')}/views/audit-inputs`;
  root.search = '';
  root.hash = '';
  root.searchParams.set('correlationId', auditCaseId);
  root.searchParams.set('legalBasis', legalBasis);
  return root.href;
}
