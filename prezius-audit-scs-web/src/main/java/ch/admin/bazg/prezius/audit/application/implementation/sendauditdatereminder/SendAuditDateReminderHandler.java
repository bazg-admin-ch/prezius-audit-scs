package ch.admin.bazg.prezius.audit.application.implementation.sendauditdatereminder;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.SendAuditDateReminderUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetAuditCasePort;
import ch.admin.bazg.prezius.audit.domain.domainservice.AuditBusinessCalendar;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * No @Transactional here because every audit case is processed in its own transaction.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class SendAuditDateReminderHandler implements SendAuditDateReminderUseCase {

    private final GetAuditCasePort getAuditCasePort;
    private final SendAuditDateReminderForAuditCase sendAuditDateReminderForAuditCase;

    @Override
    public void process() {
        final LocalDate today = AuditBusinessCalendar.today();
        final List<UUID> auditCaseIds = getAuditCasePort.findIdsDueForAuditDateReminder(today);
        int sent = 0;
        int skipped = 0;
        int failed = 0;
        for (final UUID auditCaseId : auditCaseIds) {
            try {
                if (sendAuditDateReminderForAuditCase.sendIfDue(auditCaseId, today)) {
                    sent++;
                } else {
                    skipped++;
                }
            } catch (final RuntimeException e) {
                failed++;
                log.error("Audit date reminder for audit case {} failed and is retried on the next run", auditCaseId, e);
            }
        }
        log.info("Audit date reminders: {} due, {} sent, {} skipped, {} failed",
                auditCaseIds.size(), sent, skipped, failed);
    }
}
