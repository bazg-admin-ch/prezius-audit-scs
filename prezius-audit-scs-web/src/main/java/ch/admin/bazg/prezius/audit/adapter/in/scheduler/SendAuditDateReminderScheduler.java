package ch.admin.bazg.prezius.audit.adapter.in.scheduler;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.SendAuditDateReminderUseCase;
import ch.admin.bazg.prezius.audit.domain.domainservice.AuditBusinessCalendar;
import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
@RequiredArgsConstructor
class SendAuditDateReminderScheduler {

    private final SendAuditDateReminderUseCase sendAuditDateReminderUseCase;

    @Scheduled(cron = "${adapter.scheduled-jobs.send-audit-date-reminder-cron-expression}",
            zone = AuditBusinessCalendar.ZONE_ID)
    @SchedulerLock(name = "SendAuditDateReminderScheduler", lockAtLeastFor = "PT1M", lockAtMostFor = "PT30M")
    public void process() {
        sendAuditDateReminderUseCase.process();
    }
}
