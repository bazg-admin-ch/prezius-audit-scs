package ch.admin.bazg.prezius.audit.adapter.in.kafka;

import ch.admin.bazg.prezius.DocumentReference;
import ch.admin.bazg.prezius.FileUploadedReference;
import ch.admin.bazg.prezius.PreziusFileUploadedEvent;
import ch.admin.bazg.prezius.PreziusFileUploadedEventPayload;
import ch.admin.bazg.prezius.PreziusFileUploadedEventReferences;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.TrackFileUploadUseCase;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventIdentity;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PreziusFileUploadedEventAdapterTest {

    private static final Instant CREATED = Instant.parse("2026-01-02T03:04:05Z");
    private static final LocalDateTime UPLOADED_AT = LocalDateTime.ofInstant(CREATED, ZoneId.systemDefault());

    @Mock
    private TrackFileUploadUseCase trackFileUploadUseCase;

    @Spy
    private PreziusFileEventMapper mapper = new PreziusFileEventMapperImpl();

    @InjectMocks
    private PreziusFileUploadedEventAdapter adapterUnderTest;

    @Test
    void process_whenAuditProof_thenTracksUpload() {
        final UUID auditCaseId = UUID.randomUUID();
        final UUID fileId = UUID.randomUUID();

        adapterUnderTest.process(newEvent(auditCaseId, fileId, "AUDIT_PROOF"));

        verify(trackFileUploadUseCase).process(
                new TrackFileUploadUseCase.Input(auditCaseId, fileId, "proof.pdf", DocumentType.AUDIT_PROOF, UPLOADED_AT));
    }

    @Test
    void process_whenAuditReport_thenTracksUpload() {
        final UUID auditCaseId = UUID.randomUUID();
        final UUID fileId = UUID.randomUUID();

        adapterUnderTest.process(newEvent(auditCaseId, fileId, "AUDIT_REPORT"));

        verify(trackFileUploadUseCase).process(
                new TrackFileUploadUseCase.Input(auditCaseId, fileId, "proof.pdf", DocumentType.AUDIT_REPORT, UPLOADED_AT));
    }

    @Test
    void process_whenUnknownDocumentType_thenIgnores() {
        adapterUnderTest.process(newEvent(UUID.randomUUID(), UUID.randomUUID(), "SOMETHING_NEW"));

        verify(trackFileUploadUseCase, never()).process(any());
    }

    private static PreziusFileUploadedEvent newEvent(final UUID auditCaseId, final UUID fileId, final String documentType) {
        final PreziusFileUploadedEvent event = new PreziusFileUploadedEvent();
        event.setIdentity(AvroDomainEventIdentity.newBuilder()
                .setEventId("1").setIdempotenceId("1").setCreated(CREATED).build());
        event.setPayload(PreziusFileUploadedEventPayload.newBuilder()
                .setCorrelationId(auditCaseId.toString())
                .setDocumentType(documentType)
                .setDocumentSource("AUDIT_CASE")
                .build());
        event.setReferences(PreziusFileUploadedEventReferences.newBuilder()
                .setDocumentReference(DocumentReference.newBuilder().setDocumentId(UUID.randomUUID().toString()).build())
                .setFileUploadedReference(FileUploadedReference.newBuilder()
                        .setFileId(fileId.toString())
                        .setFileName("proof.pdf")
                        .build())
                .build());
        return event;
    }
}
