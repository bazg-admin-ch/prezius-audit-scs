package ch.admin.bazg.prezius.audit.application.implementation.trackfileupload;

import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.TrackFileUploadUseCase;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class TrackFileUploadHandlerIT extends ITBase {

    private final TrackFileUploadHandler handler;
    private final AuditCaseRepository auditCaseRepository;
    private final BusinessPartnerRepository businessPartnerRepository;

    @Test
    void whenAuditProofUploaded_thenPersistsUploadedFile() {
        final ManualAuditCase auditCase = saveCase();
        final UUID fileId = UUID.randomUUID();

        handler.process(new TrackFileUploadUseCase.Input(auditCase.getId(), fileId, "proof.pdf", DocumentType.AUDIT_PROOF, LocalDateTime.now()));

        final AuditCase reloaded = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(reloaded.getDocumentReview().getUploadedFiles())
                .singleElement()
                .satisfies(file -> {
                    assertThat(file.getFileId()).isEqualTo(fileId);
                    assertThat(file.getFileName()).isEqualTo("proof.pdf");
                });
    }

    @Test
    void whenAuditReportUploaded_thenPersistsReportUploaded() {
        final ManualAuditCase auditCase = saveCase();

        handler.process(new TrackFileUploadUseCase.Input(auditCase.getId(), UUID.randomUUID(), "report.pdf", DocumentType.AUDIT_REPORT, LocalDateTime.now()));

        assertThat(auditCaseRepository.findById(auditCase.getId()).orElseThrow().isReportUploaded()).isTrue();
    }

    @Test
    void whenAuditCaseDoesNotExist_thenThrowsAuditCaseNotFoundException() {
        final TrackFileUploadUseCase.Input input =
                new TrackFileUploadUseCase.Input(UUID.randomUUID(), UUID.randomUUID(), "proof.pdf", DocumentType.AUDIT_PROOF, LocalDateTime.now());

        assertThatThrownBy(() -> handler.process(input)).isInstanceOf(AuditCaseNotFoundException.class);
    }

    @Test
    void whenOtherDocumentTypeAndAuditCaseDoesNotExist_thenIgnoresSilently() {
        assertThatCode(() -> handler.process(new TrackFileUploadUseCase.Input(
                UUID.randomUUID(), UUID.randomUUID(), "invoice.pdf", DocumentType.INVOICE, LocalDateTime.now()))).doesNotThrowAnyException();
    }

    @Test
    void whenFileNameBlank_thenThrowsConstraintViolation() {
        final TrackFileUploadUseCase.Input input =
                new TrackFileUploadUseCase.Input(UUID.randomUUID(), UUID.randomUUID(), " ", DocumentType.AUDIT_PROOF, LocalDateTime.now());

        assertThatThrownBy(() -> handler.process(input)).isInstanceOf(ConstraintViolationException.class);
    }

    private ManualAuditCase saveCase() {
        final var partner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        return auditCaseRepository.save(ManualAuditCaseGenerator.generate(builder -> builder.businessPartner(partner)));
    }
}
