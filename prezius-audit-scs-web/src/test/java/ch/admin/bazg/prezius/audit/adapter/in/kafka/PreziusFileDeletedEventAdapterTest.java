package ch.admin.bazg.prezius.audit.adapter.in.kafka;

import ch.admin.bazg.prezius.DocumentReference;
import ch.admin.bazg.prezius.FileDeletedReference;
import ch.admin.bazg.prezius.PreziusFileDeletedEvent;
import ch.admin.bazg.prezius.PreziusFileDeletedEventPayload;
import ch.admin.bazg.prezius.PreziusFileDeletedEventReferences;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.TrackFileDeletionUseCase;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PreziusFileDeletedEventAdapterTest {

    @Mock
    private TrackFileDeletionUseCase trackFileDeletionUseCase;

    @Spy
    private PreziusFileEventMapper mapper = new PreziusFileEventMapperImpl();

    @InjectMocks
    private PreziusFileDeletedEventAdapter adapterUnderTest;

    @Test
    void process_whenAuditProof_thenTracksDeletion() {
        final UUID auditCaseId = UUID.randomUUID();
        final UUID fileId = UUID.randomUUID();

        adapterUnderTest.process(newEvent(auditCaseId, fileId, "AUDIT_PROOF", false));

        verify(trackFileDeletionUseCase).process(
                new TrackFileDeletionUseCase.Input(auditCaseId, fileId, DocumentType.AUDIT_PROOF, false));
    }

    @Test
    void process_whenLastAuditReportFile_thenTracksDeletionWithLastFlag() {
        final UUID auditCaseId = UUID.randomUUID();
        final UUID fileId = UUID.randomUUID();

        adapterUnderTest.process(newEvent(auditCaseId, fileId, "AUDIT_REPORT", true));

        verify(trackFileDeletionUseCase).process(
                new TrackFileDeletionUseCase.Input(auditCaseId, fileId, DocumentType.AUDIT_REPORT, true));
    }

    @Test
    void process_whenUnknownDocumentType_thenIgnores() {
        adapterUnderTest.process(newEvent(UUID.randomUUID(), UUID.randomUUID(), "SOMETHING_NEW", true));

        verify(trackFileDeletionUseCase, never()).process(any());
    }

    private static PreziusFileDeletedEvent newEvent(
            final UUID auditCaseId, final UUID fileId, final String documentType, final boolean wasLastFileOfDocument) {
        final PreziusFileDeletedEvent event = new PreziusFileDeletedEvent();
        event.setPayload(PreziusFileDeletedEventPayload.newBuilder()
                .setCorrelationId(auditCaseId.toString())
                .setDocumentType(documentType)
                .setWasLastFileOfDocument(wasLastFileOfDocument)
                .build());
        event.setReferences(PreziusFileDeletedEventReferences.newBuilder()
                .setDocumentReference(DocumentReference.newBuilder().setDocumentId(UUID.randomUUID().toString()).build())
                .setFileDeletedReference(FileDeletedReference.newBuilder()
                        .setFileId(fileId.toString())
                        .setFileName("proof.pdf")
                        .build())
                .build());
        return event;
    }
}
