package ch.admin.bazg.prezius.audit.adapter.in.kafka;

import ch.admin.bazg.prezius.PreziusFileDeletedEvent;
import ch.admin.bazg.prezius.PreziusFileUploadedEvent;
import ch.admin.bazg.prezius.common.kafka.consumer.PreziusMessageConsumer;
import ch.admin.bazg.prezius.event.application.accepted.v1.PreziusApplicationAcceptedEvent;
import ch.admin.bazg.prezius.event.application.canceled.v1.PreziusApplicationCanceledEvent;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerCreatedEvent;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerUpdatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
@RequiredArgsConstructor
class KafkaEventConsumer {

    private final DatahubBusinessPartnerCreatedEventAdapter datahubBusinesspartnerCreatedEventAdapter;
    private final DatahubBusinessPartnerUpdatedEventAdapter datahubBusinesspartnerUpdatedEventAdapter;
    private final PreziusApplicationAcceptedEventAdapter preziusApplicationAcceptedEventAdapter;
    private final PreziusApplicationCanceledEventAdapter preziusApplicationCanceledEventAdapter;
    private final PreziusFileUploadedEventAdapter preziusFileUploadedEventAdapter;
    private final PreziusFileDeletedEventAdapter preziusFileDeletedEventAdapter;
    private final PreziusMessageConsumer messageConsumer;

    @KafkaListener(topics = DatahubBusinesspartnerCreatedEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final DatahubBusinesspartnerCreatedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(
                ignored -> datahubBusinesspartnerCreatedEventAdapter.process(event),
                event,
                ack);
    }

    @KafkaListener(topics = DatahubBusinesspartnerUpdatedEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final DatahubBusinesspartnerUpdatedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(
                ignored -> datahubBusinesspartnerUpdatedEventAdapter.process(event),
                event,
                ack);
    }

    @KafkaListener(topics = PreziusApplicationAcceptedEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PreziusApplicationAcceptedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(
                ignored -> preziusApplicationAcceptedEventAdapter.process(event),
                event,
                ack);
    }

    @KafkaListener(topics = PreziusApplicationCanceledEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PreziusApplicationCanceledEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(
                ignored -> preziusApplicationCanceledEventAdapter.process(event),
                event,
                ack);
    }

    @KafkaListener(topics = PreziusFileUploadedEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PreziusFileUploadedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(
                ignored -> preziusFileUploadedEventAdapter.process(event),
                event,
                ack);
    }

    @KafkaListener(topics = PreziusFileDeletedEvent.TypeRef.DEFAULT_TOPIC)
    public void consume(final PreziusFileDeletedEvent event, final Acknowledgment ack) {
        messageConsumer.consumeWithErrorHandling(
                ignored -> preziusFileDeletedEventAdapter.process(event),
                event,
                ack);
    }
}
