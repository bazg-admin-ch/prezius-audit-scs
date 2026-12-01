package ch.admin.bazg.prezius.audit.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

import java.util.UUID;

public class AuditDateRequestCannotBeAcceptedException extends PreziusBusinessLogicException {

    public AuditDateRequestCannotBeAcceptedException(final UUID auditCaseId) {
        super("Binding audit date request cannot be accepted for audit case %s in its current scheduling state"
                .formatted(auditCaseId));
    }
}
