package ch.admin.bazg.prezius.audit.application.implementation.searchauditcases;

import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.SearchAuditCasesUseCase;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class SearchAuditCasesHandlerIT extends ITBase {

    private final SearchAuditCasesHandler handlerUnderTest;
    private final AuditCaseRepository auditCaseRepository;
    private final BusinessPartnerRepository businessPartnerRepository;

    @Test
    void givenBusinessPartnerInput_whenSearching_thenOnlyOwnCasesAreReturned() {
        final BusinessPartner ownBusinessPartner = BusinessPartnerGenerator.generate();
        final BusinessPartner foreignBusinessPartner = BusinessPartnerGenerator.generate(builder -> builder
                .id("1000131413")
                .name("Foreign Partner"));
        final ManualAuditCase ownCase = ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(ownBusinessPartner));
        final ManualAuditCase foreignCase = ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(foreignBusinessPartner));
        businessPartnerRepository.saveAll(List.of(ownBusinessPartner, foreignBusinessPartner));
        auditCaseRepository.saveAll(List.of(ownCase, foreignCase));

        final SearchAuditCasesUseCase.Output output = handlerUnderTest.search(input(
                ActorType.BUSINESS_PARTNER,
                ownBusinessPartner.getId(),
                foreignBusinessPartner.getId()));

        assertThat(output.auditCases().getContent()).extracting(result -> result.auditCase().getId())
                .containsExactly(ownCase.getId());
    }

    @Test
    void givenNoSort_whenSearching_thenUsesActorSpecificAuditDateOrderWithNullsLast() {
        final BusinessPartner businessPartner = BusinessPartnerGenerator.generate();
        final ManualAuditCase earlyCase = ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(businessPartner)
                .auditOn(LocalDate.of(2026, 1, 1)));
        final ManualAuditCase lateCase = ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(businessPartner)
                .auditOn(LocalDate.of(2026, 2, 1)));
        final ManualAuditCase unscheduledCase = ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(businessPartner));
        businessPartnerRepository.save(businessPartner);
        auditCaseRepository.saveAll(List.of(earlyCase, lateCase, unscheduledCase));

        final SearchAuditCasesUseCase.Output employeeOutput = handlerUnderTest.search(
                input(ActorType.EMPLOYEE_EMK, null, null));
        final SearchAuditCasesUseCase.Output businessPartnerOutput = handlerUnderTest.search(
                input(ActorType.BUSINESS_PARTNER, businessPartner.getId(), null));

        assertThat(employeeOutput.auditCases().getContent()).extracting(result -> result.auditCase().getId())
                .containsExactly(earlyCase.getId(), lateCase.getId(), unscheduledCase.getId());
        assertThat(businessPartnerOutput.auditCases().getContent()).extracting(result -> result.auditCase().getId())
                .containsExactly(lateCase.getId(), earlyCase.getId(), unscheduledCase.getId());
    }

    private SearchAuditCasesUseCase.Input input(
            final ActorType actorType,
            final String allowedBusinessPartnerId,
            final String filterBusinessPartnerId) {
        return SearchAuditCasesUseCase.Input.builder()
                .filter(SearchAuditCasesUseCase.Filter.builder()
                        .businessPartnerId(filterBusinessPartnerId)
                        .build())
                .pageIndex(0)
                .pageSize(10)
                .authenticatedActorType(actorType)
                .allowedBusinessPartnerId(allowedBusinessPartnerId)
                .build();
    }
}
