package ch.admin.bazg.prezius.audit.application.implementation.deleteauditcase;

import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditCaseClosedEventPort;
import ch.admin.bazg.prezius.audit.application.ports.out.external.GetEligibleBusinessPartnerIdsRemotePort;
import ch.admin.bazg.prezius.audit.application.ports.out.message.PublishAuditCaseCanceledEventPort;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseCannotBeDeletedException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReviewGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditSchedulingGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.UploadedFile;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;

class DeleteAuditCaseHandlerIT extends ITBase {

    @Autowired
    private DeleteAuditCaseHandler handler;
    @Autowired
    private AuditCaseRepository cases;
    @Autowired
    private BusinessPartnerRepository partners;
    @MockitoBean
    private GetEligibleBusinessPartnerIdsRemotePort register;
    @MockitoBean
    private PublishAuditCaseClosedEventPort closedEvents;
    @MockitoBean
    private PublishAuditCaseCanceledEventPort canceledEvents;
    private BusinessPartner partner;

    @BeforeEach
    void setUp() {
        partner = partners.save(BusinessPartnerGenerator.generate());
    }

    @AfterEach
    void assertNoExternalSideEffects() {
        verifyNoInteractions(register, closedEvents, canceledEvents);
    }

    @Test
    void givenManualPlanningCaseWithoutScheduling_whenDelete_thenPermanentlyDeletesCaseAndPreservesOtherData() {
        final AuditCase other = cases.save(ManualAuditCaseGenerator.generate(builder -> builder.businessPartner(partner)));
        final AuditCase auditCase = cases.save(ManualAuditCaseGenerator.generate(builder -> builder.businessPartner(partner)));
        assertThat(cases.findById(auditCase.getId()).orElseThrow().getScheduling()).isNull();

        handler.delete(auditCase.getId());

        assertThat(cases.findById(auditCase.getId())).isEmpty();
        assertThat(cases.findById(other.getId())).isPresent();
        assertThat(partners.findById(partner.getId())).isPresent();
    }

    @ParameterizedTest
    @EnumSource(SchedulingMode.class)
    void givenManualPlanningCaseWithScheduling_whenDelete_thenRejectsAndPreservesCase(final SchedulingMode mode) {
        for (final SchedulingStatus schedulingStatus : SchedulingStatus.values()) {
            final AuditCase auditCase = cases.save(ManualAuditCaseGenerator.generate(builder -> builder
                    .businessPartner(partner)
                    .scheduling(AuditSchedulingGenerator.generate(scheduling -> scheduling.mode(mode).status(schedulingStatus)))));
            assertCannotDelete(auditCase);
        }
    }

    @ParameterizedTest
    @EnumSource(value = AuditStatus.class, names = "PLANNING", mode = EnumSource.Mode.EXCLUDE)
    void givenManualCaseInNonPlanningStatus_whenDelete_thenRejectsAndPreservesCase(final AuditStatus status) {
        assertCannotDelete(cases.save(ManualAuditCaseGenerator.generate(builder -> builder.businessPartner(partner).status(status))));
    }

    @Test
    void givenApplicationAuditCase_whenDelete_thenRejectsAndPreservesCase() {
        assertCannotDelete(cases.save(ApplicationAuditCaseGenerator.generate(builder -> builder.businessPartner(partner))));
    }

    @Test
    void givenUnknownAuditCase_whenDelete_thenThrowsAuditCaseNotFoundException() {
        assertThatThrownBy(() -> handler.delete(UUID.randomUUID())).isInstanceOf(AuditCaseNotFoundException.class);
    }

    @Test
    void givenDeletableCaseWithOwnedCollections_whenDelete_thenRemovesOwnedRows() {
        final UploadedFile uploadedFile = new UploadedFile(UUID.randomUUID(), "proof.pdf", LocalDateTime.now());
        final AuditCase auditCase = cases.save(
                ManualAuditCaseGenerator.generate(builder -> builder
                        .businessPartner(partner)
                        .documentReview(AuditDocumentReviewGenerator.generate(
                                DocumentReviewStatus.DOCUMENTS_REQUIRED,
                                review -> review.flaggedFileNames(List.of("proof.pdf"))
                                        .uploadedFiles(List.of(uploadedFile))))));

        final AuditCase persistedAuditCase = cases.findById(auditCase.getId()).orElseThrow();
        assertThat(persistedAuditCase.getDocumentReview().getFlaggedFileNames()).containsExactly("proof.pdf");
        assertThat(persistedAuditCase.getDocumentReview().getUploadedFiles())
                .extracting(UploadedFile::getFileName)
                .containsExactly("proof.pdf");

        handler.delete(auditCase.getId());

        assertThat(cases.findById(auditCase.getId())).isEmpty();
        assertThat(partners.findById(partner.getId())).isPresent();
    }

    private void assertCannotDelete(final AuditCase auditCase) {
        final AuditCase before = cases.findById(auditCase.getId()).orElseThrow();
        assertThatThrownBy(() -> handler.delete(auditCase.getId())).isInstanceOf(AuditCaseCannotBeDeletedException.class);
        final AuditCase preserved = cases.findById(auditCase.getId()).orElseThrow();
        assertThat(preserved.getStatus()).isEqualTo(auditCase.getStatus());
        assertThat(preserved.getBusinessId()).isEqualTo(auditCase.getBusinessId());
        assertThat(preserved.getModifiedAt()).isEqualTo(before.getModifiedAt());
        assertThat(preserved.getScheduling()).usingRecursiveComparison().isEqualTo(before.getScheduling());
    }
}
