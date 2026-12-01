package ch.admin.bazg.prezius.audit.adapter.in.kafka;

import ch.admin.bazg.prezius.audit.common.event.DatahubBusinessPartnerCreatedEventGenerator;
import ch.admin.bazg.prezius.audit.common.event.DatahubBusinessPartnerUpdatedEventGenerator;
import ch.admin.bazg.prezius.PreziusFileDeletedEvent;
import ch.admin.bazg.prezius.PreziusFileUploadedEvent;
import ch.admin.bazg.prezius.common.kafka.consumer.PreziusMessageConsumer;
import ch.admin.bazg.prezius.event.application.accepted.v1.PreziusApplicationAcceptedEvent;
import ch.admin.bazg.prezius.event.application.canceled.v1.PreziusApplicationCanceledEvent;
import ch.admin.bit.jeap.messaging.avro.AvroMessage;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerCreatedEvent;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerUpdatedEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.support.Acknowledgment;

import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

@SuppressWarnings("unchecked")
@ExtendWith(MockitoExtension.class)
class KafkaEventConsumerTest {

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @InjectMocks
    private KafkaEventConsumer consumerUnderTest;

    @Mock
    private DatahubBusinessPartnerCreatedEventAdapter datahubBusinessPartnerCreatedEventAdapter;

    @Mock
    private DatahubBusinessPartnerUpdatedEventAdapter datahubBusinessPartnerUpdatedEventAdapter;

    @Mock
    private PreziusApplicationAcceptedEventAdapter preziusApplicationAcceptedEventAdapter;

    @Mock
    private PreziusApplicationCanceledEventAdapter preziusApplicationCanceledEventAdapter;

    @Mock
    private PreziusFileUploadedEventAdapter preziusFileUploadedEventAdapter;

    @Mock
    private PreziusFileDeletedEventAdapter preziusFileDeletedEventAdapter;

    @Mock
    private PreziusMessageConsumer messageConsumer;

    @Mock
    private Acknowledgment acknowledgment;

    @Test
    void givenCreatedEvent_whenConsume_thenRouteToCreatedAdapter() {
        final DatahubBusinesspartnerCreatedEvent event = new DatahubBusinessPartnerCreatedEventGenerator().generate("1000131412");

        consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(messageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(datahubBusinessPartnerCreatedEventAdapter).process(event);
    }

    @Test
    void givenUpdatedEvent_whenConsume_thenRouteToUpdatedAdapter() {
        final DatahubBusinesspartnerUpdatedEvent event = new DatahubBusinessPartnerUpdatedEventGenerator().generate("1000131417");

        consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(messageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(datahubBusinessPartnerUpdatedEventAdapter).process(event);
    }

    @Test
    void givenApplicationAcceptedEvent_whenConsume_thenRouteToApplicationAcceptedAdapter() {
        final PreziusApplicationAcceptedEvent event = new PreziusApplicationAcceptedEvent();

        consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(messageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(preziusApplicationAcceptedEventAdapter).process(event);
    }

    @Test
    void givenApplicationCanceledEvent_whenConsume_thenRouteToApplicationCanceledAdapter() {
        final PreziusApplicationCanceledEvent event = new PreziusApplicationCanceledEvent();

        consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(messageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(preziusApplicationCanceledEventAdapter).process(event);
    }

    @Test
    void givenFileUploadedEvent_whenConsume_thenRouteToFileUploadedAdapter() {
        final PreziusFileUploadedEvent event = new PreziusFileUploadedEvent();

        consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(messageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(preziusFileUploadedEventAdapter).process(event);
    }

    @Test
    void givenFileDeletedEvent_whenConsume_thenRouteToFileDeletedAdapter() {
        final PreziusFileDeletedEvent event = new PreziusFileDeletedEvent();

        consumerUnderTest.consume(event, acknowledgment);

        final ArgumentCaptor<Consumer<AvroMessage>> argumentCaptor = ArgumentCaptor.forClass(Consumer.class);
        verify(messageConsumer).consumeWithErrorHandling(argumentCaptor.capture(), any(), any());
        argumentCaptor.getValue().accept(event);
        verify(preziusFileDeletedEventAdapter).process(event);
    }
}
