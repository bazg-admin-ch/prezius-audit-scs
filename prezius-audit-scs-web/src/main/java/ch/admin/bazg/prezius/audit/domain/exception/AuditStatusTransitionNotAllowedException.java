package ch.admin.bazg.prezius.audit.domain.exception;

import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

public class AuditStatusTransitionNotAllowedException extends PreziusBusinessLogicException {

    public AuditStatusTransitionNotAllowedException(final AuditStatus from, final AuditStatus to) {
        super("AuditStatus transition not allowed: %s -> %s".formatted(from.name(), to.name()));
    }

    public AuditStatusTransitionNotAllowedException(final AuditStatus from, final AuditStatus to, final String reason) {
        super("AuditStatus transition not allowed: %s -> %s (%s)".formatted(from.name(), to.name(), reason));
    }
}
