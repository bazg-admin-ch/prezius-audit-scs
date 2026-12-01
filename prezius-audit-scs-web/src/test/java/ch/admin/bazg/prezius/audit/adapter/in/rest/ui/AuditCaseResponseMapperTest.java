package ch.admin.bazg.prezius.audit.adapter.in.rest.ui;

import ch.admin.bazg.prezius.audit.api.ui.model.AuditCaseDetailDto;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReviewGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditSchedulingGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.UploadedFile;
import ch.admin.bazg.prezius.audit.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AuditCaseResponseMapperTest {

    private final AuditCaseResponseMapper mapperUnderTest = new AuditCaseResponseMapperImpl();

    @Test
    void givenManualAuditCase_whenMappingToDetail_thenApplicationFieldsAreAbsent() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .auditOn(LocalDate.of(2026, 9, 10))
                .auditDurationInDays(java.math.BigDecimal.valueOf(2.5))
                .cancelReason("No longer required"));

        final AuditCaseDetailDto response = mapperUnderTest.toDto(auditCase);

        assertThat(response.getId()).isEqualTo(auditCase.getId());
        assertThat(response.getStatus()).hasToString(auditCase.getStatus().name());
        assertThat(response.getBusinessId()).isEqualTo(auditCase.getBusinessId());
        assertThat(response.getBusinessPartner().getId()).isEqualTo(auditCase.getBusinessPartner().getId());
        assertThat(response.getBusinessPartner().getName()).isEqualTo(auditCase.getBusinessPartner().getName());
        assertThat(response.getBusinessPartner().getAddressStreet())
                .isEqualTo(auditCase.getBusinessPartner().getAddressStreet());
        assertThat(response.getBusinessPartner().getAddressNumber())
                .isEqualTo(auditCase.getBusinessPartner().getAddressNumber());
        assertThat(response.getBusinessPartner().getAddressCity())
                .isEqualTo(auditCase.getBusinessPartner().getAddressCity());
        assertThat(response.getBusinessPartner().getAddressZipCode())
                .isEqualTo(auditCase.getBusinessPartner().getAddressZipCode());
        assertThat(response.getBusinessPartner().getAddressCountry())
                .isEqualTo(auditCase.getBusinessPartner().getAddressCountry());
        assertThat(response.getBusinessPartner().getPhoneNumber())
                .isEqualTo(auditCase.getBusinessPartner().getPhoneNumber());
        assertThat(response.getBusinessPartner().getEmail())
                .isEqualTo(auditCase.getBusinessPartner().getEmail());
        assertThat(response.getLegalBasis()).hasToString(auditCase.getLegalBasis().name());
        assertThat(response.getAuditOrigin()).hasToString("MANUAL");
        assertThat(response.getAuditOn()).isEqualTo(auditCase.getAuditOn());
        assertThat(response.getAuditDuration()).isEqualTo(auditCase.getAuditDurationInDays());
        assertThat(response.getCancelReason()).isEqualTo(auditCase.getCancelReason());
        assertThat(response.getApplicationId()).isNull();
        assertThat(response.getApplicationBusinessId()).isNull();
        assertThat(response.getApplicationType()).isNull();
        assertThat(response.getRegistrationDetailType()).isNull();
        assertThat(response.getScheduling()).isNull();
    }

    @Test
    void givenApplicationAuditCase_whenMappingToDetail_thenApplicationFieldsAreMapped() {
        final LocalDate requestedAuditOn = LocalDate.of(2026, 9, 10);
        final ApplicationAuditCase auditCase = ApplicationAuditCaseGenerator.generate(builder -> builder
                .applicationBusinessId("251031-PMAP-00-000123")
                .applicationType(ApplicationType.RENEWAL)
                .subjectRegistrationExpiresOn(LocalDate.of(2026, 10, 1))
                .scheduling(AuditSchedulingGenerator.generate(schedulingBuilder -> schedulingBuilder
                        .mode(SchedulingMode.BINDING_REQUEST)
                        .status(SchedulingStatus.AWAITING_BP_RESPONSE)
                        .requestedAuditOn(requestedAuditOn)
                        .proposedAuditDates(List.of(
                                LocalDate.of(2026, 9, 12),
                                LocalDate.of(2026, 9, 11)))
                        .messageToBp("Please select a date."))));

        final AuditCaseDetailDto response = mapperUnderTest.toDto(auditCase);

        assertThat(response.getAuditOrigin()).hasToString("APPLICATION");
        assertThat(response.getApplicationId()).isEqualTo(auditCase.getApplicationId());
        assertThat(response.getApplicationBusinessId()).isEqualTo("251031-PMAP-00-000123");
        assertThat(response.getApplicationType()).isEqualTo("RENEWAL");
        assertThat(response.getRegistrationDetailType()).isEqualTo(auditCase.getRegistrationDetailType().getName());
        assertThat(response.getScheduling().getMode()).hasToString(SchedulingMode.BINDING_REQUEST.name());
        assertThat(response.getScheduling().getStatus()).hasToString(SchedulingStatus.AWAITING_BP_RESPONSE.name());
        assertThat(response.getScheduling().getRequestedRangeStartOn())
                .isEqualTo(auditCase.getScheduling().getRequestedRangeStartOn());
        assertThat(response.getScheduling().getRequestedRangeEndOn())
                .isEqualTo(auditCase.getScheduling().getRequestedRangeEndOn());
        assertThat(response.getScheduling().getRequestedAuditOn()).isEqualTo(requestedAuditOn);
        assertThat(response.getScheduling().getProposedAuditDates()).containsExactly(
                LocalDate.of(2026, 9, 12),
                LocalDate.of(2026, 9, 11));
        assertThat(response.getScheduling().getAllowedProposalEndOn()).isEqualTo(LocalDate.of(2026, 9, 1));
        assertThat(response.getScheduling().getMessageToBp()).isEqualTo("Please select a date.");
    }

    @Test
    void givenAuditCaseWithoutScheduling_whenMappingToDetail_thenSchedulingIsNull() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate();

        assertThat(mapperUnderTest.toDto(auditCase).getScheduling()).isNull();
    }

    @Test
    void givenDocumentReview_whenMappingToDetail_thenDocumentReviewFieldsAreMapped() {
        final ZonedDateTime requestedAt = ZonedDateTime.of(2026, 9, 1, 10, 30, 0, 0, ZoneId.systemDefault());
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .documentReview(AuditDocumentReviewGenerator.generate(
                        DocumentReviewStatus.DOCUMENTS_REQUIRED,
                        reviewBuilder -> reviewBuilder
                                .lastRequestedAt(requestedAt)
                                .lastRequestRemark("Please upload again")
                                .flaggedFileNames(List.of("a.pdf", "b.pdf"))
                                .uploadedFiles(List.of(
                                        new UploadedFile(UUID.randomUUID(), "c.pdf", LocalDateTime.now()))))));

        final AuditCaseDetailDto response = mapperUnderTest.toDto(auditCase);

        assertThat(response.getDocumentReview().getStatus()).hasToString("DOCUMENTS_REQUIRED");
        assertThat(response.getDocumentReview().getLastRequestRemark()).isEqualTo("Please upload again");
        assertThat(response.getDocumentReview().getLastRequestedAt()).isEqualTo(requestedAt.toLocalDateTime());
        assertThat(response.getDocumentReview().getFlaggedFileNames()).containsExactly("a.pdf", "b.pdf");
        assertThat(response.getDocumentReview().getUploadedFileNames()).containsExactly("c.pdf");
    }

    @Test
    void givenNoDocumentReview_whenMappingToDetail_thenDocumentReviewIsNull() {
        final AuditCaseDetailDto response = mapperUnderTest.toDto(ManualAuditCaseGenerator.generate());

        assertThat(response.getDocumentReview()).isNull();
    }
}
