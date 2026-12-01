package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AuditCaseTrackFilesTest {

    private static final LocalDateTime UPLOADED_AT = LocalDateTime.of(2026, 1, 2, 3, 4);

    @Test
    void trackAuditFileUploaded_whenAuditProof_thenAppendsUploadedFile() {
        final ManualAuditCase auditCase = caseWithReview(List.of());
        final UUID fileId = UUID.randomUUID();

        auditCase.trackAuditProofUploaded(fileId, "proof.pdf", UPLOADED_AT);

        assertThat(auditCase.getDocumentReview().getUploadedFiles())
                .singleElement()
                .satisfies(file -> {
                    assertThat(file.getFileId()).isEqualTo(fileId);
                    assertThat(file.getFileName()).isEqualTo("proof.pdf");
                    assertThat(file.getUploadedAt()).isEqualTo(UPLOADED_AT);
                });
        assertThat(auditCase.isReportUploaded()).isFalse();
    }

    @Test
    void trackAuditFileUploaded_whenAuditProofAlreadyTracked_thenDoesNotDuplicate() {
        final UUID fileId = UUID.randomUUID();
        final ManualAuditCase auditCase = caseWithReview(List.of(new UploadedFile(fileId, "proof.pdf", LocalDateTime.now())));

        auditCase.trackAuditProofUploaded(fileId, "proof.pdf", UPLOADED_AT);

        assertThat(auditCase.getDocumentReview().getUploadedFiles()).hasSize(1);
    }

    @Test
    void trackAuditFileUploaded_whenNoDocumentReview_thenCreatesReviewWithFile() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate();

        auditCase.trackAuditProofUploaded(UUID.randomUUID(), "proof.pdf", UPLOADED_AT);

        assertThat(auditCase.getDocumentReview().getStatus()).isEqualTo(DocumentReviewStatus.DOCUMENTS_REQUIRED);
        assertThat(auditCase.getDocumentReview().getUploadedFiles()).hasSize(1);
    }

    @Test
    void trackAuditFileUploaded_whenAuditReport_thenSetsReportUploaded() {
        final ManualAuditCase auditCase = caseWithReview(List.of());

        auditCase.trackAuditReportUploaded();

        assertThat(auditCase.isReportUploaded()).isTrue();
        assertThat(auditCase.getDocumentReview().getUploadedFiles()).isEmpty();
    }

    @Test
    void trackFileDeleted_whenAuditProof_thenRemovesOnlyMatchingFile() {
        final UUID fileId = UUID.randomUUID();
        final UploadedFile other = new UploadedFile(UUID.randomUUID(), "other.pdf", LocalDateTime.now());
        final ManualAuditCase auditCase = caseWithReview(List.of(
                new UploadedFile(fileId, "proof.pdf", LocalDateTime.now()), other));

        auditCase.trackAuditProofDeleted(fileId);

        assertThat(auditCase.getDocumentReview().getUploadedFiles()).containsExactly(other);
    }

    @Test
    void trackFileDeleted_whenAuditProofUnknownOrNoReview_thenIgnores() {
        final ManualAuditCase withReview = caseWithReview(List.of());
        final ManualAuditCase withoutReview = ManualAuditCaseGenerator.generate();

        withReview.trackAuditProofDeleted(UUID.randomUUID());
        withoutReview.trackAuditProofDeleted(UUID.randomUUID());

        assertThat(withReview.getDocumentReview().getUploadedFiles()).isEmpty();
        assertThat(withoutReview.getDocumentReview()).isNull();
    }

    @Test
    void trackAuditReportDeleted_thenResetsReportUploaded() {
        final ManualAuditCase auditCase = caseWithReport();

        auditCase.trackAuditReportDeleted();

        assertThat(auditCase.isReportUploaded()).isFalse();
    }

    private static ManualAuditCase caseWithReview(final List<UploadedFile> files) {
        final AuditDocumentReview review = AuditDocumentReviewGenerator.generate(
                DocumentReviewStatus.DOCUMENTS_REQUIRED, builder -> builder.uploadedFiles(new ArrayList<>(files)));
        return ManualAuditCaseGenerator.generate(builder -> builder.documentReview(review));
    }

    private static ManualAuditCase caseWithReport() {
        return ManualAuditCaseGenerator.generate(builder -> builder.reportUploaded(true));
    }
}
