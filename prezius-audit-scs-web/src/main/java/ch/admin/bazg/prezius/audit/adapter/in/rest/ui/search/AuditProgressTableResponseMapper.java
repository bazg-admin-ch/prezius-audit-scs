package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.search;

import ch.admin.bazg.prezius.audit.api.ui.model.AuditCaseProgressTableResponseDto;
import ch.admin.bazg.prezius.audit.api.ui.model.ProgressStepDto;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.ResolveProgressTableUseCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStepKey;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ValueMapping;

@Mapper(componentModel = "spring")
interface AuditProgressTableResponseMapper {

    AuditCaseProgressTableResponseDto toDto(ResolveProgressTableUseCase.Output output);

    ProgressStepDto toDto(AuditProgressStep step);

    @ValueMapping(source = "SCHEDULE_AUDIT_DATE", target = "scheduleAuditDate")
    @ValueMapping(source = "SUBMIT_AUDIT_DOCUMENTS", target = "submitAuditDocuments")
    @ValueMapping(source = "PERFORM_AUDIT", target = "performAudit")
    @ValueMapping(source = MappingConstants.ANY_UNMAPPED, target = MappingConstants.THROW_EXCEPTION)
    String toLabelKey(AuditProgressStepKey key);
}
