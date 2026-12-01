package ch.admin.bazg.prezius.audit.adapter.in.scheduler;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.SendAuditDateReminderUseCase;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SendAuditDateReminderSchedulerTest {

    @Test
    void givenScheduledRun_whenProcessing_thenDelegatesToTheUseCase() {
        final SendAuditDateReminderUseCase useCase = mock(SendAuditDateReminderUseCase.class);

        new SendAuditDateReminderScheduler(useCase).process();

        verify(useCase).process();
    }
}
