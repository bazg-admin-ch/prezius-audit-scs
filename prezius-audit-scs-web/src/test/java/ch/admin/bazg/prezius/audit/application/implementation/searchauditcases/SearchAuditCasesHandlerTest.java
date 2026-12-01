package ch.admin.bazg.prezius.audit.application.implementation.searchauditcases;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.SearchAuditCasesUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.SearchAuditCasesPort;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOverviewAction;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.LegalBasis;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SearchAuditCasesHandlerTest {

    private final SearchAuditCasesPort searchAuditCasesPort = mock(SearchAuditCasesPort.class);
    private final SearchAuditCasesHandler handlerUnderTest = new SearchAuditCasesHandler(
            searchAuditCasesPort,
            new DetermineOpenAuditCaseActionsService());

    @Test
    void givenBusinessPartnerInput_whenSearching_thenAuthorizedBusinessPartnerScopeOverridesFilter() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate();
        when(searchAuditCasesPort.search(any())).thenReturn(new PageImpl<>(List.of(auditCase)));
        when(searchAuditCasesPort.findClosedAuditCasesByBusinessPartnerIds(any())).thenReturn(List.of());

        handlerUnderTest.search(input(ActorType.BUSINESS_PARTNER, "authorized-business-partner", "other-filter"));

        final ArgumentCaptor<java.util.function.Function<SearchAuditCasesPort.Input.InputBuilder,
                SearchAuditCasesPort.Input.InputBuilder>> captor = ArgumentCaptor.forClass(java.util.function.Function.class);
        verify(searchAuditCasesPort).search(captor.capture());
        final SearchAuditCasesPort.Input capturedInput = captor.getValue()
                .apply(SearchAuditCasesPort.Input.builder())
                .build();
        assertThat(capturedInput.businessPartnerId()).isEqualTo("authorized-business-partner");
        assertThat(capturedInput.actorType()).isEqualTo(ActorType.BUSINESS_PARTNER);
        assertThat(capturedInput.sortColumn()).isEqualTo("auditOn");
        assertThat(capturedInput.sortAscending()).isFalse();
    }

    @Test
    void givenLegalBasisFilter_whenSearching_thenPassesLegalBasisAndActorToPersistence() {
        when(searchAuditCasesPort.search(any())).thenReturn(new PageImpl<>(List.of()));

        final SearchAuditCasesUseCase.Input input = SearchAuditCasesUseCase.Input.builder()
                .filter(SearchAuditCasesUseCase.Filter.builder()
                        .legalBases(List.of(LegalBasis.GWG))
                        .build())
                .pageIndex(0)
                .pageSize(10)
                .authenticatedActorType(ActorType.EMPLOYEE_EMK)
                .build();

        handlerUnderTest.search(input);

        final ArgumentCaptor<java.util.function.Function<SearchAuditCasesPort.Input.InputBuilder,
                SearchAuditCasesPort.Input.InputBuilder>> captor = ArgumentCaptor.forClass(java.util.function.Function.class);
        verify(searchAuditCasesPort).search(captor.capture());
        final SearchAuditCasesPort.Input capturedInput = captor.getValue()
                .apply(SearchAuditCasesPort.Input.builder())
                .build();
        assertThat(capturedInput.legalBases()).containsExactly(LegalBasis.GWG);
        assertThat(capturedInput.actorType()).isEqualTo(ActorType.EMPLOYEE_EMK);
    }

    @Test
    void givenCurrentCaseAndClosedCases_whenSearching_thenLastAuditExcludesCurrentAndUsesLatestEarlierAudit() {
        final ManualAuditCase currentCase = ManualAuditCaseGenerator.generate(builder -> builder
                .auditOn(LocalDate.of(2026, 10, 10)));
        final ManualAuditCase earlierClosedCase = ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(currentCase.getBusinessPartner())
                .status(AuditStatus.CLOSED)
                .auditOn(LocalDate.of(2026, 9, 1)));
        final ManualAuditCase laterClosedCase = ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(currentCase.getBusinessPartner())
                .status(AuditStatus.CLOSED)
                .auditOn(LocalDate.of(2026, 11, 1)));
        when(searchAuditCasesPort.search(any())).thenReturn(new PageImpl<>(List.of(currentCase)));
        when(searchAuditCasesPort.findClosedAuditCasesByBusinessPartnerIds(any()))
                .thenReturn(List.of(earlierClosedCase, laterClosedCase, currentCase));

        final SearchAuditCasesUseCase.Output output = handlerUnderTest.search(
                input(ActorType.EMPLOYEE_EMK, null, null));

        final SearchAuditCasesUseCase.Result result = output.auditCases().getContent().getFirst();
        assertThat(result.lastAuditCase()).isSameAs(earlierClosedCase);
        assertThat(result.openActions()).isEmpty();
    }

    @Test
    void givenUnscheduledCaseForEmployee_whenSearching_thenScheduleActionIsMapped() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate();
        when(searchAuditCasesPort.search(any())).thenReturn(new PageImpl<>(List.of(auditCase)));
        when(searchAuditCasesPort.findClosedAuditCasesByBusinessPartnerIds(any())).thenReturn(List.of());

        final SearchAuditCasesUseCase.Output output = handlerUnderTest.search(
                input(ActorType.EMPLOYEE_EMK, null, null));

        assertThat(output.auditCases().getContent().getFirst().openActions())
                .containsExactly(new SearchAuditCasesUseCase.OpenAction(
                        AuditOverviewAction.SCHEDULE_AUDIT,
                        ActorType.EMPLOYEE_EMK));

        final ArgumentCaptor<java.util.function.Function<SearchAuditCasesPort.Input.InputBuilder,
                SearchAuditCasesPort.Input.InputBuilder>> captor = ArgumentCaptor.forClass(java.util.function.Function.class);
        verify(searchAuditCasesPort).search(captor.capture());
        final SearchAuditCasesPort.Input capturedInput = captor.getValue()
                .apply(SearchAuditCasesPort.Input.builder())
                .build();
        assertThat(capturedInput.sortColumn()).isEqualTo("auditOn");
        assertThat(capturedInput.sortAscending()).isTrue();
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
