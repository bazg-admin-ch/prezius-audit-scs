package ch.admin.bazg.prezius.audit.application.implementation.proposeauditdates;

import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.ProposeAuditDatesUseCase;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditDatesCannotBeProposedException;
import ch.admin.bazg.prezius.audit.domain.exception.ProposalIsNotWithinDateRangeException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditScheduling;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class ProposeAuditDatesHandlerIT extends ITBase {

    private final ProposeAuditDatesHandler handler;
    private final AuditCaseRepository auditCaseRepository;
    private final BusinessPartnerRepository businessPartnerRepository;

    private String businessPartnerId;
    private LocalDate start;

    @BeforeEach
    void setUp() {
        final BusinessPartner businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        businessPartnerId = businessPartner.getId();
        start = LocalDate.now().plusDays(30);
    }

    @Test
    void givenOwningBusinessPartnerAndValidDates_whenProposing_thenPersistsCollectionAndStatus() {
        final ManualAuditCase auditCase = saveCase();
        final List<LocalDate> dates = List.of(start, start.plusDays(5), start.plusDays(11));

        handler.process(input(auditCase.getId(), businessPartnerId, dates));

        final AuditCase reloaded = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(reloaded.getScheduling().getProposedAuditDates()).containsExactlyInAnyOrderElementsOf(dates);
        assertThat(reloaded.getScheduling().getStatus()).isEqualTo(SchedulingStatus.AWAITING_EMK_CONFIRMATION);
        assertThat(reloaded.getModifiedAt()).isAfter(auditCase.getModifiedAt());
    }

    @Test
    void givenBindingRequest_whenProposingOneAlternative_thenPersistsTheSharedCollection() {
        final BusinessPartner businessPartner = businessPartnerRepository.findById(businessPartnerId).orElseThrow();
        final ManualAuditCase auditCase = auditCaseRepository.save(ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(businessPartner)
                .scheduling(AuditScheduling.builder()
                        .mode(SchedulingMode.BINDING_REQUEST)
                        .status(SchedulingStatus.AWAITING_BP_RESPONSE)
                        .requestedAuditOn(start)
                        .build())));
        final LocalDate alternative = start.plusDays(60);

        handler.process(input(auditCase.getId(), businessPartnerId, List.of(alternative)));

        final AuditCase reloaded = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(reloaded.getScheduling().getProposedAuditDates()).containsExactly(alternative);
        assertThat(reloaded.getScheduling().getStatus()).isEqualTo(SchedulingStatus.AWAITING_EMK_CONFIRMATION);
    }

    @Test
    void givenOtherBusinessPartner_whenProposing_thenRejectsWithoutPersisting() {
        final ManualAuditCase auditCase = saveCase();

        assertThatThrownBy(() -> handler.process(input(auditCase.getId(), "other-bp", validDates())))
                .isInstanceOf(AuditCaseNotOwnedByBusinessPartnerException.class);
        assertUnchanged(auditCase);
    }

    @Test
    void givenMissingBusinessPartnerScope_whenProposing_thenRejectsInvalidInput() {
        final ManualAuditCase auditCase = saveCase();

        assertThatThrownBy(() -> handler.process(new ProposeAuditDatesUseCase.Input(
                auditCase.getId(), null, validDates())))
                .isInstanceOf(ConstraintViolationException.class);
        assertUnchanged(auditCase);
    }

    @Test
    void givenEmptyBusinessPartnerScope_whenProposing_thenRejectsInvalidInput() {
        final ManualAuditCase auditCase = saveCase();

        assertThatThrownBy(() -> handler.process(new ProposeAuditDatesUseCase.Input(
                auditCase.getId(), List.of(), validDates())))
                .isInstanceOf(ConstraintViolationException.class);
        assertUnchanged(auditCase);
    }

    @Test
    void givenMultipleBusinessPartnerScopes_whenProposing_thenRejectsInvalidInput() {
        final ManualAuditCase auditCase = saveCase();

        assertThatThrownBy(() -> handler.process(new ProposeAuditDatesUseCase.Input(
                auditCase.getId(), List.of(businessPartnerId, "other-bp"), validDates())))
                .isInstanceOf(ConstraintViolationException.class);
        assertUnchanged(auditCase);
    }

    @Test
    void givenUnknownCase_whenProposing_thenReturnsNotFound() {
        final UUID auditCaseId = UUID.randomUUID();
        assertThatThrownBy(() -> handler.process(input(auditCaseId, businessPartnerId, validDates())))
                .isInstanceOf(AuditCaseNotFoundException.class);
    }

    @Test
    void givenDateOutsideRange_whenProposing_thenRejectsWithoutPersisting() {
        final ManualAuditCase auditCase = saveCase();

        assertThatThrownBy(() -> handler.process(input(auditCase.getId(), businessPartnerId,
                List.of(start, start.plusDays(5), start.plusDays(12)))))
                .isInstanceOf(ProposalIsNotWithinDateRangeException.class);
        assertUnchanged(auditCase);
    }

    @Test
    void givenDuplicateDates_whenProposing_thenRejectsAsInvalidInputWithoutPersisting() {
        final ManualAuditCase auditCase = saveCase();

        assertThatThrownBy(() -> handler.process(input(auditCase.getId(), businessPartnerId,
                List.of(start, start, start.plusDays(5)))))
                .isInstanceOf(ConstraintViolationException.class);
        assertUnchanged(auditCase);
    }

    @Test
    void givenAlreadyProposedDates_whenProposingAgain_thenRejectsWithoutChangingExistingProposal() {
        final ManualAuditCase auditCase = saveCase();
        handler.process(input(auditCase.getId(), businessPartnerId, validDates()));

        assertThatThrownBy(() -> handler.process(input(auditCase.getId(), businessPartnerId,
                List.of(start.plusDays(1), start.plusDays(2), start.plusDays(3)))))
                .isInstanceOf(AuditDatesCannotBeProposedException.class);

        final AuditCase reloaded = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(reloaded.getScheduling().getProposedAuditDates()).containsExactlyInAnyOrderElementsOf(validDates());
        assertThat(reloaded.getScheduling().getStatus()).isEqualTo(SchedulingStatus.AWAITING_EMK_CONFIRMATION);
    }

    private ManualAuditCase saveCase() {
        final BusinessPartner businessPartner = businessPartnerRepository.findById(businessPartnerId).orElseThrow();
        final AuditScheduling scheduling = AuditScheduling.builder()
                .mode(SchedulingMode.DATE_RANGE)
                .status(SchedulingStatus.AWAITING_BP_RESPONSE)
                .requestedRangeStartOn(start)
                .requestedRangeEndOn(start.plusDays(13))
                .build();
        return auditCaseRepository.save(ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(businessPartner)
                .auditDurationInDays(new BigDecimal("2.5"))
                .scheduling(scheduling)));
    }

    private List<LocalDate> validDates() {
        return List.of(start, start.plusDays(5), start.plusDays(11));
    }

    private static ProposeAuditDatesUseCase.Input input(
            final UUID caseId, final String bpId, final List<LocalDate> dates) {
        return new ProposeAuditDatesUseCase.Input(caseId, List.of(bpId), dates);
    }

    private void assertUnchanged(final ManualAuditCase auditCase) {
        final AuditCase reloaded = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(reloaded.getScheduling().getProposedAuditDates()).isEmpty();
        assertThat(reloaded.getScheduling().getStatus()).isEqualTo(SchedulingStatus.AWAITING_BP_RESPONSE);
    }
}
