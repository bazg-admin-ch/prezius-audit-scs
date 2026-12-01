package ch.admin.bazg.prezius.audit.adapter.out.kafka.notification;

import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommand;
import ch.admin.bit.jeap.messaging.annotations.JeapMessageProducerContract;
import org.springframework.context.annotation.Configuration;

@JeapMessageProducerContract(NotificationCreateNotificationCommand.TypeRef.class)
@Configuration
class KafkaProducerContractConfig {
}
