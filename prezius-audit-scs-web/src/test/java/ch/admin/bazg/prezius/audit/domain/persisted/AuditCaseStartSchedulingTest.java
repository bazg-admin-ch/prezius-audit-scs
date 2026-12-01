package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.domainservice.AuditBusinessCalendar;
import ch.admin.bazg.prezius.audit.domain.exception.AuditSchedulingCannotBeStartedException;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.PLANNING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.REVIEWING_DOCUMENTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuditCaseStartSchedulingTest {

    @Test
    void givenPlanningCase_whenStartingScheduling_thenKeepsAuditDateAndReplacesExistingScheduling() {
        final LocalDate auditOn = LocalDate.now().plusDays(30);
        final List<LocalDate> proposedDates = new ArrayList<>(List.of(AuditBusinessCalendar.today().plusDays(15)));
        final AuditScheduling existingScheduling = AuditSchedulingGenerator.generate(
                builder -> builder.proposedAuditDates(proposedDates));
        final LocalDateTime reminderSentAt = LocalDateTime.now().minusDays(1);
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .status(PLANNING)
                .auditOn(auditOn)
                .scheduling(existingScheduling)
                .auditDateReminderRequired(true)
                .auditDateReminderSentAt(reminderSentAt));
        final AuditScheduling newScheduling = createScheduling(SchedulingMode.BINDING_REQUEST);

        auditCase.startScheduling(newScheduling, new BigDecimal("2.5"));

        assertThat(auditCase.getStatus()).isEqualTo(PLANNING);
        assertThat(auditCase.getAuditOn()).isEqualTo(auditOn);
        assertThat(auditCase.getAuditDurationInDays()).isEqualByComparingTo("2.5");
        assertThat(auditCase.getScheduling()).isSameAs(newScheduling);
        assertThat(auditCase.getScheduling().getProposedAuditDates()).isEmpty();
        assertThat(proposedDates).isEmpty();
        assertThat(auditCase.isAuditDateReminderRequired()).isFalse();
        assertThat(auditCase.getAuditDateReminderSentAt()).isNull();
    }

    @Test
    void givenReviewingDocumentsCase_whenStartingScheduling_thenClearsAuditDateAndResetsReminderState() {
        final LocalDateTime reminderSentAt = LocalDateTime.now().minusDays(1);
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .status(REVIEWING_DOCUMENTS)
                .auditOn(LocalDate.now().plusDays(20))
                .auditDateReminderRequired(true)
                .auditDateReminderSentAt(reminderSentAt));
        final AuditScheduling newScheduling = createScheduling(SchedulingMode.DATE_RANGE);

        auditCase.startScheduling(newScheduling, new BigDecimal("1.5"));

        assertThat(auditCase.getStatus()).isEqualTo(REVIEWING_DOCUMENTS);
        assertThat(auditCase.getAuditOn()).isNull();
        assertThat(auditCase.getAuditDurationInDays()).isEqualByComparingTo("1.5");
        assertThat(auditCase.getScheduling()).isSameAs(newScheduling);
        assertThat(auditCase.isAuditDateReminderRequired()).isFalse();
        assertThat(auditCase.getAuditDateReminderSentAt()).isNull();
    }

    @Test
    void givenCaseInAnotherStatus_whenStartingScheduling_thenThrowsWithoutChangingTheCaseOrReminderState() {
        final LocalDate proposedDate = AuditBusinessCalendar.today().plusDays(15);
        final AuditScheduling existingScheduling = AuditSchedulingGenerator.generate(
                builder -> builder.proposedAuditDates(new ArrayList<>(List.of(proposedDate))));
        final LocalDate auditOn = LocalDate.now().plusDays(20);
        final LocalDateTime reminderSentAt = LocalDateTime.now().minusDays(1);
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .status(AuditStatus.AUDIT_ONGOING)
                .auditOn(auditOn)
                .scheduling(existingScheduling)
                .auditDateReminderRequired(true)
                .auditDateReminderSentAt(reminderSentAt));
        final AuditScheduling newScheduling = createScheduling(SchedulingMode.BINDING_REQUEST);

        assertThatThrownBy(() -> auditCase.startScheduling(newScheduling, new BigDecimal("2.0")))
                .isInstanceOf(AuditSchedulingCannotBeStartedException.class);

        assertThat(auditCase.getStatus()).isEqualTo(AuditStatus.AUDIT_ONGOING);
        assertThat(auditCase.getAuditOn()).isEqualTo(auditOn);
        assertThat(auditCase.getScheduling()).isSameAs(existingScheduling);
        assertThat(auditCase.getScheduling().getProposedAuditDates()).containsExactly(proposedDate);
        assertThat(auditCase.isAuditDateReminderRequired()).isTrue();
        assertThat(auditCase.getAuditDateReminderSentAt()).isEqualTo(reminderSentAt);
    }

    private static AuditScheduling createScheduling(final SchedulingMode mode) {
        return AuditScheduling.builder()
                .mode(mode)
                .status(SchedulingStatus.AWAITING_BP_RESPONSE)
                .requestedRangeStartOn(mode == SchedulingMode.DATE_RANGE ? LocalDate.now().plusDays(10) : null)
                .requestedRangeEndOn(mode == SchedulingMode.DATE_RANGE ? LocalDate.now().plusDays(23) : null)
                .requestedAuditOn(mode == SchedulingMode.BINDING_REQUEST ? LocalDate.now().plusDays(10) : null)
                .messageToBp("Please respond to the appointment request.")
                .build();
    }
}
