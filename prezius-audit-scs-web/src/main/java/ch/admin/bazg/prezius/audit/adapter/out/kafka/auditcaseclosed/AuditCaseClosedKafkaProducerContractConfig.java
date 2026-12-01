package ch.admin.bazg.prezius.audit.adapter.out.kafka.auditcaseclosed;

import ch.admin.bazg.prezius.event.application.PreziusAuditCaseClosedEvent;
import ch.admin.bit.jeap.messaging.annotations.JeapMessageProducerContract;
import org.springframework.context.annotation.Configuration;

@JeapMessageProducerContract(PreziusAuditCaseClosedEvent.TypeRef.class)
@Configuration
class AuditCaseClosedKafkaProducerContractConfig {
}
