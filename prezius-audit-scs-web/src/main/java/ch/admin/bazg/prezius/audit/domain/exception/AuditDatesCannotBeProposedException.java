package ch.admin.bazg.prezius.audit.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

import java.util.UUID;

public class AuditDatesCannotBeProposedException extends PreziusBusinessLogicException {

    public AuditDatesCannotBeProposedException(final UUID auditCaseId) {
        super("Audit dates cannot be proposed for audit case %s in its current scheduling state".formatted(auditCaseId));
    }
}
