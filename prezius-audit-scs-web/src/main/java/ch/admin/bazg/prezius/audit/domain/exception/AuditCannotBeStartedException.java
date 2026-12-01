package ch.admin.bazg.prezius.audit.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

import java.util.UUID;

public class AuditCannotBeStartedException extends PreziusBusinessLogicException {

    private static final String MESSAGE = "Audit case %s cannot be started";

    public AuditCannotBeStartedException(final UUID auditCaseId) {
        super(MESSAGE.formatted(auditCaseId));
    }
}
