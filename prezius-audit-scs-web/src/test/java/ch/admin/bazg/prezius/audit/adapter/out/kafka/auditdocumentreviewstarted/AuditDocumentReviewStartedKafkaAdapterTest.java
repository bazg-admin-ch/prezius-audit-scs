package ch.admin.bazg.prezius.audit.adapter.out.kafka.auditdocumentreviewstarted;

import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditDocumentReviewStartedEventPort.EventData;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.event.application.documentreview.AuditDocumentReviewStartedReference;
import ch.admin.bazg.prezius.event.application.documentreview.PreziusAuditDocumentReviewStartedEvent;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AuditDocumentReviewStartedKafkaAdapterTest {

    private static final UUID AUDIT_CASE_ID = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID APPLICATION_ID = UUID.fromString("22222222-2222-4222-8222-222222222222");

    private final TransactionalOutbox outbox = mock(TransactionalOutbox.class);
    private final AuditDocumentReviewStartedKafkaAdapter adapter = new AuditDocumentReviewStartedKafkaAdapter(outbox);

    @Test
    void givenManualAuditCase_whenPublishing_thenSendsEventToRegisteredTopic() {
        adapter.publish(new EventData(
                AuditOrigin.MANUAL,
                AUDIT_CASE_ID,
                "audit-business-id",
                "bp-1",
                null,
                null));

        final PreziusAuditDocumentReviewStartedEvent event = capturePublishedEvent();
        assertThat(event.getType().getName().toString()).isEqualTo("PreziusAuditDocumentReviewStartedEvent");
        assertThat(event.getReferences().getAuditDocumentReviewStartedReference().getType().toString())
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

        final AuditDocumentReviewStartedReference reference =
                capturePublishedEvent().getReferences().getAuditDocumentReviewStartedReference();
        assertThat(reference.getType().toString()).isEqualTo("APPLICATION");
        assertThat(reference.getApplicationId().toString()).isEqualTo(APPLICATION_ID.toString());
        assertThat(reference.getApplicationBusinessId().toString()).isEqualTo("application-business-id");
    }

    private PreziusAuditDocumentReviewStartedEvent capturePublishedEvent() {
        final ArgumentCaptor<PreziusAuditDocumentReviewStartedEvent> eventCaptor =
                ArgumentCaptor.forClass(PreziusAuditDocumentReviewStartedEvent.class);
        verify(outbox).sendMessage(eventCaptor.capture(),
                eq(PreziusAuditDocumentReviewStartedEvent.TypeRef.DEFAULT_TOPIC));
        return eventCaptor.getValue();
    }
}
