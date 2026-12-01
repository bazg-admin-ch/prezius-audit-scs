package ch.admin.bazg.prezius.audit.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

import java.time.LocalDate;
import java.util.UUID;

public class ConfirmedAuditDateIsNotProposedException extends PreziusBusinessLogicException {

    public ConfirmedAuditDateIsNotProposedException(final UUID auditCaseId, final LocalDate auditOn) {
        super("Audit date %s is not proposed for audit case %s".formatted(auditOn, auditCaseId));
    }
}
