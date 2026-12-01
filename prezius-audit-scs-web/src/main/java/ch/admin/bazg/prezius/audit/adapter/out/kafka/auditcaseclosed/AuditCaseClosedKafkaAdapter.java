package ch.admin.bazg.prezius.audit.adapter.out.kafka.auditcaseclosed;

import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditCaseClosedEventPort;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseClosedEvent;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class AuditCaseClosedKafkaAdapter implements PublishAuditCaseClosedEventPort {

    private final TransactionalOutbox outbox;

    @Override
    public void publish(final EventData eventData) {
        final PreziusAuditCaseClosedEvent event = PreziusAuditCaseClosedEventBuilder.create(eventData).build();
        outbox.sendMessage(event, PreziusAuditCaseClosedEvent.TypeRef.DEFAULT_TOPIC);
    }
}
