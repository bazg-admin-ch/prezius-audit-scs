package ch.admin.bazg.prezius.audit.adapter.out.kafka;

import ch.admin.bazg.prezius.audit.application.ports.out.message.PublishAuditCaseCanceledEventPort;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseCanceledEvent;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class AuditCaseCanceledKafkaAdapter implements PublishAuditCaseCanceledEventPort {

    private final TransactionalOutbox outbox;

    @Override
    public void publishAuditCaseCanceledEvent(final AuditCase auditCase) {
        final PreziusAuditCaseCanceledEvent event = PreziusAuditCaseCanceledEventBuilder
                .create()
                .idempotenceId(auditCase.getId().toString())
                .auditCase(auditCase)
                .build();
        outbox.sendMessage(event, PreziusAuditCaseCanceledEvent.TypeRef.DEFAULT_TOPIC);
    }
}
