package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.domainservice.AuditBusinessCalendar;
import ch.admin.bazg.prezius.audit.domain.exception.AuditStatusTransitionNotAllowedException;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.audit.domain.valueobject.LegalBasis;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.AUDIT_ONGOING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.CANCELED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.PLANNING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.REVIEWING_DOCUMENTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ManualAuditCaseTest {

    @ParameterizedTest
    @EnumSource(LegalBasis.class)
    void givenBusinessPartnerAndLegalBasis_whenCreateNew_thenInitializesManualPlanningCase(final LegalBasis legalBasis) {
        final BusinessPartner partner = BusinessPartnerGenerator.generate();

        final ManualAuditCase auditCase = ManualAuditCase.createNew(legalBasis, partner);

        assertThat(auditCase.getId()).isNotNull();
        assertThat(auditCase.getBusinessId()).matches("\\d{6}-PMAC-00-\\d{6}");
        assertThat(auditCase.getOrigin()).isEqualTo(AuditOrigin.MANUAL);
        assertThat(auditCase.getStatus()).isEqualTo(PLANNING);
        assertThat(auditCase.getLegalBasis()).isEqualTo(legalBasis);
        assertThat(auditCase.getBusinessPartner()).isSameAs(partner);
        assertThat(auditCase.getCreatedAt()).isNotNull();
        assertThat(auditCase.getModifiedAt()).isEqualTo(auditCase.getCreatedAt());
        assertThat(auditCase.getScheduling()).isNull();
        assertThat(auditCase.getDocumentReview()).isNull();
        assertThat(auditCase.getAuditOn()).isNull();
        assertThat(auditCase.getStartedAt()).isNull();
        assertThat(auditCase.getClosedAt()).isNull();
        assertThat(auditCase.getCanceledAt()).isNull();
        assertThat(auditCase.getCancelReason()).isNull();
        assertThat(auditCase.isReportUploaded()).isFalse();
        assertThat(auditCase.isAuditDateReminderRequired()).isFalse();
        assertThat(auditCase.getAuditDateReminderSentAt()).isNull();
    }

    @Test
    void canDelete_whenPlanningWithoutSchedulingAndOriginManual_thenReturnsTrue() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate();

        assertThat(manualAuditCase.canDelete()).isTrue();
    }

    @Test
    void canDelete_whenSchedulingIsSet_thenReturnsFalse() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.scheduling(AuditSchedulingGenerator.generate()));

        assertThat(manualAuditCase.canDelete()).isFalse();
    }

    @Test
    void canDelete_whenStatusIsNotPlanning_thenReturnsFalse() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.status(AuditStatus.CANCELED));

        assertThat(manualAuditCase.canDelete()).isFalse();
    }

    @Test
    void canStart_whenAuditOnIsNull_thenReturnsFalse() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate();

        assertThat(manualAuditCase.canStart()).isFalse();
    }

    @Test
    void canStart_whenAuditOnIsSetAndDocumentsSubmitted_thenReturnsTrue() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.auditOn(LocalDate.now().plusDays(5))
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_SUBMITTED)));

        assertThat(manualAuditCase.canStart()).isTrue();
    }

    @Test
    void given_ongoing_audit_case_when_marking_closed_then_transitions_and_sets_close_time() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.status(AUDIT_ONGOING)
                        .reportUploaded(true)
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.COMPLETE)));

        manualAuditCase.markClosed();

        assertThat(manualAuditCase.getStatus()).isEqualTo(AuditStatus.CLOSED);
        assertThat(manualAuditCase.getClosedAt()).isNotNull();
        assertThat(manualAuditCase.getModifiedAt()).isNotNull();
    }

    @ParameterizedTest
    @EnumSource(value = AuditStatus.class, names = "AUDIT_ONGOING", mode = EnumSource.Mode.EXCLUDE)
    void given_other_status_when_marking_closed_then_rejects_and_preserves_state(final AuditStatus status) {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.status(status));
        final LocalDateTime previousModifiedAt = manualAuditCase.getModifiedAt();

        assertThatThrownBy(manualAuditCase::markClosed)
                .isInstanceOf(AuditStatusTransitionNotAllowedException.class);

        assertThat(manualAuditCase.getStatus()).isEqualTo(status);
        assertThat(manualAuditCase.getClosedAt()).isNull();
        assertThat(manualAuditCase.getModifiedAt()).isEqualTo(previousModifiedAt);
    }

    @Test
    void givenReviewingDocumentsAuditCaseWithFutureAuditDate_whenMarkStarted_thenTransitionsToAuditOngoingAndSetsStartedAt() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder
                        .status(REVIEWING_DOCUMENTS)
                        .auditOn(LocalDate.now().plusDays(5))
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_SUBMITTED)));

        manualAuditCase.markStarted();

        assertThat(manualAuditCase.getStatus()).isEqualTo(AUDIT_ONGOING);
        assertThat(manualAuditCase.getStartedAt()).isNotNull();
    }

    @Test
    void givenPlanningAuditCase_whenMarkStarted_thenThrowsAuditStatusTransitionNotAllowedExceptionAndKeepsState() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.auditOn(LocalDate.now().plusDays(5)));

        assertThatThrownBy(manualAuditCase::markStarted)
                .isInstanceOf(AuditStatusTransitionNotAllowedException.class);

        assertThat(manualAuditCase.getStatus()).isEqualTo(PLANNING);
        assertThat(manualAuditCase.getStartedAt()).isNull();
    }

    @Test
    void canCancel_whenPlanningWithoutScheduling_thenReturnsTrue() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate();

        assertThat(manualAuditCase.canCancel()).isTrue();
    }

    @Test
    void canCancel_whenSchedulingIsSet_thenReturnsTrue() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.scheduling(AuditSchedulingGenerator.generate()));

        assertThat(manualAuditCase.canCancel()).isTrue();
    }

    @Test
    void givenPlanningCase_whenCancel_thenSetsCanceledStateAndMetadata() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate();

        manualAuditCase.cancel("No longer required");

        assertThat(manualAuditCase.getStatus()).isEqualTo(CANCELED);
        assertThat(manualAuditCase.getCancelReason()).isEqualTo("No longer required");
        assertThat(manualAuditCase.getCanceledAt()).isNotNull();
        assertThat(manualAuditCase.getModifiedAt()).isNotNull();
    }

    @Test
    void givenClosedCase_whenCancel_thenThrowsAndKeepsState() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.status(AuditStatus.CLOSED));

        assertThatThrownBy(() -> manualAuditCase.cancel("No longer required"))
                .isInstanceOf(AuditStatusTransitionNotAllowedException.class);

        assertThat(manualAuditCase.getStatus()).isEqualTo(AuditStatus.CLOSED);
        assertThat(manualAuditCase.getCancelReason()).isNull();
        assertThat(manualAuditCase.getCanceledAt()).isNull();
    }

    @Test
    void confirmAuditDate_whenAuditOnIsWithin14Days_thenSetsAuditOnAndTransitionsWithoutReminder() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate();
        final LocalDate auditOn = LocalDate.now().plusDays(10);

        manualAuditCase.confirmAuditDate(auditOn);

        assertThat(manualAuditCase.getAuditOn()).isEqualTo(auditOn);
        assertThat(manualAuditCase.getStatus()).isEqualTo(AuditStatus.REVIEWING_DOCUMENTS);
        assertThat(manualAuditCase.isAuditDateReminderRequired()).isFalse();
    }

    @Test
    void confirmAuditDate_whenAuditOnIsMoreThan14DaysAhead_thenSetsAuditDateReminderRequired() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate();
        final LocalDate auditOn = AuditBusinessCalendar.today().plusDays(15);

        manualAuditCase.confirmAuditDate(auditOn);

        assertThat(manualAuditCase.isAuditDateReminderRequired()).isTrue();
    }

    @Test
    void confirmAuditDate_whenAuditOnIsInThePast_thenThrowsAuditStatusTransitionNotAllowedException() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate();
        final LocalDate auditOnInThePast = LocalDate.now().minusDays(1);

        assertThatThrownBy(() -> manualAuditCase.confirmAuditDate(auditOnInThePast))
                .isInstanceOf(AuditStatusTransitionNotAllowedException.class);
        assertThat(manualAuditCase.getAuditOn()).isNull();
        assertThat(manualAuditCase.getStatus()).isEqualTo(AuditStatus.PLANNING);
    }

    @Test
    void givenAuditOngoing_whenUpdateAuditDate_thenUpdateDateAndDurationWithoutChangingStatusOrReminders() {
        final LocalDateTime previousModifiedAt = LocalDateTime.now().minusDays(1);
        final LocalDateTime reminderSentAt = LocalDateTime.now().minusHours(2);
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .status(AuditStatus.AUDIT_ONGOING)
                .auditOn(LocalDate.now())
                .auditDurationInDays(new BigDecimal("1.0"))
                .modifiedAt(previousModifiedAt)
                .auditDateReminderRequired(true)
                .auditDateReminderSentAt(reminderSentAt));
        final LocalDate newAuditOn = LocalDate.now().plusDays(2);
        final BigDecimal newAuditDurationInDays = new BigDecimal("2.5");

        manualAuditCase.updateAuditDate(newAuditOn, newAuditDurationInDays);

        assertThat(manualAuditCase.getAuditOn()).isEqualTo(newAuditOn);
        assertThat(manualAuditCase.getAuditDurationInDays()).isEqualByComparingTo(newAuditDurationInDays);
        assertThat(manualAuditCase.getStatus()).isEqualTo(AuditStatus.AUDIT_ONGOING);
        assertThat(manualAuditCase.isAuditDateReminderRequired()).isTrue();
        assertThat(manualAuditCase.getAuditDateReminderSentAt()).isEqualTo(reminderSentAt);
        assertThat(manualAuditCase.getModifiedAt()).isAfter(previousModifiedAt);
    }

    @Test
    void canPerformSchedulingAction_whenPlanningWithSchedulingAndNoAuditOn_thenReturnsTrue() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.scheduling(AuditSchedulingGenerator.generate()));

        assertThat(manualAuditCase.canPerformSchedulingAction()).isTrue();
    }

    @Test
    void canPerformSchedulingAction_whenAuditOnIsSet_thenReturnsFalse() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.scheduling(AuditSchedulingGenerator.generate())
                        .auditOn(LocalDate.now().plusDays(5)));

        assertThat(manualAuditCase.canPerformSchedulingAction()).isFalse();
    }

    @Test
    void canPerformSchedulingAction_whenSchedulingIsNull_thenReturnsFalse() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate();

        assertThat(manualAuditCase.canPerformSchedulingAction()).isFalse();
    }

    @Test
    void canPerformSchedulingAction_whenStatusIsAuditOngoing_thenReturnsFalse() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.status(AuditStatus.AUDIT_ONGOING).scheduling(AuditSchedulingGenerator.generate()));

        assertThat(manualAuditCase.canPerformSchedulingAction()).isFalse();
    }

    @Test
    void canConfirmAuditDate_whenSchedulingStatusIsAwaitingEmkConfirmation_thenReturnsTrue() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.scheduling(AuditSchedulingGenerator.generate(
                        schedulingBuilder -> schedulingBuilder.status(SchedulingStatus.AWAITING_EMK_CONFIRMATION))));

        assertThat(manualAuditCase.canConfirmAuditDate()).isTrue();
    }

    @Test
    void canConfirmAuditDate_whenSchedulingStatusIsAwaitingBpResponse_thenReturnsFalse() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.scheduling(AuditSchedulingGenerator.generate(
                        schedulingBuilder -> schedulingBuilder.status(SchedulingStatus.AWAITING_BP_RESPONSE))));

        assertThat(manualAuditCase.canConfirmAuditDate()).isFalse();
    }

    @Test
    void canProposeAuditDates_whenSchedulingStatusIsAwaitingBpResponse_thenReturnsTrue() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.scheduling(AuditSchedulingGenerator.generate(
                        schedulingBuilder -> schedulingBuilder.status(SchedulingStatus.AWAITING_BP_RESPONSE))));

        assertThat(manualAuditCase.canProposeAuditDates()).isTrue();
    }

    @Test
    void canProposeAuditDates_whenSchedulingStatusIsAwaitingEmkConfirmation_thenReturnsFalse() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.scheduling(AuditSchedulingGenerator.generate(
                        schedulingBuilder -> schedulingBuilder.status(SchedulingStatus.AWAITING_EMK_CONFIRMATION))));

        assertThat(manualAuditCase.canProposeAuditDates()).isFalse();
    }

    @Test
    void canAcceptAuditDates_whenAwaitingBpResponseAndBindingRequest_thenReturnsTrue() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.scheduling(AuditSchedulingGenerator.generate(
                        schedulingBuilder -> schedulingBuilder
                                .status(SchedulingStatus.AWAITING_BP_RESPONSE)
                                .mode(SchedulingMode.BINDING_REQUEST))));

        assertThat(manualAuditCase.canAcceptAuditDates()).isTrue();
    }

    @Test
    void canAcceptAuditDates_whenModeIsDateRange_thenReturnsFalse() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.scheduling(AuditSchedulingGenerator.generate(
                        schedulingBuilder -> schedulingBuilder
                                .status(SchedulingStatus.AWAITING_BP_RESPONSE)
                                .mode(SchedulingMode.DATE_RANGE))));

        assertThat(manualAuditCase.canAcceptAuditDates()).isFalse();
    }
}
