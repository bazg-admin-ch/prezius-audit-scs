package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AuditCaseDocumentReviewTest {

    @Test
    void newAuditCase_whenCreated_thenReportNotUploadedAndNoDocumentReview() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate();

        assertThat(auditCase.isReportUploaded()).isFalse();
        assertThat(auditCase.getDocumentReview()).isNull();
    }

    @Test
    void confirmAuditDate_whenNoDocumentReview_thenCreatesDocumentsRequiredReview() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate();

        final boolean documentReviewInitialized = auditCase.confirmAuditDate(LocalDate.now().plusDays(5));

        assertThat(documentReviewInitialized).isTrue();
        assertThat(auditCase.getDocumentReview().getStatus()).isEqualTo(DocumentReviewStatus.DOCUMENTS_REQUIRED);
        assertThat(auditCase.getDocumentReview().getUploadedFiles()).isEmpty();
    }

    @Test
    void confirmAuditDate_whenDocumentReviewExists_thenPreservesReview() {
        final AuditDocumentReview review = AuditDocumentReviewGenerator.generate(
                DocumentReviewStatus.DOCUMENTS_SUBMITTED,
                builder -> builder.uploadedFiles(List.of(uploadedFile(LocalDateTime.now()))));
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .status(AuditStatus.REVIEWING_DOCUMENTS)
                .auditOn(LocalDate.now().plusDays(3))
                .documentReview(review));

        final boolean documentReviewInitialized = auditCase.confirmAuditDate(LocalDate.now().plusDays(10));

        assertThat(documentReviewInitialized).isFalse();
        assertThat(auditCase.getDocumentReview()).isSameAs(review);
        assertThat(auditCase.getDocumentReview().getStatus()).isEqualTo(DocumentReviewStatus.DOCUMENTS_SUBMITTED);
        assertThat(auditCase.getDocumentReview().getUploadedFiles()).hasSize(1);
    }

    @Test
    void canStart_whenDocumentsRequired_thenFalse() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .auditOn(LocalDate.now().plusDays(3))
                .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_REQUIRED)));

        assertThat(auditCase.canStart()).isFalse();
    }

    @Test
    void markStarted_whenDocumentsSubmitted_thenCompletesDocumentReview() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .status(AuditStatus.REVIEWING_DOCUMENTS)
                .auditOn(LocalDate.now().plusDays(3))
                .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_SUBMITTED)));

        auditCase.markStarted();

        assertThat(auditCase.getStatus()).isEqualTo(AuditStatus.AUDIT_ONGOING);
        assertThat(auditCase.getDocumentReview().getStatus()).isEqualTo(DocumentReviewStatus.COMPLETE);
    }

    @Test
    void markClosed_whenAuditOngoing_thenCompletesDocumentReview() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .status(AuditStatus.AUDIT_ONGOING)
                .reportUploaded(true)
                .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_SUBMITTED)));

        auditCase.markClosed();

        assertThat(auditCase.getStatus()).isEqualTo(AuditStatus.CLOSED);
        assertThat(auditCase.getDocumentReview().getStatus()).isEqualTo(DocumentReviewStatus.COMPLETE);
    }

    @Test
    void canStart_whenNoDocumentReview_thenFalse() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .auditOn(LocalDate.now().plusDays(3)));

        assertThat(auditCase.canStart()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = DocumentReviewStatus.class, names = "DOCUMENTS_REQUIRED", mode = EnumSource.Mode.EXCLUDE)
    void canClose_whenReportUploadedAndReviewNotRequired_thenTrue(final DocumentReviewStatus status) {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .reportUploaded(true)
                .documentReview(AuditDocumentReviewGenerator.generate(status)));

        assertThat(auditCase.canClose()).isTrue();
    }

    @Test
    void canClose_whenDocumentsRequired_thenFalse() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .reportUploaded(true)
                .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_REQUIRED)));

        assertThat(auditCase.canClose()).isFalse();
    }

    @Test
    void canClose_whenReportNotUploaded_thenFalse() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.COMPLETE)));

        assertThat(auditCase.canClose()).isFalse();
    }

    @Test
    void canClose_whenNoDocumentReview_thenFalse() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder.reportUploaded(true));

        assertThat(auditCase.canClose()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = AuditStatus.class, names = {"REVIEWING_DOCUMENTS", "AUDIT_ONGOING"})
    void canRequestNewDocuments_whenReviewSubmittedInReviewPhase_thenTrue(final AuditStatus status) {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .status(status)
                .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_SUBMITTED)));

        assertThat(auditCase.canRequestNewDocuments()).isTrue();
    }

    @Test
    void canRequestNewDocuments_whenDocumentsRequired_thenFalse() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .status(AuditStatus.REVIEWING_DOCUMENTS)
                .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_REQUIRED)));

        assertThat(auditCase.canRequestNewDocuments()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = AuditStatus.class, names = {"PLANNING", "CLOSED", "CANCELED"})
    void canRequestNewDocuments_whenStatusOutsideReviewPhase_thenFalse(final AuditStatus status) {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .status(status)
                .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.COMPLETE)));

        assertThat(auditCase.canRequestNewDocuments()).isFalse();
    }

    @Test
    void canSubmitAuditDocuments_whenFileUploadedAfterLastRequest_thenTrue() {
        final ManualAuditCase auditCase = caseWithRequiredReview(
                ZonedDateTime.now(ZoneId.systemDefault()).minusHours(2),
                uploadedFile(LocalDateTime.now().minusHours(1)));

        assertThat(auditCase.canSubmitAuditDocuments()).isTrue();
    }

    @Test
    void canSubmitAuditDocuments_whenFirstRequestAndFileUploaded_thenTrue() {
        final ManualAuditCase auditCase = caseWithRequiredReview(null, uploadedFile(LocalDateTime.now()));

        assertThat(auditCase.canSubmitAuditDocuments()).isTrue();
    }

    @Test
    void canSubmitAuditDocuments_whenOnlyFilesUploadedBeforeLastRequest_thenFalse() {
        final ManualAuditCase auditCase = caseWithRequiredReview(
                ZonedDateTime.now(ZoneId.systemDefault()).minusHours(1),
                uploadedFile(LocalDateTime.now().minusHours(2)));

        assertThat(auditCase.canSubmitAuditDocuments()).isFalse();
    }

    @Test
    void canSubmitAuditDocuments_whenNoFilesUploaded_thenFalse() {
        final ManualAuditCase auditCase = caseWithRequiredReview(null);

        assertThat(auditCase.canSubmitAuditDocuments()).isFalse();
    }

    @Test
    void canSubmitAuditDocuments_whenReviewSubmitted_thenFalse() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .status(AuditStatus.REVIEWING_DOCUMENTS)
                .documentReview(AuditDocumentReviewGenerator.generate(
                        DocumentReviewStatus.DOCUMENTS_SUBMITTED,
                        reviewBuilder -> reviewBuilder.uploadedFiles(List.of(uploadedFile(LocalDateTime.now()))))));

        assertThat(auditCase.canSubmitAuditDocuments()).isFalse();
    }

    private static ManualAuditCase caseWithRequiredReview(
            final ZonedDateTime lastRequestedAt,
            final UploadedFile... files) {
        return ManualAuditCaseGenerator.generate(builder -> builder
                .status(AuditStatus.REVIEWING_DOCUMENTS)
                .documentReview(AuditDocumentReviewGenerator.generate(
                        DocumentReviewStatus.DOCUMENTS_REQUIRED,
                        reviewBuilder -> reviewBuilder
                                .lastRequestedAt(lastRequestedAt)
                                .uploadedFiles(List.of(files)))));
    }

    private static UploadedFile uploadedFile(final LocalDateTime uploadedAt) {
        return new UploadedFile(UUID.randomUUID(), "proof.pdf", uploadedAt);
    }
}
