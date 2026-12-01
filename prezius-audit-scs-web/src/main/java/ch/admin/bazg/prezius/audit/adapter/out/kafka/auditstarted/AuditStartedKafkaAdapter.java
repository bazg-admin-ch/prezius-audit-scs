package ch.admin.bazg.prezius.audit.adapter.out.kafka.auditstarted;

import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditStartedEventPort;
import ch.admin.bazg.prezius.event.application.auditstarted.PreziusAuditStartedEvent;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class AuditStartedKafkaAdapter implements PublishAuditStartedEventPort {

    private final TransactionalOutbox outbox;

    @Override
    public void publish(final EventData eventData) {
        final PreziusAuditStartedEvent event =
                PreziusAuditStartedEventBuilder.create(eventData).build();
        outbox.sendMessage(event, PreziusAuditStartedEvent.TypeRef.DEFAULT_TOPIC);
    }
}
