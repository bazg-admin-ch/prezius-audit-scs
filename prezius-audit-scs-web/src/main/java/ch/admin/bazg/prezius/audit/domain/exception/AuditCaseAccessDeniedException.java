package ch.admin.bazg.prezius.audit.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusAccessDeniedException;

public class AuditCaseAccessDeniedException extends PreziusAccessDeniedException {

    public AuditCaseAccessDeniedException(final String message) {
        super(message);
    }
}
