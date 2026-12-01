package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.function.UnaryOperator;

import static org.assertj.core.api.Assertions.assertThat;

class AuditCaseAuditDateReminderTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 10, 13);

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 13, 14})
    void givenAuditDateWithinTheNext14Days_whenCheckingDue_thenReminderIsDue(final int daysAhead) {
        final ManualAuditCase auditCase = reminderCase(builder -> builder.auditOn(TODAY.plusDays(daysAhead)));

        assertThat(auditCase.isAuditDateReminderDue(TODAY)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 15, 30})
    void givenAuditDateTodayInThePastOrBeyond14Days_whenCheckingDue_thenReminderIsNotDue(final int daysAhead) {
        final ManualAuditCase auditCase = reminderCase(builder -> builder.auditOn(TODAY.plusDays(daysAhead)));

        assertThat(auditCase.isAuditDateReminderDue(TODAY)).isFalse();
    }

    @Test
    void givenNoAuditDate_whenCheckingDue_thenReminderIsNotDue() {
        final ManualAuditCase auditCase = reminderCase(builder -> builder.auditOn(null));

        assertThat(auditCase.isAuditDateReminderDue(TODAY)).isFalse();
    }

    @Test
    void givenReminderNotRequired_whenCheckingDue_thenReminderIsNotDue() {
        final ManualAuditCase auditCase = reminderCase(builder -> builder.auditDateReminderRequired(false));

        assertThat(auditCase.isAuditDateReminderDue(TODAY)).isFalse();
    }

    @Test
    void givenReminderAlreadySent_whenCheckingDue_thenReminderIsNotDue() {
        final ManualAuditCase auditCase = reminderCase(
                builder -> builder.auditDateReminderSentAt(LocalDateTime.of(2026, 10, 12, 9, 0)));

        assertThat(auditCase.isAuditDateReminderDue(TODAY)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = AuditStatus.class, names = "REVIEWING_DOCUMENTS", mode = EnumSource.Mode.EXCLUDE)
    void givenStatusOtherThanReviewingDocuments_whenCheckingDue_thenReminderIsNotDue(final AuditStatus status) {
        final ManualAuditCase auditCase = reminderCase(builder -> builder.status(status));

        assertThat(auditCase.isAuditDateReminderDue(TODAY)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 13, 14})
    void givenAuditDateConfirmedWithinTheReminderWindow_whenCheckingRequirement_thenNoReminderIsRequired(
            final int daysAhead) {
        assertThat(AuditCase.requiresAuditDateReminder(TODAY.plusDays(daysAhead), TODAY)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(ints = {15, 16, 60})
    void givenAuditDateConfirmedBeforeTheReminderWindow_whenCheckingRequirement_thenReminderIsRequired(
            final int daysAhead) {
        assertThat(AuditCase.requiresAuditDateReminder(TODAY.plusDays(daysAhead), TODAY)).isTrue();
    }

    @Test
    void givenAuditDateConfirmed15DaysAhead_whenCheckingDue_thenReminderIsSentFromTheNextDayOnly() {
        final LocalDate auditOn = TODAY.plusDays(15);
        final ManualAuditCase auditCase = reminderCase(builder -> builder
                .auditOn(auditOn)
                .auditDateReminderRequired(AuditCase.requiresAuditDateReminder(auditOn, TODAY)));

        assertThat(auditCase.isAuditDateReminderDue(TODAY)).isFalse();
        assertThat(auditCase.isAuditDateReminderDue(TODAY.plusDays(1))).isTrue();
    }

    @Test
    void givenAuditDateConfirmed14DaysAhead_whenCheckingDue_thenNoReminderIsEverSent() {
        final LocalDate auditOn = TODAY.plusDays(14);
        final ManualAuditCase auditCase = reminderCase(builder -> builder
                .auditOn(auditOn)
                .auditDateReminderRequired(AuditCase.requiresAuditDateReminder(auditOn, TODAY)));

        assertThat(auditCase.isAuditDateReminderDue(TODAY)).isFalse();
        assertThat(auditCase.isAuditDateReminderDue(TODAY.plusDays(1))).isFalse();
    }

    @Test
    void givenDueReminder_whenMarkingAsSent_thenStoresSentTimestampAndIsNoLongerDue() {
        final ManualAuditCase auditCase = reminderCase(builder -> builder);
        final LocalDateTime sentAt = LocalDateTime.of(2026, 10, 13, 9, 0, 3);

        auditCase.markAuditDateReminderSent(sentAt);

        assertThat(auditCase.getAuditDateReminderSentAt()).isEqualTo(sentAt);
        assertThat(auditCase.getModifiedAt()).isEqualTo(sentAt);
        assertThat(auditCase.isAuditDateReminderRequired()).isTrue();
        assertThat(auditCase.isAuditDateReminderDue(TODAY)).isFalse();
    }

    private static ManualAuditCase reminderCase(final UnaryOperator<ManualAuditCase.ManualAuditCaseBuilder> decorator) {
        return ManualAuditCaseGenerator.generate(builder -> decorator.apply(builder
                .status(AuditStatus.REVIEWING_DOCUMENTS)
                .auditOn(TODAY.plusDays(10))
                .auditDateReminderRequired(true)
                .auditDateReminderSentAt(null)));
    }
}
