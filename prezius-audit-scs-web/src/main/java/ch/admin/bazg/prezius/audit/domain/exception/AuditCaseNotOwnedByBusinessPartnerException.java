package ch.admin.bazg.prezius.audit.domain.exception;

import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.common.exceptions.PreziusAccessDeniedException;

public class AuditCaseNotOwnedByBusinessPartnerException extends PreziusAccessDeniedException {

    private static final String MESSAGE = "Audit case %s is not owned by business partner %s";

    public AuditCaseNotOwnedByBusinessPartnerException(final AuditCase auditCase, final String expectedBusinessPartnerId) {
        super(MESSAGE.formatted(auditCase.getId(), expectedBusinessPartnerId));
    }
}
