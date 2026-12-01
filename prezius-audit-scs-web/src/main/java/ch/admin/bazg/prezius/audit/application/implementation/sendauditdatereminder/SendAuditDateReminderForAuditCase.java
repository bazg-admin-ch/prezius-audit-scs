package ch.admin.bazg.prezius.audit.application.implementation.sendauditdatereminder;

import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendAuditDateReminderPort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetAuditCasePort;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Sends the reminder of a single audit case in its own transaction, so that the notification command and
 * the sent timestamp are committed or rolled back together and one failing case does not affect the others.
 */
@Component
@RequiredArgsConstructor
@Transactional
class SendAuditDateReminderForAuditCase {

    private final GetAuditCasePort getAuditCasePort;
    private final SendAuditDateReminderPort sendAuditDateReminderPort;

    boolean sendIfDue(final UUID auditCaseId, final LocalDate today) {
        final AuditCase auditCase = getAuditCasePort.getById(auditCaseId).orElse(null);
        if (auditCase == null || !auditCase.isAuditDateReminderDue(today)) {
            return false;
        }
        sendAuditDateReminderPort.send(new SendAuditDateReminderPort.Reminder(
                auditCase.getId(),
                auditCase.getBusinessPartner().getId(),
                auditCase.getAuditOn(),
                auditCase.getAuditDurationInDays()));
        auditCase.markAuditDateReminderSent(LocalDateTime.now());
        return true;
    }
}
