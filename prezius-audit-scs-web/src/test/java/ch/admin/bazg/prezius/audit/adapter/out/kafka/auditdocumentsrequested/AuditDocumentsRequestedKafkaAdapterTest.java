package ch.admin.bazg.prezius.audit.adapter.out.kafka.auditdocumentsrequested;

import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditDocumentsRequestedEventPort.EventData;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.event.registration.auditdocumentsrequested.PreziusAuditDocumentsRequestedEvent;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AuditDocumentsRequestedKafkaAdapterTest {

    private final TransactionalOutbox outbox = mock(TransactionalOutbox.class);
    private final AuditDocumentsRequestedKafkaAdapter adapter = new AuditDocumentsRequestedKafkaAdapter(outbox);

    @Test
    void givenEventData_whenPublishing_thenSendsEventToDefaultTopicViaOutbox() {
        final UUID auditCaseId = UUID.randomUUID();

        adapter.publish(new EventData(AuditOrigin.MANUAL, auditCaseId, "AUD-2026-0001", "bp-1",
                ZonedDateTime.now(), List.of("a.pdf")));

        final ArgumentCaptor<PreziusAuditDocumentsRequestedEvent> captor =
                ArgumentCaptor.forClass(PreziusAuditDocumentsRequestedEvent.class);
        verify(outbox).sendMessage(captor.capture(), eq(PreziusAuditDocumentsRequestedEvent.TypeRef.DEFAULT_TOPIC));
        final PreziusAuditDocumentsRequestedEvent event = captor.getValue();
        assertThat(event.getReferences().getAuditCaseReference().getAuditCaseId()).isEqualTo(auditCaseId.toString());
        assertThat(event.getPayload().getRejectedDocuments().getFirst().getFileNames()).containsExactly("a.pdf");
    }
}
