package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.search;

import ch.admin.bazg.prezius.audit.api.ui.model.InfoBannerKey;
import ch.admin.bazg.prezius.audit.api.ui.model.InfoBannerResponseDto;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.ResolveInfobannerUseCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
interface AuditInfoBannerResponseMapper {

    InfoBannerResponseDto toDto(ResolveInfobannerUseCase.Output output);

    InfoBannerKey toDto(AuditInfoBannerKey key);
}
