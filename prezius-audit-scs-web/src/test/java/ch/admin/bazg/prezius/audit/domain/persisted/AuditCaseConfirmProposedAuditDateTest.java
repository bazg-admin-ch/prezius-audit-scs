package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.domainservice.AuditBusinessCalendar;
import ch.admin.bazg.prezius.audit.domain.exception.AuditDateCannotBeConfirmedException;
import ch.admin.bazg.prezius.audit.domain.exception.ConfirmedAuditDateIsNotProposedException;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuditCaseConfirmProposedAuditDateTest {

    @Test
    void givenDateRangeProposalsAndDateFifteenDaysAhead_whenConfirming_thenSetsReminderAndReviewingStatus() {
        final LocalDate proposedDate = AuditBusinessCalendar.today().plusDays(15);
        final ManualAuditCase auditCase = caseWithProposals(AuditStatus.PLANNING, SchedulingMode.DATE_RANGE,
                SchedulingStatus.AWAITING_EMK_CONFIRMATION, List.of(proposedDate, proposedDate.plusDays(1),
                        proposedDate.plusDays(2)));

        auditCase.confirmProposedAuditDate(proposedDate);

        assertThat(auditCase.getAuditOn()).isEqualTo(proposedDate);
        assertThat(auditCase.getStatus()).isEqualTo(AuditStatus.REVIEWING_DOCUMENTS);
        assertThat(auditCase.isAuditDateReminderRequired()).isTrue();
        assertThat(auditCase.getAuditDateReminderSentAt()).isNull();
        assertThat(auditCase.canConfirmAuditDate()).isFalse();
    }

    @Test
    void givenBindingProposalsAndDateFourteenDaysAhead_whenConfirming_thenResetsReminder() {
        final LocalDate proposedDate = AuditBusinessCalendar.today().plusDays(14);
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .status(AuditStatus.REVIEWING_DOCUMENTS)
                .auditDateReminderRequired(true)
                .auditDateReminderSentAt(LocalDateTime.now().minusDays(1))
                .scheduling(scheduling(SchedulingMode.BINDING_REQUEST,
                        SchedulingStatus.AWAITING_EMK_CONFIRMATION, List.of(proposedDate))));

        auditCase.confirmProposedAuditDate(proposedDate);

        assertThat(auditCase.getAuditOn()).isEqualTo(proposedDate);
        assertThat(auditCase.getStatus()).isEqualTo(AuditStatus.REVIEWING_DOCUMENTS);
        assertThat(auditCase.isAuditDateReminderRequired()).isFalse();
        assertThat(auditCase.getAuditDateReminderSentAt()).isNull();
    }

    @Test
    void givenProposalForToday_whenConfirming_thenAcceptsWithoutReminder() {
        final LocalDate today = LocalDate.now();
        final ManualAuditCase auditCase = caseWithProposals(AuditStatus.PLANNING, SchedulingMode.BINDING_REQUEST,
                SchedulingStatus.AWAITING_EMK_CONFIRMATION, List.of(today));

        auditCase.confirmProposedAuditDate(today);

        assertThat(auditCase.getAuditOn()).isEqualTo(today);
        assertThat(auditCase.isAuditDateReminderRequired()).isFalse();
    }

    @Test
    void givenUnproposedDate_whenConfirming_thenRejectsWithoutChangingCase() {
        final LocalDate proposedDate = LocalDate.now().plusDays(20);
        final ManualAuditCase auditCase = caseWithProposals(AuditStatus.PLANNING, SchedulingMode.DATE_RANGE,
                SchedulingStatus.AWAITING_EMK_CONFIRMATION, List.of(proposedDate));

        assertThatThrownBy(() -> auditCase.confirmProposedAuditDate(proposedDate.plusDays(1)))
                .isInstanceOf(ConfirmedAuditDateIsNotProposedException.class);
        assertUnchanged(auditCase);
    }

    @Test
    void givenPastProposal_whenConfirming_thenRejectsWithoutChangingCase() {
        final LocalDate yesterday = LocalDate.now().minusDays(1);
        final ManualAuditCase auditCase = caseWithProposals(AuditStatus.PLANNING, SchedulingMode.BINDING_REQUEST,
                SchedulingStatus.AWAITING_EMK_CONFIRMATION, List.of(yesterday));

        assertThatThrownBy(() -> auditCase.confirmProposedAuditDate(yesterday))
                .isInstanceOf(AuditDateCannotBeConfirmedException.class);
        assertUnchanged(auditCase);
    }

    @Test
    void givenWrongSchedulingOrAuditStatus_whenConfirming_thenRejectsWithoutChangingCase() {
        final LocalDate proposedDate = LocalDate.now().plusDays(20);
        for (final SchedulingMode mode : SchedulingMode.values()) {
            final ManualAuditCase awaitingBp = caseWithProposals(AuditStatus.PLANNING, mode,
                    SchedulingStatus.AWAITING_BP_RESPONSE, List.of(proposedDate));
            assertThatThrownBy(() -> awaitingBp.confirmProposedAuditDate(proposedDate))
                    .isInstanceOf(AuditDateCannotBeConfirmedException.class);
            assertUnchanged(awaitingBp);

            final ManualAuditCase ongoing = caseWithProposals(AuditStatus.AUDIT_ONGOING, mode,
                    SchedulingStatus.AWAITING_EMK_CONFIRMATION, List.of(proposedDate));
            assertThatThrownBy(() -> ongoing.confirmProposedAuditDate(proposedDate))
                    .isInstanceOf(AuditDateCannotBeConfirmedException.class);
            assertUnchanged(ongoing);
        }
    }

    private static ManualAuditCase caseWithProposals(
            final AuditStatus status, final SchedulingMode mode, final SchedulingStatus schedulingStatus,
            final List<LocalDate> dates) {
        return ManualAuditCaseGenerator.generate(builder -> builder.status(status)
                .scheduling(scheduling(mode, schedulingStatus, dates)));
    }

    private static AuditScheduling scheduling(
            final SchedulingMode mode, final SchedulingStatus status, final List<LocalDate> dates) {
        return AuditScheduling.builder().mode(mode).status(status).proposedAuditDates(dates).build();
    }

    private static void assertUnchanged(final ManualAuditCase auditCase) {
        assertThat(auditCase.getAuditOn()).isNull();
        assertThat(auditCase.getStatus()).isNotEqualTo(AuditStatus.REVIEWING_DOCUMENTS);
        assertThat(auditCase.isAuditDateReminderRequired()).isFalse();
    }
}
