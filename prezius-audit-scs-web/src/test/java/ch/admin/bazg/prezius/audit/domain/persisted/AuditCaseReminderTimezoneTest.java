package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.domainservice.AuditBusinessCalendar;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedStatic;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;

class AuditCaseReminderTimezoneTest {

    @ParameterizedTest
    @CsvSource({
            "2026-07-10T22:30:00Z, 2026-07-11, 14, false",
            "2026-07-10T22:30:00Z, 2026-07-11, 15, true",
            "2026-01-10T23:30:00Z, 2026-01-11, 14, false",
            "2026-01-10T23:30:00Z, 2026-01-11, 15, true"
    })
    void givenUtcServerAroundZurichMidnight_whenConfirming_thenUsesTheSameBusinessDateAsReminders(
            final Instant instant, final LocalDate businessDate, final int daysAhead, final boolean reminderRequired) {
        final Clock utcClock = Clock.fixed(instant, ZoneOffset.UTC);
        final Clock zurichClock = Clock.fixed(instant, AuditBusinessCalendar.ZONE);
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate();

        try (MockedStatic<Clock> clocks = mockStatic(Clock.class, CALLS_REAL_METHODS)) {
            clocks.when(Clock::systemDefaultZone).thenReturn(utcClock);
            clocks.when(() -> Clock.system(AuditBusinessCalendar.ZONE)).thenReturn(zurichClock);

            assertThat(LocalDate.now()).isEqualTo(businessDate.minusDays(1));
            assertThat(AuditBusinessCalendar.today()).isEqualTo(businessDate);

            auditCase.confirmAuditDate(businessDate.plusDays(daysAhead));

            assertThat(auditCase.isAuditDateReminderRequired()).isEqualTo(reminderRequired);
            assertThat(auditCase.isAuditDateReminderDue(AuditBusinessCalendar.today())).isFalse();
            assertThat(auditCase.isAuditDateReminderDue(businessDate.plusDays(1))).isEqualTo(reminderRequired);
        }
    }
}
