package ch.admin.bazg.prezius.audit.adapter.out.kafka;

import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseCanceledEvent;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AuditCaseCanceledKafkaAdapterTest {

    @Mock
    private TransactionalOutbox outbox;

    @InjectMocks
    private AuditCaseCanceledKafkaAdapter adapterUnderTest;

    @Test
    void givenApplicationAuditCase_whenPublish_thenEnqueuesEventWithStableIdempotenceId() {
        final ApplicationAuditCase auditCase = ApplicationAuditCaseGenerator.generate();

        adapterUnderTest.publishAuditCaseCanceledEvent(auditCase);

        final ArgumentCaptor<PreziusAuditCaseCanceledEvent> eventCaptor =
                ArgumentCaptor.forClass(PreziusAuditCaseCanceledEvent.class);
        verify(outbox).sendMessage(eventCaptor.capture(), eq(PreziusAuditCaseCanceledEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(eventCaptor.getValue().getIdentity().getIdempotenceId()).isEqualTo(auditCase.getId().toString());
    }

    @Test
    void givenManualAuditCase_whenPublish_thenEnqueuesEventWithStableIdempotenceId() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate();

        adapterUnderTest.publishAuditCaseCanceledEvent(auditCase);

        final ArgumentCaptor<PreziusAuditCaseCanceledEvent> eventCaptor =
                ArgumentCaptor.forClass(PreziusAuditCaseCanceledEvent.class);
        verify(outbox).sendMessage(eventCaptor.capture(), eq(PreziusAuditCaseCanceledEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(eventCaptor.getValue().getIdentity().getIdempotenceId()).isEqualTo(auditCase.getId().toString());
    }
}
