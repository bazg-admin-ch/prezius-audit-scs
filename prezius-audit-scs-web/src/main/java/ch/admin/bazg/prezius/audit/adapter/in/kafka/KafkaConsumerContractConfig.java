package ch.admin.bazg.prezius.audit.adapter.in.kafka;

import ch.admin.bazg.prezius.PreziusFileDeletedEvent;
import ch.admin.bazg.prezius.PreziusFileUploadedEvent;
import ch.admin.bazg.prezius.event.application.accepted.v1.PreziusApplicationAcceptedEvent;
import ch.admin.bazg.prezius.event.application.canceled.v1.PreziusApplicationCanceledEvent;
import ch.admin.bit.jeap.messaging.annotations.JeapMessageConsumerContracts;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerCreatedEvent;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerUpdatedEvent;
import org.springframework.context.annotation.Configuration;

@JeapMessageConsumerContracts({
        DatahubBusinesspartnerCreatedEvent.TypeRef.class,
        DatahubBusinesspartnerUpdatedEvent.TypeRef.class,
        PreziusApplicationAcceptedEvent.TypeRef.class,
        PreziusApplicationCanceledEvent.TypeRef.class,
        PreziusFileUploadedEvent.TypeRef.class,
        PreziusFileDeletedEvent.TypeRef.class
})
@Configuration
class KafkaConsumerContractConfig {
}
