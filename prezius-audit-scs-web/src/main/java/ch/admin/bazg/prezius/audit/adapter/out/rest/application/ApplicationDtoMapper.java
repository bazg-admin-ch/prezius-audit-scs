package ch.admin.bazg.prezius.audit.adapter.out.rest.application;

import ch.admin.bazg.prezius.application.publicapi.client.model.RegistrationApplicationDto;
import ch.admin.bazg.prezius.audit.application.ports.out.external.GetApplicationRemotePort;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
interface ApplicationDtoMapper {

    @Mapping(target = "applicationBusinessId", source = "businessId")
    GetApplicationRemotePort.ApplicationData toModel(RegistrationApplicationDto applicationDto);

}
