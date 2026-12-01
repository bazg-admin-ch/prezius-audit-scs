package ch.admin.bazg.prezius.audit.domain.domainservice;

import ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep.StepState;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep.StepState.ACTIVE;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep.StepState.COMPLETED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep.StepState.UPCOMING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStepKey.PERFORM_AUDIT;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStepKey.SCHEDULE_AUDIT_DATE;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStepKey.SUBMIT_AUDIT_DOCUMENTS;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AuditProgressCalculator {

    public static List<AuditProgressStep> calculate(
            final AuditStatus status,
            final LocalDate auditOn,
            final DocumentReviewStatus documentReviewStatus) {
        final StepState scheduling = auditOn == null ? ACTIVE : COMPLETED;
        final StepState documents = switch (documentReviewStatus) {
            case null -> UPCOMING;
            case DOCUMENTS_REQUIRED -> ACTIVE;
            case DOCUMENTS_SUBMITTED, COMPLETE -> COMPLETED;
        };

        return switch (status) {
            case CANCELED -> List.of();
            case CLOSED -> steps(COMPLETED, COMPLETED, COMPLETED);
            case AUDIT_ONGOING -> steps(scheduling, documents, ACTIVE);
            case PLANNING, REVIEWING_DOCUMENTS -> steps(scheduling, documents, UPCOMING);
        };
    }

    private static List<AuditProgressStep> steps(
            final StepState scheduling,
            final StepState documents,
            final StepState execution) {
        return List.of(
                new AuditProgressStep(SCHEDULE_AUDIT_DATE, scheduling),
                new AuditProgressStep(SUBMIT_AUDIT_DOCUMENTS, documents),
                new AuditProgressStep(PERFORM_AUDIT, execution));
    }
}
