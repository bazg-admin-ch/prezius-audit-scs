package ch.admin.bazg.prezius.audit.adapter.out.kafka.auditcaseclosed;

import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditCaseClosedEventPort.EventData;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseClosedEvent;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AuditCaseClosedKafkaAdapterTest {

    @Test
    void given_closed_audit_case_when_publishing_then_sends_event_to_registered_topic() {
        final TransactionalOutbox outbox = mock(TransactionalOutbox.class);
        final AuditCaseClosedKafkaAdapter adapter = new AuditCaseClosedKafkaAdapter(outbox);
        final UUID auditCaseId = UUID.fromString("11111111-1111-4111-8111-111111111111");

        adapter.publish(new EventData(
                AuditOrigin.MANUAL,
                auditCaseId,
                "audit-business-id",
                "bp-1",
                null,
                null));

        final ArgumentCaptor<PreziusAuditCaseClosedEvent> eventCaptor =
                ArgumentCaptor.forClass(PreziusAuditCaseClosedEvent.class);
        verify(outbox).sendMessage(eventCaptor.capture(), eq(PreziusAuditCaseClosedEvent.TypeRef.DEFAULT_TOPIC));
        assertThat(eventCaptor.getValue().getType().getName().toString()).isEqualTo("PreziusAuditCaseClosedEvent");
        assertThat(eventCaptor.getValue().getReferences().getAuditCaseReference().getType().toString())
                .isEqualTo("MANUAL");
    }
}
