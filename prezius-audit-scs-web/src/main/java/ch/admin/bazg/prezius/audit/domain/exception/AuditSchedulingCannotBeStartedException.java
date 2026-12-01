package ch.admin.bazg.prezius.audit.domain.exception;

import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

import java.util.UUID;

public class AuditSchedulingCannotBeStartedException extends PreziusBusinessLogicException {

    private static final String MESSAGE = "Audit scheduling cannot be started for audit case %s in status %s";

    public AuditSchedulingCannotBeStartedException(final UUID auditCaseId, final AuditStatus status) {
        super(MESSAGE.formatted(auditCaseId, status));
    }
}
