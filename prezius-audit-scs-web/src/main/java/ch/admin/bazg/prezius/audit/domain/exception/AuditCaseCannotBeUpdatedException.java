package ch.admin.bazg.prezius.audit.domain.exception;

import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

import java.util.UUID;

public class AuditCaseCannotBeUpdatedException extends PreziusBusinessLogicException {

    private static final String MESSAGE = "Audit case %s cannot be updated in status %s";

    public AuditCaseCannotBeUpdatedException(final UUID auditCaseId, final AuditStatus status) {
        super(MESSAGE.formatted(auditCaseId, status));
    }
}
