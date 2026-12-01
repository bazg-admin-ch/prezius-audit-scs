package ch.admin.bazg.prezius.audit.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

import java.util.UUID;

public class DocumentsCannotBeSubmittedException extends PreziusBusinessLogicException {

    private static final String MESSAGE = "Documents cannot be submitted for audit case %s";

    public DocumentsCannotBeSubmittedException(final UUID auditCaseId) {
        super(MESSAGE.formatted(auditCaseId));
    }
}
