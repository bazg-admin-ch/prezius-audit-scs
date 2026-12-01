package ch.admin.bazg.prezius.audit.adapter.out.kafka.auditdocumentsrequested;

import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditDocumentsRequestedEventPort;
import ch.admin.bazg.prezius.event.registration.auditdocumentsrequested.PreziusAuditDocumentsRequestedEvent;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class AuditDocumentsRequestedKafkaAdapter implements PublishAuditDocumentsRequestedEventPort {

    private final TransactionalOutbox outbox;

    @Override
    public void publish(final EventData eventData) {
        final PreziusAuditDocumentsRequestedEvent event =
                PreziusAuditDocumentsRequestedEventBuilder.create(eventData).build();
        outbox.sendMessage(event, PreziusAuditDocumentsRequestedEvent.TypeRef.DEFAULT_TOPIC);
    }
}
