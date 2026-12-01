package ch.admin.bazg.prezius.audit.application.implementation.trackfiledeletion;

import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.TrackFileDeletionUseCase;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReviewGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.UploadedFile;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class TrackFileDeletionHandlerIT extends ITBase {

    private final TrackFileDeletionHandler handler;
    private final AuditCaseRepository auditCaseRepository;
    private final BusinessPartnerRepository businessPartnerRepository;

    @Test
    void whenAuditProofDeleted_thenRemovesOnlyThatFile() {
        final UUID deletedFileId = UUID.randomUUID();
        final UUID keptFileId = UUID.randomUUID();
        final ManualAuditCase auditCase = saveCase(false, List.of(
                new UploadedFile(deletedFileId, "a.pdf", LocalDateTime.now()),
                new UploadedFile(keptFileId, "b.pdf", LocalDateTime.now())));

        handler.process(new TrackFileDeletionUseCase.Input(auditCase.getId(), deletedFileId, DocumentType.AUDIT_PROOF, false));

        assertThat(auditCaseRepository.findById(auditCase.getId()).orElseThrow().getDocumentReview().getUploadedFiles())
                .extracting(UploadedFile::getFileId)
                .containsExactly(keptFileId);
    }

    @Test
    void whenLastAuditReportFileDeleted_thenResetsReportUploaded() {
        final ManualAuditCase auditCase = saveCase(true, List.of());

        handler.process(new TrackFileDeletionUseCase.Input(auditCase.getId(), UUID.randomUUID(), DocumentType.AUDIT_REPORT, true));

        assertThat(auditCaseRepository.findById(auditCase.getId()).orElseThrow().isReportUploaded()).isFalse();
    }

    @Test
    void whenAuditReportFileDeletedButNotLast_thenKeepsReportUploaded() {
        final ManualAuditCase auditCase = saveCase(true, List.of());

        handler.process(new TrackFileDeletionUseCase.Input(auditCase.getId(), UUID.randomUUID(), DocumentType.AUDIT_REPORT, false));

        assertThat(auditCaseRepository.findById(auditCase.getId()).orElseThrow().isReportUploaded()).isTrue();
    }

    @Test
    void whenAuditCaseDoesNotExist_thenThrowsAuditCaseNotFoundException() {
        final TrackFileDeletionUseCase.Input input =
                new TrackFileDeletionUseCase.Input(UUID.randomUUID(), UUID.randomUUID(), DocumentType.AUDIT_PROOF, false);

        assertThatThrownBy(() -> handler.process(input)).isInstanceOf(AuditCaseNotFoundException.class);
    }

    @Test
    void whenOtherDocumentTypeAndAuditCaseDoesNotExist_thenIgnoresSilently() {
        assertThatCode(() -> handler.process(new TrackFileDeletionUseCase.Input(
                UUID.randomUUID(), UUID.randomUUID(), DocumentType.INVOICE, true))).doesNotThrowAnyException();
    }

    private ManualAuditCase saveCase(final boolean reportUploaded, final List<UploadedFile> files) {
        final var partner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        return auditCaseRepository.save(ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(partner)
                .reportUploaded(reportUploaded)
                .documentReview(AuditDocumentReviewGenerator.generate(
                        DocumentReviewStatus.DOCUMENTS_REQUIRED, review -> review.uploadedFiles(new ArrayList<>(files))))));
    }
}
