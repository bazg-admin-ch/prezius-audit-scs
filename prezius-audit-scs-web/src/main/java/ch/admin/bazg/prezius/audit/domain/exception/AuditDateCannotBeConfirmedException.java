package ch.admin.bazg.prezius.audit.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

import java.util.UUID;

public class AuditDateCannotBeConfirmedException extends PreziusBusinessLogicException {

    public AuditDateCannotBeConfirmedException(final UUID auditCaseId) {
        super("Audit date cannot be confirmed for audit case %s in its current scheduling state or date"
                .formatted(auditCaseId));
    }
}
