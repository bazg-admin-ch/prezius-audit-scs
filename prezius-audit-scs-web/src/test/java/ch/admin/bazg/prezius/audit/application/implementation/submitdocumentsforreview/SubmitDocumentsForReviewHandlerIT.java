package ch.admin.bazg.prezius.audit.application.implementation.submitdocumentsforreview;

import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.SubmitDocumentsForReviewUseCase;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.audit.domain.exception.DocumentsCannotBeSubmittedException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReviewGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.UploadedFile;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class SubmitDocumentsForReviewHandlerIT extends ITBase {

    private final SubmitDocumentsForReviewHandler handler;
    private final AuditCaseRepository auditCaseRepository;
    private final BusinessPartnerRepository businessPartnerRepository;

    @Test
    void givenOwnedCaseWithNewUpload_whenSubmitting_thenPersistsDocumentsSubmitted() {
        final ManualAuditCase auditCase = saveCase(DocumentReviewStatus.DOCUMENTS_REQUIRED, LocalDateTime.now());

        handler.process(input(auditCase.getId(), auditCase.getBusinessPartner().getId()));

        assertThat(auditCaseRepository.findById(auditCase.getId()).orElseThrow().getDocumentReview().getStatus())
                .isEqualTo(DocumentReviewStatus.DOCUMENTS_SUBMITTED);
    }

    @Test
    void givenOnlyOlderFiles_whenSubmitting_thenThrowsAndKeepsStatus() {
        final ManualAuditCase auditCase = saveCase(DocumentReviewStatus.DOCUMENTS_REQUIRED, LocalDateTime.now().minusDays(1));

        assertThatThrownBy(() -> handler.process(input(auditCase.getId(), auditCase.getBusinessPartner().getId())))
                .isInstanceOf(DocumentsCannotBeSubmittedException.class);
        assertThat(auditCaseRepository.findById(auditCase.getId()).orElseThrow().getDocumentReview().getStatus())
                .isEqualTo(DocumentReviewStatus.DOCUMENTS_REQUIRED);
    }

    @Test
    void givenReviewAlreadySubmitted_whenSubmitting_thenThrows() {
        final ManualAuditCase auditCase = saveCase(DocumentReviewStatus.DOCUMENTS_SUBMITTED, LocalDateTime.now());

        assertThatThrownBy(() -> handler.process(input(auditCase.getId(), auditCase.getBusinessPartner().getId())))
                .isInstanceOf(DocumentsCannotBeSubmittedException.class);
    }

    @Test
    void givenOtherBusinessPartner_whenSubmitting_thenThrowsNotOwned() {
        final ManualAuditCase auditCase = saveCase(DocumentReviewStatus.DOCUMENTS_REQUIRED, LocalDateTime.now());

        assertThatThrownBy(() -> handler.process(input(auditCase.getId(), "other-business-partner")))
                .isInstanceOf(AuditCaseNotOwnedByBusinessPartnerException.class);
        assertThat(auditCaseRepository.findById(auditCase.getId()).orElseThrow().getDocumentReview().getStatus())
                .isEqualTo(DocumentReviewStatus.DOCUMENTS_REQUIRED);
    }

    @Test
    void givenUnknownAuditCase_whenSubmitting_thenThrowsNotFound() {
        assertThatThrownBy(() -> handler.process(input(UUID.randomUUID(), "business-partner")))
                .isInstanceOf(AuditCaseNotFoundException.class);
    }

    private static SubmitDocumentsForReviewUseCase.Input input(final UUID auditCaseId, final String businessPartnerId) {
        return new SubmitDocumentsForReviewUseCase.Input(auditCaseId, List.of(businessPartnerId));
    }

    private ManualAuditCase saveCase(final DocumentReviewStatus reviewStatus, final LocalDateTime uploadedAt) {
        final BusinessPartner partner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        return auditCaseRepository.save(ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(partner)
                .status(AuditStatus.REVIEWING_DOCUMENTS)
                .documentReview(AuditDocumentReviewGenerator.generate(reviewStatus, review -> review
                        .lastRequestedAt(ZonedDateTime.now().minusHours(1))
                        .uploadedFiles(new ArrayList<>(List.of(new UploadedFile(UUID.randomUUID(), "proof.pdf", uploadedAt))))))));
    }
}
