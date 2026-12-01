package ch.admin.bazg.prezius.audit.adapter.out.rest.datahub;

import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import java.util.Optional;

@Mapper(componentModel = "spring")
interface DatahubBusinessPartnerRestDtoMapper {

    String BP_PERSON_TYPE = "1";
    String BP_COMPANY_TYPE = "2";

    @Mapping(source = "dto", target = "name", qualifiedByName = "toBusinessPartnerName")
    @Mapping(source = "address.street", target = "addressStreet")
    @Mapping(source = "address.number", target = "addressNumber")
    @Mapping(source = "address.zipCode", target = "addressZipCode")
    @Mapping(source = "address.city", target = "addressCity")
    @Mapping(source = "address.country", target = "addressCountry")
    BusinessPartner toModel(DatahubBusinessPartnerRestDto dto);

    @Named("toBusinessPartnerName")
    default String toBusinessPartnerName(final DatahubBusinessPartnerRestDto dto) {
        if (BP_PERSON_TYPE.equals(dto.businessPartnerType())) {
            return toName(dto.person());
        }
        if (BP_COMPANY_TYPE.equals(dto.businessPartnerType())) {
            return toName(dto.company());
        }
        throw new IllegalStateException("Unsupported business partner type: " + dto.businessPartnerType());
    }

    private String toName(final DatahubBusinessPartnerRestDto.CompanyRestDto companyDto) {
        return Optional.ofNullable(companyDto)
                       .map(DatahubBusinessPartnerRestDto.CompanyRestDto::name)
                       .orElse("");
    }

    private String toName(final DatahubBusinessPartnerRestDto.PersonRestDto personDto) {
        return Optional.ofNullable(personDto)
                       .map(dto -> "%s %s".formatted(dto.firstName(), dto.lastName()))
                       .orElse("");
    }
}
