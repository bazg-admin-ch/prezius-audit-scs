package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.exception.DocumentsCannotBeRequestedException;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuditCaseRequestDocumentsTest {

    @ParameterizedTest
    @EnumSource(value = AuditStatus.class, names = {"REVIEWING_DOCUMENTS", "AUDIT_ONGOING"})
    void givenSubmittedDocuments_whenRequestingDocuments_thenMarksDocumentsRequiredAndStoresRequest(
            final AuditStatus status) {
        final ManualAuditCase auditCase = caseWithReview(status, DocumentReviewStatus.DOCUMENTS_SUBMITTED);
        final ZonedDateTime before = ZonedDateTime.now();
        final LocalDateTime modifiedBefore = LocalDateTime.now().minusSeconds(1);

        auditCase.requestDocuments(List.of("a.pdf", "b.pdf"), "Please resend");

        final AuditDocumentReview review = auditCase.getDocumentReview();
        assertThat(review.getStatus()).isEqualTo(DocumentReviewStatus.DOCUMENTS_REQUIRED);
        assertThat(review.getLastRequestRemark()).isEqualTo("Please resend");
        assertThat(review.getFlaggedFileNames()).containsExactly("a.pdf", "b.pdf");
        assertThat(review.getLastRequestedAt()).isAfterOrEqualTo(before);
        assertThat(auditCase.getModifiedAt()).isAfter(modifiedBefore);
        assertThat(auditCase.getStatus()).isEqualTo(status);
    }

    @Test
    void givenPreviousRequest_whenRequestingDocumentsAgain_thenReplacesFlaggedFileNamesAndRemark() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .status(AuditStatus.REVIEWING_DOCUMENTS)
                .documentReview(AuditDocumentReviewGenerator.generate(
                        DocumentReviewStatus.DOCUMENTS_SUBMITTED,
                        reviewBuilder -> reviewBuilder
                                .lastRequestRemark("old remark")
                                .lastRequestedAt(ZonedDateTime.now().minusDays(2))
                                .flaggedFileNames(new ArrayList<>(List.of("old.pdf"))))));
        final ZonedDateTime previousRequestedAt = auditCase.getDocumentReview().getLastRequestedAt();

        auditCase.requestDocuments(List.of("new.pdf"), "new remark");

        assertThat(auditCase.getDocumentReview().getFlaggedFileNames()).containsExactly("new.pdf");
        assertThat(auditCase.getDocumentReview().getLastRequestRemark()).isEqualTo("new remark");
        assertThat(auditCase.getDocumentReview().getLastRequestedAt()).isAfter(previousRequestedAt);
    }

    @Test
    void givenDocumentsAlreadyRequired_whenRequestingDocuments_thenThrowsAndKeepsReview() {
        final ManualAuditCase auditCase = caseWithReview(
                AuditStatus.REVIEWING_DOCUMENTS, DocumentReviewStatus.DOCUMENTS_REQUIRED);

        assertThatThrownBy(() -> auditCase.requestDocuments(List.of("a.pdf"), "remark"))
                .isInstanceOf(DocumentsCannotBeRequestedException.class);
        assertThat(auditCase.getDocumentReview().getFlaggedFileNames()).isEmpty();
        assertThat(auditCase.getDocumentReview().getLastRequestedAt()).isNull();
    }

    @ParameterizedTest
    @EnumSource(value = AuditStatus.class, names = {"PLANNING", "CLOSED", "CANCELED"})
    void givenStatusOutsideReviewPhase_whenRequestingDocuments_thenThrows(final AuditStatus status) {
        final ManualAuditCase auditCase = caseWithReview(status, DocumentReviewStatus.DOCUMENTS_SUBMITTED);

        assertThatThrownBy(() -> auditCase.requestDocuments(List.of("a.pdf"), "remark"))
                .isInstanceOf(DocumentsCannotBeRequestedException.class);
        assertThat(auditCase.getDocumentReview().getStatus()).isEqualTo(DocumentReviewStatus.DOCUMENTS_SUBMITTED);
    }

    @Test
    void givenNoDocumentReview_whenRequestingDocuments_thenThrows() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .status(AuditStatus.REVIEWING_DOCUMENTS));

        assertThatThrownBy(() -> auditCase.requestDocuments(List.of("a.pdf"), "remark"))
                .isInstanceOf(DocumentsCannotBeRequestedException.class);
    }

    private static ManualAuditCase caseWithReview(final AuditStatus status, final DocumentReviewStatus reviewStatus) {
        return ManualAuditCaseGenerator.generate(builder -> builder
                .status(status)
                .documentReview(AuditDocumentReviewGenerator.generate(reviewStatus)));
    }
}
