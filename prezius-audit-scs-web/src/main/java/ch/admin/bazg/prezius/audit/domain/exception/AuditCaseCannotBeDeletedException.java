package ch.admin.bazg.prezius.audit.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

import java.util.UUID;

public class AuditCaseCannotBeDeletedException extends PreziusBusinessLogicException {

    public AuditCaseCannotBeDeletedException(final UUID auditCaseId) {
        super("Audit case %s cannot be deleted".formatted(auditCaseId));
    }
}
