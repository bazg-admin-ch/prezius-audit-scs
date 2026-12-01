package ch.admin.bazg.prezius.audit.adapter.in.kafka;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.CancelAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetAuditCasePort;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.event.application.canceled.v1.ApplicationCanceledReferences;
import ch.admin.bazg.prezius.event.application.canceled.v1.ApplicationReference;
import ch.admin.bazg.prezius.event.application.canceled.v1.PreziusApplicationCanceledEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PreziusApplicationCanceledEventAdapterTest {

    @Mock
    private GetAuditCasePort getAuditCasePort;

    @Mock
    private CancelAuditCaseUseCase cancelAuditCaseUseCase;

    @InjectMocks
    private PreziusApplicationCanceledEventAdapter adapterUnderTest;

    @Test
    void givenLinkedAuditCase_whenProcess_thenCancelsItWithApplicationReason() {
        final UUID applicationId = UUID.randomUUID();
        final ApplicationAuditCase auditCase = ApplicationAuditCaseGenerator.generate();
        final PreziusApplicationCanceledEvent event = newEvent(applicationId);
        when(getAuditCasePort.getByApplicationId(applicationId)).thenReturn(Optional.of(auditCase));

        adapterUnderTest.process(event);

        verify(cancelAuditCaseUseCase).cancel(new CancelAuditCaseUseCase.Input(
                auditCase.getId(),
                CancelAuditCaseUseCase.APPLICATION_CANCELED_REASON,
                true));
    }

    @Test
    void givenAlreadyCanceledAuditCase_whenProcess_thenDoesNothing() {
        final UUID applicationId = UUID.randomUUID();
        final ApplicationAuditCase auditCase = ApplicationAuditCaseGenerator.generate(
                builder -> builder.status(AuditStatus.CANCELED));
        when(getAuditCasePort.getByApplicationId(applicationId)).thenReturn(Optional.of(auditCase));

        adapterUnderTest.process(newEvent(applicationId));

        verify(cancelAuditCaseUseCase, never()).cancel(any());
    }

    @Test
    void givenNoLinkedAuditCase_whenProcess_thenDoesNothing() {
        final UUID applicationId = UUID.randomUUID();
        when(getAuditCasePort.getByApplicationId(applicationId)).thenReturn(Optional.empty());

        adapterUnderTest.process(newEvent(applicationId));

        verify(cancelAuditCaseUseCase, never()).cancel(any());
    }

    private static PreziusApplicationCanceledEvent newEvent(final UUID applicationId) {
        final PreziusApplicationCanceledEvent event = mock();
        final ApplicationReference applicationReference = mock();
        final ApplicationCanceledReferences references = mock();
        when(applicationReference.getApplicationId()).thenReturn(applicationId.toString());
        when(references.getApplicationReference()).thenReturn(applicationReference);
        when(event.getReferences()).thenReturn(references);
        return event;
    }
}
