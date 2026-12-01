package ch.admin.bazg.prezius.audit.application.implementation.uiinfo;

import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.application.ports.common.AuditCaseAuthorizationServiceInput;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseAccessDeniedException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReviewGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.UUID;

import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep.StepState.ACTIVE;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep.StepState.COMPLETED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep.StepState.UPCOMING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStepKey.PERFORM_AUDIT;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStepKey.SCHEDULE_AUDIT_DATE;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStepKey.SUBMIT_AUDIT_DOCUMENTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class ResolveProgressTableHandlerIT extends ITBase {

    private final ResolveProgressTableHandler handler;
    private final AuditCaseRepository auditCaseRepository;
    private final BusinessPartnerRepository businessPartnerRepository;

    @Test
    void givenOwnedReviewingAudit_whenResolving_thenCalculatesProgressFromPersistedState() {
        final ManualAuditCase auditCase = saveAudit(AuditStatus.REVIEWING_DOCUMENTS);

        assertThat(handler.process(input(auditCase, auditCase.getBusinessPartner().getId())).steps()).containsExactly(
                new AuditProgressStep(SCHEDULE_AUDIT_DATE, COMPLETED),
                new AuditProgressStep(SUBMIT_AUDIT_DOCUMENTS, ACTIVE),
                new AuditProgressStep(PERFORM_AUDIT, UPCOMING));
    }

    @Test
    void givenCanceledAudit_whenOwnerResolves_thenReturnsNoSteps() {
        final ManualAuditCase auditCase = saveAudit(AuditStatus.CANCELED);

        assertThat(handler.process(input(auditCase, auditCase.getBusinessPartner().getId())).steps()).isEmpty();
    }

    @Test
    void givenEmployee_whenResolving_thenDeniesAccessEvenWithMatchingPartner() {
        final ManualAuditCase auditCase = saveAudit(AuditStatus.REVIEWING_DOCUMENTS);

        assertThatThrownBy(() -> handler.process(new AuditCaseAuthorizationServiceInput(
                auditCase.getId(), ActorType.EMPLOYEE_EMK, auditCase.getBusinessPartner().getId())))
                .isInstanceOf(AuditCaseAccessDeniedException.class);
    }

    @Test
    void givenForeignPartner_whenResolvingCanceledAudit_thenChecksOwnershipBeforeReturningEmptySteps() {
        final ManualAuditCase auditCase = saveAudit(AuditStatus.CANCELED);

        assertThatThrownBy(() -> handler.process(input(auditCase, "foreign-partner")))
                .isInstanceOf(AuditCaseNotOwnedByBusinessPartnerException.class);
    }

    @Test
    void givenMissingPartnerScope_whenResolving_thenDeniesAccess() {
        final ManualAuditCase auditCase = saveAudit(AuditStatus.PLANNING);

        assertThatThrownBy(() -> handler.process(input(auditCase, null)))
                .isInstanceOf(AuditCaseNotOwnedByBusinessPartnerException.class);
    }

    @Test
    void givenMissingAudit_whenResolvingAsPartner_thenReturnsNotFound() {
        assertThatThrownBy(() -> handler.process(new AuditCaseAuthorizationServiceInput(
                UUID.randomUUID(), ActorType.BUSINESS_PARTNER, "partner")))
                .isInstanceOf(AuditCaseNotFoundException.class);
    }

    private ManualAuditCase saveAudit(final AuditStatus status) {
        final var partner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        return auditCaseRepository.save(ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(partner)
                .status(status)
                .auditOn(LocalDate.of(2027, 1, 15))
                .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_REQUIRED))));
    }

    private AuditCaseAuthorizationServiceInput input(final ManualAuditCase auditCase, final String partnerId) {
        return new AuditCaseAuthorizationServiceInput(auditCase.getId(), ActorType.BUSINESS_PARTNER, partnerId);
    }
}
