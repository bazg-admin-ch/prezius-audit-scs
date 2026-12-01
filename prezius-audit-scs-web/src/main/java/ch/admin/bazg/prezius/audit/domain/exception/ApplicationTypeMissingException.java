package ch.admin.bazg.prezius.audit.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

import java.util.UUID;

public class ApplicationTypeMissingException extends PreziusBusinessLogicException {

    private static final String MESSAGE = "Application type for application with id %s is missing";

    public ApplicationTypeMissingException(final UUID applicationId) {
        super(MESSAGE.formatted(applicationId));
    }
}
