package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.exception.DocumentsCannotBeSubmittedException;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuditCaseSubmitDocumentsTest {

    @ParameterizedTest
    @EnumSource(value = AuditStatus.class, names = {"REVIEWING_DOCUMENTS", "AUDIT_ONGOING"})
    void givenFileUploadedAfterRequest_whenSubmitting_thenReviewBecomesDocumentsSubmitted(final AuditStatus status) {
        final ManualAuditCase auditCase = caseWith(
                status, DocumentReviewStatus.DOCUMENTS_REQUIRED, ZonedDateTime.now().minusHours(1), LocalDateTime.now());
        final LocalDateTime modifiedBefore = LocalDateTime.now().minusSeconds(1);

        auditCase.submitAuditDocuments();

        assertThat(auditCase.getDocumentReview().getStatus()).isEqualTo(DocumentReviewStatus.DOCUMENTS_SUBMITTED);
        assertThat(auditCase.getModifiedAt()).isAfter(modifiedBefore);
        assertThat(auditCase.getStatus()).isEqualTo(status);
    }

    @Test
    void givenAllFilesUploadedBeforeLastRequest_whenSubmitting_thenThrowsAndKeepsStatus() {
        final ManualAuditCase auditCase = caseWith(
                AuditStatus.REVIEWING_DOCUMENTS,
                DocumentReviewStatus.DOCUMENTS_REQUIRED,
                ZonedDateTime.now(),
                LocalDateTime.now().minusHours(1));

        assertThatThrownBy(auditCase::submitAuditDocuments).isInstanceOf(DocumentsCannotBeSubmittedException.class);
        assertThat(auditCase.getDocumentReview().getStatus()).isEqualTo(DocumentReviewStatus.DOCUMENTS_REQUIRED);
    }

    @ParameterizedTest
    @EnumSource(value = DocumentReviewStatus.class, names = "DOCUMENTS_REQUIRED", mode = EnumSource.Mode.EXCLUDE)
    void givenReviewNotDocumentsRequired_whenSubmitting_thenThrows(final DocumentReviewStatus reviewStatus) {
        final ManualAuditCase auditCase = caseWith(
                AuditStatus.REVIEWING_DOCUMENTS, reviewStatus, ZonedDateTime.now().minusHours(1), LocalDateTime.now());

        assertThatThrownBy(auditCase::submitAuditDocuments).isInstanceOf(DocumentsCannotBeSubmittedException.class);
    }

    private static ManualAuditCase caseWith(
            final AuditStatus status,
            final DocumentReviewStatus reviewStatus,
            final ZonedDateTime lastRequestedAt,
            final LocalDateTime uploadedAt) {
        return ManualAuditCaseGenerator.generate(builder -> builder
                .status(status)
                .documentReview(AuditDocumentReviewGenerator.generate(reviewStatus, review -> review
                        .lastRequestedAt(lastRequestedAt)
                        .uploadedFiles(new ArrayList<>(List.of(new UploadedFile(UUID.randomUUID(), "proof.pdf", uploadedAt)))))));
    }
}
