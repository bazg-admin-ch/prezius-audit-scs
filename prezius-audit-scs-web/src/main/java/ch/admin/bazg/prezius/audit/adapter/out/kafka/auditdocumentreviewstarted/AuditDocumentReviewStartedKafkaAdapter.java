package ch.admin.bazg.prezius.audit.adapter.out.kafka.auditdocumentreviewstarted;

import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditDocumentReviewStartedEventPort;
import ch.admin.bazg.prezius.event.application.documentreview.PreziusAuditDocumentReviewStartedEvent;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class AuditDocumentReviewStartedKafkaAdapter implements PublishAuditDocumentReviewStartedEventPort {

    private final TransactionalOutbox outbox;

    @Override
    public void publish(final EventData eventData) {
        final PreziusAuditDocumentReviewStartedEvent event =
                PreziusAuditDocumentReviewStartedEventBuilder.create(eventData).build();
        outbox.sendMessage(event, PreziusAuditDocumentReviewStartedEvent.TypeRef.DEFAULT_TOPIC);
    }
}
