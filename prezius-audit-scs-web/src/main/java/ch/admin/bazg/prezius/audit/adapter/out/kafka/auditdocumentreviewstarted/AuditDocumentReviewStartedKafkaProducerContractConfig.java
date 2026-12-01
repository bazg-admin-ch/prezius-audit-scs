package ch.admin.bazg.prezius.audit.adapter.out.kafka.auditdocumentreviewstarted;

import ch.admin.bazg.prezius.event.application.documentreview.PreziusAuditDocumentReviewStartedEvent;
import ch.admin.bit.jeap.messaging.annotations.JeapMessageProducerContract;
import org.springframework.context.annotation.Configuration;

@JeapMessageProducerContract(PreziusAuditDocumentReviewStartedEvent.TypeRef.class)
@Configuration
class AuditDocumentReviewStartedKafkaProducerContractConfig {
}
