package ch.admin.bazg.prezius.audit.adapter.out.rest.datahub;

import java.util.List;

record DatahubBusinessPartnerRestDto(
        String id,
        String businessPartnerType,
        PersonRestDto person,
        CompanyRestDto company,
        AddressRestDto address,
        String phoneNumber,
        String email,
        String correspondenceLanguage,
        List<RoleRestDto> roles
) {

    record PersonRestDto(
            String firstName,
            String lastName
    ) {
    }

    record CompanyRestDto(
            String name
    ) {
    }

    record AddressRestDto(
            String street,
            String number,
            String zipCode,
            String city,
            String country
    ) {
    }

    record RoleRestDto(
            String businessId
    ) {
    }
}
