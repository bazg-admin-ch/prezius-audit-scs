package ch.admin.bazg.prezius.audit.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusNotFoundException;

import java.util.UUID;

public class AuditCaseNotFoundException extends PreziusNotFoundException {

    private static final String MESSAGE = "Audit case with id %s not found";

    public AuditCaseNotFoundException(final UUID auditCaseId) {
        super(MESSAGE.formatted(auditCaseId));
    }
}
