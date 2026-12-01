package ch.admin.bazg.prezius.audit.adapter.in.rest.ui;

import ch.admin.bazg.prezius.audit.api.ui.model.ActionItemDto;
import ch.admin.bazg.prezius.audit.api.ui.model.GetActionListResponseDto;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.DetermineAvailableAuditCaseActionsUseCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AuditCaseActionsResponseMapperTest {

    private final AuditCaseActionsResponseMapper mapperUnderTest = new AuditCaseActionsResponseMapperImpl();

    @Test
    void givenActionOutput_whenMappingToResponse_thenMapsAllActionMetadata() {
        final DetermineAvailableAuditCaseActionsUseCase.Output output =
                new DetermineAvailableAuditCaseActionsUseCase.Output(List.of(
                        new DetermineAvailableAuditCaseActionsUseCase.ActionItem(
                                AuditActionKey.REVIEW_AUDIT_REQUEST, true, true),
                        new DetermineAvailableAuditCaseActionsUseCase.ActionItem(
                                AuditActionKey.VIEW_DOCUMENTS, false, false)));

        final GetActionListResponseDto response = mapperUnderTest.toDto(output);

        assertThat(response.getActions()).extracting(ActionItemDto::getKey)
                .containsExactly(ActionItemDto.KeyEnum.REVIEW_AUDIT_REQUEST, ActionItemDto.KeyEnum.VIEW_DOCUMENTS);
        assertThat(response.getActions()).extracting(ActionItemDto::getEnabled)
                .containsExactly(true, false);
        assertThat(response.getActions()).extracting(ActionItemDto::getPrimary)
                .containsExactly(true, false);
    }
}
