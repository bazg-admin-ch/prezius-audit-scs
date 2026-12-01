package ch.admin.bazg.prezius.audit.adapter.out.kafka.auditstarted;

import ch.admin.bazg.prezius.event.application.auditstarted.PreziusAuditStartedEvent;
import ch.admin.bit.jeap.messaging.annotations.JeapMessageProducerContract;
import org.springframework.context.annotation.Configuration;

@JeapMessageProducerContract(PreziusAuditStartedEvent.TypeRef.class)
@Configuration
class AuditStartedKafkaProducerContractConfig {
}
