package ch.admin.bazg.prezius.audit.adapter.out.kafka.auditdocumentsrequested;

import ch.admin.bazg.prezius.event.registration.auditdocumentsrequested.PreziusAuditDocumentsRequestedEvent;
import ch.admin.bit.jeap.messaging.annotations.JeapMessageProducerContract;
import org.springframework.context.annotation.Configuration;

@JeapMessageProducerContract(PreziusAuditDocumentsRequestedEvent.TypeRef.class)
@Configuration
class AuditDocumentsRequestedKafkaProducerContractConfig {
}
