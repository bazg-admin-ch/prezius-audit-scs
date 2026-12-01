package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.search;

import ch.admin.bazg.prezius.audit.api.ui.model.AuditCaseListItemDto;
import ch.admin.bazg.prezius.audit.api.ui.model.GetAuditCasesPageResponseDto;
import ch.admin.bazg.prezius.audit.api.ui.model.OpenActionDto;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.SearchAuditCasesUseCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.audit.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOverviewAction;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SearchAuditCasesResponseMapperTest {

    private final SearchAuditCasesResponseMapper mapperUnderTest = new SearchAuditCasesResponseMapperImpl();

    @Test
    void givenManualAuditCase_whenMappingSearchOutput_thenMapsListItemAndPageMetadata() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.auditOn(LocalDate.of(2026, 9, 10)));
        final SearchAuditCasesUseCase.Result result = new SearchAuditCasesUseCase.Result(
                auditCase,
                null,
                List.of(new SearchAuditCasesUseCase.OpenAction(
                        AuditOverviewAction.SCHEDULE_AUDIT,
                        ActorType.EMPLOYEE_EMK)));
        final SearchAuditCasesUseCase.Output output = new SearchAuditCasesUseCase.Output(
                new PageImpl<>(List.of(result), PageRequest.of(1, 10), 21));

        final GetAuditCasesPageResponseDto response = mapperUnderTest.toDto(output);
        final AuditCaseListItemDto item = response.getContent().getFirst();

        assertThat(response.getPageNumber()).isEqualTo(1);
        assertThat(response.getPageSize()).isEqualTo(10);
        assertThat(response.getTotalElements()).isEqualTo(21);
        assertThat(response.getTotalPages()).isEqualTo(3);
        assertThat(item.getId()).isEqualTo(auditCase.getId());
        assertThat(item.getBusinessId()).isEqualTo(auditCase.getBusinessId());
        assertThat(item.getBusinessPartnerName()).isEqualTo(auditCase.getBusinessPartner().getName());
        assertThat(item.getStatus()).hasToString(auditCase.getStatus().name());
        assertThat(item.getAuditOrigin()).hasToString(auditCase.getOrigin().name());
        assertThat(item.getLegalBasis()).hasToString(auditCase.getLegalBasis().name());
        assertThat(item.getAuditOn()).isEqualTo(auditCase.getAuditOn());
        assertThat(item.getLastAuditCase()).isNull();
        assertThat(item.getApplicationType()).isNull();
        assertThat(item.getRegistrationDetailType()).isNull();
        assertThat(item.getOpenActions()).singleElement().satisfies(action -> {
            assertThat(action.getOpenActionKey()).isEqualTo(OpenActionDto.OpenActionKeyEnum.SCHEDULE_AUDIT);
            assertThat(action.getResponsibleActor()).hasToString(ActorType.EMPLOYEE_EMK.name());
        });
    }

    @Test
    void givenApplicationAuditCaseWithLastAuditCase_whenMappingSearchOutput_thenMapsApplicationFields() {
        final ManualAuditCase lastAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.auditOn(LocalDate.of(2026, 8, 10)));
        final ApplicationAuditCase auditCase = ApplicationAuditCaseGenerator.generate(
                builder -> builder
                        .applicationType(ApplicationType.RENEWAL)
                        .auditOn(LocalDate.of(2026, 9, 10)));
        final SearchAuditCasesUseCase.Result result = new SearchAuditCasesUseCase.Result(
                auditCase,
                lastAuditCase,
                List.of());

        final GetAuditCasesPageResponseDto response = mapperUnderTest.toDto(new SearchAuditCasesUseCase.Output(
                new PageImpl<>(List.of(result))));
        final AuditCaseListItemDto item = response.getContent().getFirst();
        final var lastAuditCaseDto = item.getLastAuditCase();

        assertThat(item.getApplicationType()).isEqualTo(auditCase.getApplicationType().name());
        assertThat(item.getRegistrationDetailType()).isEqualTo(auditCase.getRegistrationDetailType().getName());
        assertThat(lastAuditCaseDto).isNotNull();
        assertThat(lastAuditCaseDto.getId()).isEqualTo(lastAuditCase.getId());
        assertThat(lastAuditCaseDto.getAuditOn()).isEqualTo(lastAuditCase.getAuditOn());
    }
}
