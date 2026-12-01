package ch.admin.bazg.prezius.audit.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

import java.time.LocalDate;
import java.util.UUID;

public class ProposalIsNotWithinDateRangeException extends PreziusBusinessLogicException {

    public ProposalIsNotWithinDateRangeException(final UUID auditCaseId, final LocalDate proposedDate) {
        super("Proposed date %s is outside the allowed range for audit case %s".formatted(proposedDate, auditCaseId));
    }
}
