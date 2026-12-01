package ch.admin.bazg.prezius.audit.adapter.out.kafka;

import ch.admin.bazg.prezius.event.application.PreziusAuditCaseCanceledEvent;
import ch.admin.bit.jeap.messaging.annotations.JeapMessageProducerContract;
import org.springframework.context.annotation.Configuration;

@JeapMessageProducerContract(PreziusAuditCaseCanceledEvent.TypeRef.class)
@Configuration
class AuditCaseCanceledKafkaProducerContractConfig {

    static final String SYSTEM_NAME = "PREZIUS";
    static final String SERVICE_NAME = "prezius-audit-scs";
}
