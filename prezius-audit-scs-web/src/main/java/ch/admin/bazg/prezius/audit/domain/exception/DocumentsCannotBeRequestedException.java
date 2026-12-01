package ch.admin.bazg.prezius.audit.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

import java.util.UUID;

public class DocumentsCannotBeRequestedException extends PreziusBusinessLogicException {

    private static final String MESSAGE = "Documents cannot be requested for audit case %s";

    public DocumentsCannotBeRequestedException(final UUID auditCaseId) {
        super(MESSAGE.formatted(auditCaseId));
    }
}
