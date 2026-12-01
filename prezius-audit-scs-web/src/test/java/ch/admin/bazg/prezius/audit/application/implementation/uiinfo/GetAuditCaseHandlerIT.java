package ch.admin.bazg.prezius.audit.application.implementation.uiinfo;

import ch.admin.bazg.prezius.audit.application.ports.common.AuditCaseAuthorizationServiceInput;
import ch.admin.bazg.prezius.audit.application.ports.in.query.GetAuditCaseQuery;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class GetAuditCaseHandlerIT extends ITBase {

    private final GetAuditCaseHandler handlerUnderTest;
    private final AuditCaseRepository auditCaseRepository;
    private final BusinessPartnerRepository businessPartnerRepository;

    private BusinessPartner businessPartner;

    @BeforeEach
    void setUp() {
        businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
    }

    @Test
    void givenStoredManualAuditCase_whenEmployeeGetsAuditCase_thenReturnsTheCase() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner)));

        final GetAuditCaseQuery.Output output = handlerUnderTest.get(
                new AuditCaseAuthorizationServiceInput(auditCase.getId(), ActorType.EMPLOYEE_EMK, null));

        assertThat(output.auditCase().getId()).isEqualTo(auditCase.getId());
    }

    @Test
    void givenStoredApplicationAuditCase_whenOwningBusinessPartnerGetsAuditCase_thenReturnsTheCase() {
        final ApplicationAuditCase auditCase = store(ApplicationAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner)));

        final GetAuditCaseQuery.Output output = handlerUnderTest.get(
                new AuditCaseAuthorizationServiceInput(auditCase.getId(), ActorType.BUSINESS_PARTNER, businessPartner.getId()));

        assertThat(output.auditCase().getId()).isEqualTo(auditCase.getId());
    }

    @Test
    void givenStoredAuditCase_whenDifferentBusinessPartnerGetsAuditCase_thenThrowsAccessDenied() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner)));

        assertThatThrownBy(() -> handlerUnderTest.get(
                new AuditCaseAuthorizationServiceInput(auditCase.getId(), ActorType.BUSINESS_PARTNER, "other-business-partner")))
                .isInstanceOf(AuditCaseNotOwnedByBusinessPartnerException.class);
    }

    @Test
    void givenUnknownAuditCaseId_whenGettingAuditCase_thenThrowsNotFound() {
        assertThatThrownBy(() -> handlerUnderTest.get(
                new AuditCaseAuthorizationServiceInput(UUID.randomUUID(), ActorType.EMPLOYEE_EMK, null)))
                .isInstanceOf(AuditCaseNotFoundException.class);
    }

    private <T extends AuditCase> T store(final T auditCase) {
        return auditCaseRepository.save(auditCase);
    }
}
