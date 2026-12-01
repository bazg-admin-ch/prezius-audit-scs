package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.search;

import ch.admin.bazg.prezius.audit.api.ui.model.AuditCaseListItemDto;
import ch.admin.bazg.prezius.audit.api.ui.model.AuditCaseListItemDtoLastAuditCase;
import ch.admin.bazg.prezius.audit.api.ui.model.GetAuditCasesPageResponseDto;
import ch.admin.bazg.prezius.audit.api.ui.model.OpenActionDto;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.SearchAuditCasesUseCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.MappingTarget;
import org.mapstruct.ValueMapping;

@Mapper(componentModel = "spring")
interface SearchAuditCasesResponseMapper {

    default GetAuditCasesPageResponseDto toDto(final SearchAuditCasesUseCase.Output output) {
        final var page = output.auditCases();
        return new GetAuditCasesPageResponseDto(
                page.getContent().stream().map(this::toDto).toList(),
                page.getNumber(),
                page.getSize(),
                Math.toIntExact(page.getTotalElements()),
                page.getTotalPages());
    }

    @Mapping(target = "id", source = "auditCase.id")
    @Mapping(target = "businessId", source = "auditCase.businessId")
    @Mapping(target = "status", source = "auditCase.status")
    @Mapping(target = "businessPartnerName", source = "auditCase.businessPartner.name")
    @Mapping(target = "auditOn", source = "auditCase.auditOn")
    @Mapping(target = "lastAuditCase", source = "lastAuditCase")
    @Mapping(target = "openActions", source = "openActions")
    @Mapping(target = "auditOrigin", source = "auditCase.origin")
    @Mapping(target = "legalBasis", source = "auditCase.legalBasis")
    @Mapping(target = "applicationType", ignore = true)
    @Mapping(target = "registrationDetailType", ignore = true)
    AuditCaseListItemDto toDto(SearchAuditCasesUseCase.Result result);

    AuditCaseListItemDtoLastAuditCase toLastAuditCaseDto(AuditCase auditCase);

    @Mapping(target = "openActionKey", source = "key")
    @Mapping(target = "responsibleActor", source = "responsibleActor")
    OpenActionDto toDto(SearchAuditCasesUseCase.OpenAction openAction);

    @ValueMapping(source = "SYSTEM", target = MappingConstants.NULL)
    ch.admin.bazg.prezius.audit.api.ui.model.ActorType toDto(
            ch.admin.bazg.prezius.audit.domain.valueobject.ActorType actorType);

    @AfterMapping
    default void mapApplicationFields(
            final SearchAuditCasesUseCase.Result result,
            @MappingTarget final AuditCaseListItemDto response) {
        if (result.auditCase() instanceof ApplicationAuditCase applicationAuditCase) {
            response.setApplicationType(applicationAuditCase.getApplicationType() == null
                    ? null
                    : applicationAuditCase.getApplicationType().name());
            response.setRegistrationDetailType(applicationAuditCase.getRegistrationDetailType() == null
                    ? null
                    : applicationAuditCase.getRegistrationDetailType().getName());
        }
    }
}
