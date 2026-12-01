package ch.admin.bazg.prezius.audit.domain.domainservice;

import ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep.StepState;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.util.List;

import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStepKey.PERFORM_AUDIT;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStepKey.SCHEDULE_AUDIT_DATE;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStepKey.SUBMIT_AUDIT_DOCUMENTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class AuditProgressCalculatorTest {

    @ParameterizedTest
    @CsvSource(value = {
            "PLANNING, false, null, ACTIVE, UPCOMING, UPCOMING",
            "REVIEWING_DOCUMENTS, true, DOCUMENTS_REQUIRED, COMPLETED, ACTIVE, UPCOMING",
            "REVIEWING_DOCUMENTS, true, DOCUMENTS_SUBMITTED, COMPLETED, COMPLETED, UPCOMING",
            "REVIEWING_DOCUMENTS, true, COMPLETE, COMPLETED, COMPLETED, UPCOMING",
            "AUDIT_ONGOING, true, COMPLETE, COMPLETED, COMPLETED, ACTIVE",
            "AUDIT_ONGOING, true, DOCUMENTS_SUBMITTED, COMPLETED, COMPLETED, ACTIVE",
            "AUDIT_ONGOING, true, DOCUMENTS_REQUIRED, COMPLETED, ACTIVE, ACTIVE",
            "CLOSED, true, COMPLETE, COMPLETED, COMPLETED, COMPLETED",
            "CLOSED, false, null, COMPLETED, COMPLETED, COMPLETED",
            "CLOSED, true, DOCUMENTS_REQUIRED, COMPLETED, COMPLETED, COMPLETED",
            "REVIEWING_DOCUMENTS, false, DOCUMENTS_REQUIRED, ACTIVE, ACTIVE, UPCOMING",
            "REVIEWING_DOCUMENTS, false, DOCUMENTS_SUBMITTED, ACTIVE, COMPLETED, UPCOMING",
            "REVIEWING_DOCUMENTS, true, null, COMPLETED, UPCOMING, UPCOMING"
    }, nullValues = "null")
    void givenAuditState_whenCalculating_thenReturnsOrderedIndependentSteps(
            final AuditStatus status,
            final boolean dateConfirmed,
            final DocumentReviewStatus reviewStatus,
            final StepState scheduling,
            final StepState documents,
            final StepState execution) {
        final LocalDate auditOn = dateConfirmed ? LocalDate.of(2027, 1, 15) : null;

        final List<AuditProgressStep> steps = AuditProgressCalculator.calculate(status, auditOn, reviewStatus);

        assertThat(steps).containsExactly(
                new AuditProgressStep(SCHEDULE_AUDIT_DATE, scheduling),
                new AuditProgressStep(SUBMIT_AUDIT_DOCUMENTS, documents),
                new AuditProgressStep(PERFORM_AUDIT, execution));
    }

    @Test
    void givenMissingAuditStatus_whenCalculating_thenRejectsInput() {
        assertThatNullPointerException().isThrownBy(() -> AuditProgressCalculator.calculate(null, null, null));
    }

    @Test
    void givenCanceledAudit_whenCalculating_thenReturnsNoSteps() {
        assertThat(AuditProgressCalculator.calculate(
                AuditStatus.CANCELED, LocalDate.of(2027, 1, 15), DocumentReviewStatus.DOCUMENTS_REQUIRED)).isEmpty();
    }
}
