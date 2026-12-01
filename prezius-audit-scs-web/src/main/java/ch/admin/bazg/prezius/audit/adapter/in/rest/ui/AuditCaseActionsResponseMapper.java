package ch.admin.bazg.prezius.audit.adapter.in.rest.ui;

import ch.admin.bazg.prezius.audit.api.ui.model.ActionItemDto;
import ch.admin.bazg.prezius.audit.api.ui.model.GetActionListResponseDto;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.DetermineAvailableAuditCaseActionsUseCase;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
interface AuditCaseActionsResponseMapper {

    GetActionListResponseDto toDto(DetermineAvailableAuditCaseActionsUseCase.Output output);

    ActionItemDto toDto(DetermineAvailableAuditCaseActionsUseCase.ActionItem action);
}
