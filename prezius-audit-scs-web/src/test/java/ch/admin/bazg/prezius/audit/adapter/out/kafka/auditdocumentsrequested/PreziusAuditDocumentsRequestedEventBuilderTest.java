package ch.admin.bazg.prezius.audit.adapter.out.kafka.auditdocumentsrequested;

import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditDocumentsRequestedEventPort.EventData;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.event.registration.auditdocumentsrequested.PreziusAuditDocumentsRequestedEvent;
import ch.admin.bazg.prezius.event.registration.auditdocumentsrequested.RejectedDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PreziusAuditDocumentsRequestedEventBuilderTest {

    private static final UUID AUDIT_CASE_ID = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final ZonedDateTime REQUESTED_AT = ZonedDateTime.of(2026, 10, 20, 7, 25, 28, 123_000_000, ZoneId.of("Europe/Zurich"));

    @Test
    void givenManualAuditCase_whenBuild_thenMapsReferencesAndIdentity() {
        final PreziusAuditDocumentsRequestedEvent event =
                PreziusAuditDocumentsRequestedEventBuilder.create(eventData()).build();

        assertThat(UUID.fromString(event.getIdentity().getIdempotenceId())).isNotNull();
        assertThat(event.getReferences().getAuditCaseReference().getType()).isEqualTo("MANUAL");
        assertThat(event.getReferences().getAuditCaseReference().getAuditCaseId()).isEqualTo(AUDIT_CASE_ID.toString());
        assertThat(event.getReferences().getAuditCaseReference().getAuditCaseBusinessId()).isEqualTo("AUD-2026-0001");
        assertThat(event.getReferences().getBusinessPartnerReference().getBusinessPartnerId()).isEqualTo("bp-1");
    }

    @Test
    void givenFlaggedFileNames_whenBuild_thenPayloadContainsAuditProofRejectedDocument() {
        final PreziusAuditDocumentsRequestedEvent event =
                PreziusAuditDocumentsRequestedEventBuilder.create(eventData()).build();

        assertThat(event.getPayload().getRejectedDocuments()).hasSize(1);
        final RejectedDocument rejectedDocument = event.getPayload().getRejectedDocuments().getFirst();
        assertThat(rejectedDocument.getDocumentType()).isEqualTo("AUDIT_PROOF");
        assertThat(rejectedDocument.getFileNames()).containsExactly("a.pdf", "b.pdf");
    }

    @Test
    void givenApplicationOrigin_whenBuild_thenUsesOriginAsReferenceType() {
        final PreziusAuditDocumentsRequestedEvent event = PreziusAuditDocumentsRequestedEventBuilder
                .create(new EventData(AuditOrigin.APPLICATION, AUDIT_CASE_ID, "AUD-2026-0001", "bp-1",
                        REQUESTED_AT, List.of("a.pdf")))
                .build();

        assertThat(event.getReferences().getAuditCaseReference().getType()).isEqualTo("APPLICATION");
    }

    @ParameterizedTest
    @MethodSource("eventDataWithMissingRequiredField")
    void givenMissingRequiredField_whenBuild_thenThrowsException(final EventData incompleteEventData) {
        assertThatThrownBy(() -> PreziusAuditDocumentsRequestedEventBuilder.create(incompleteEventData).build())
                .isInstanceOf(RuntimeException.class);
    }

    private static Stream<EventData> eventDataWithMissingRequiredField() {
        return Stream.of(
                withData(data -> new EventData(null, data.auditCaseId(), data.auditCaseBusinessId(),
                        data.businessPartnerId(), data.requestedAt(), data.flaggedFileNames())),
                withData(data -> new EventData(data.auditOrigin(), null, data.auditCaseBusinessId(),
                        data.businessPartnerId(), data.requestedAt(), data.flaggedFileNames())),
                withData(data -> new EventData(data.auditOrigin(), data.auditCaseId(), null,
                        data.businessPartnerId(), data.requestedAt(), data.flaggedFileNames())),
                withData(data -> new EventData(data.auditOrigin(), data.auditCaseId(), data.auditCaseBusinessId(),
                        null, data.requestedAt(), data.flaggedFileNames())),
                withData(data -> new EventData(data.auditOrigin(), data.auditCaseId(), data.auditCaseBusinessId(),
                        data.businessPartnerId(), data.requestedAt(), null)));
    }

    private static EventData withData(final UnaryOperator<EventData> modifier) {
        return modifier.apply(eventData());
    }

    private static EventData eventData() {
        return new EventData(AuditOrigin.MANUAL, AUDIT_CASE_ID, "AUD-2026-0001", "bp-1", REQUESTED_AT,
                List.of("a.pdf", "b.pdf"));
    }
}
