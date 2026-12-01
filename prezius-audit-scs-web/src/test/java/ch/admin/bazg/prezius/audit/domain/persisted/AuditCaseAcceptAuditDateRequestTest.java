package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.domainservice.AuditBusinessCalendar;
import ch.admin.bazg.prezius.audit.domain.exception.AuditDateRequestCannotBeAcceptedException;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuditCaseAcceptAuditDateRequestTest {

    @Test
    void givenBindingRequestFifteenDaysAhead_whenAccepting_thenSetsReminderAndReviewingStatus() {
        final LocalDate requestedDate = AuditBusinessCalendar.today().plusDays(15);
        final ManualAuditCase auditCase = bindingCase(AuditStatus.PLANNING, requestedDate);

        auditCase.acceptAuditDateRequest();

        assertThat(auditCase.getAuditOn()).isEqualTo(requestedDate);
        assertThat(auditCase.getStatus()).isEqualTo(AuditStatus.REVIEWING_DOCUMENTS);
        assertThat(auditCase.isAuditDateReminderRequired()).isTrue();
        assertThat(auditCase.getAuditDateReminderSentAt()).isNull();
        assertThat(auditCase.canAcceptAuditDates()).isFalse();
        assertThatThrownBy(auditCase::acceptAuditDateRequest)
                .isInstanceOf(AuditDateRequestCannotBeAcceptedException.class);
    }

    @Test
    void givenRescheduledReviewingCaseFourteenDaysAhead_whenAccepting_thenKeepsStatusAndResetsReminder() {
        final LocalDate requestedDate = AuditBusinessCalendar.today().plusDays(14);
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .status(AuditStatus.REVIEWING_DOCUMENTS)
                .auditOn(null)
                .auditDateReminderRequired(true)
                .auditDateReminderSentAt(LocalDateTime.now().minusDays(1))
                .scheduling(bindingScheduling(requestedDate)));

        auditCase.acceptAuditDateRequest();

        assertThat(auditCase.getStatus()).isEqualTo(AuditStatus.REVIEWING_DOCUMENTS);
        assertThat(auditCase.getAuditOn()).isEqualTo(requestedDate);
        assertThat(auditCase.isAuditDateReminderRequired()).isFalse();
        assertThat(auditCase.getAuditDateReminderSentAt()).isNull();
    }

    @Test
    void givenWrongModeOrStatusOrMissingDate_whenAccepting_thenRejectsWithoutChangingCase() {
        final LocalDate requestedDate = LocalDate.now().plusDays(20);
        for (final SchedulingMode mode : SchedulingMode.values()) {
            for (final SchedulingStatus status : SchedulingStatus.values()) {
                if (mode == SchedulingMode.BINDING_REQUEST && status == SchedulingStatus.AWAITING_BP_RESPONSE) {
                    continue;
                }
                final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                        .scheduling(AuditScheduling.builder()
                                .mode(mode).status(status).requestedAuditOn(requestedDate).build()));
                assertThatThrownBy(auditCase::acceptAuditDateRequest)
                        .isInstanceOf(AuditDateRequestCannotBeAcceptedException.class);
                assertThat(auditCase.getAuditOn()).isNull();
            }
        }
        final ManualAuditCase missingDate = bindingCase(AuditStatus.PLANNING, null);
        assertThatThrownBy(missingDate::acceptAuditDateRequest)
                .isInstanceOf(AuditDateRequestCannotBeAcceptedException.class);
    }

    private static ManualAuditCase bindingCase(final AuditStatus status, final LocalDate requestedDate) {
        return ManualAuditCaseGenerator.generate(builder -> builder
                .status(status).scheduling(bindingScheduling(requestedDate)));
    }

    private static AuditScheduling bindingScheduling(final LocalDate requestedDate) {
        return AuditScheduling.builder()
                .mode(SchedulingMode.BINDING_REQUEST)
                .status(SchedulingStatus.AWAITING_BP_RESPONSE)
                .requestedAuditOn(requestedDate)
                .build();
    }
}
