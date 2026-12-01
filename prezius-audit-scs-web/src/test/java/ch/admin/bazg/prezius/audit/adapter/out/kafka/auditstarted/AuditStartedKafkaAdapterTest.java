package ch.admin.bazg.prezius.audit.adapter.out.kafka.auditstarted;

import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditStartedEventPort.EventData;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.event.application.auditstarted.AuditStartedReference;
import ch.admin.bazg.prezius.event.application.auditstarted.PreziusAuditStartedEvent;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AuditStartedKafkaAdapterTest {

    private static final UUID AUDIT_CASE_ID = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID APPLICATION_ID = UUID.fromString("22222222-2222-4222-8222-222222222222");

    private final TransactionalOutbox outbox = mock(TransactionalOutbox.class);
    private final AuditStartedKafkaAdapter adapter = new AuditStartedKafkaAdapter(outbox);

    @Test
    void givenManualAuditCase_whenPublishing_thenSendsEventToRegisteredTopic() {
        adapter.publish(new EventData(
                AuditOrigin.MANUAL,
                AUDIT_CASE_ID,
                "audit-business-id",
                "bp-1",
                null,
                null));

        final PreziusAuditStartedEvent event = capturePublishedEvent();
        assertThat(event.getType().getName().toString()).isEqualTo("PreziusAuditStartedEvent");
        assertThat(event.getReferences().getAuditStartedReference().getType().toString())
                .isEqualTo("MANUAL");
    }

    @Test
    void givenApplicationAuditCase_whenPublishing_thenEventContainsApplicationReferences() {
        adapter.publish(new EventData(
                AuditOrigin.APPLICATION,
                AUDIT_CASE_ID,
                "audit-business-id",
                "bp-1",
                APPLICATION_ID,
                "application-business-id"));

        final AuditStartedReference reference =
                capturePublishedEvent().getReferences().getAuditStartedReference();
        assertThat(reference.getType().toString()).isEqualTo("APPLICATION");
        assertThat(reference.getApplicationId().toString()).isEqualTo(APPLICATION_ID.toString());
        assertThat(reference.getApplicationBusinessId().toString()).isEqualTo("application-business-id");
    }

    private PreziusAuditStartedEvent capturePublishedEvent() {
        final ArgumentCaptor<PreziusAuditStartedEvent> eventCaptor =
                ArgumentCaptor.forClass(PreziusAuditStartedEvent.class);
        verify(outbox).sendMessage(eventCaptor.capture(),
                eq(PreziusAuditStartedEvent.TypeRef.DEFAULT_TOPIC));
        return eventCaptor.getValue();
    }
}
