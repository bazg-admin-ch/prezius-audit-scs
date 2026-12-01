package ch.admin.bazg.prezius.audit.adapter.out.rest.datahub;

import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DatahubBusinessPartnerRestDtoMapperTest {

    private static final String EMK_CODE = "ZKH16";
    private final DatahubBusinessPartnerRestDtoMapper mapperUnderTest = new DatahubBusinessPartnerRestDtoMapperImpl();

    @Test
    void givenCompanyBusinessPartnerDto_whenToModel_thenMapCompanyData() {
        final DatahubBusinessPartnerRestDto dto = new DatahubBusinessPartnerRestDto(
                "1000131412",
                "2",
                null,
                new DatahubBusinessPartnerRestDto.CompanyRestDto("Test company"),
                new DatahubBusinessPartnerRestDto.AddressRestDto("Street", "1", "3000", "Bern", "CH"),
                "+41 58 462 00 00",
                "company@example.com",
                "de",
                List.of(new DatahubBusinessPartnerRestDto.RoleRestDto(EMK_CODE)));

        final BusinessPartner businessPartner = mapperUnderTest.toModel(dto);

        assertThat(businessPartner.getId()).isEqualTo("1000131412");
        assertThat(businessPartner.getName()).isEqualTo("Test company");
        assertThat(businessPartner.getAddressStreet()).isEqualTo("Street");
        assertThat(businessPartner.getAddressNumber()).isEqualTo("1");
        assertThat(businessPartner.getAddressZipCode()).isEqualTo("3000");
        assertThat(businessPartner.getAddressCity()).isEqualTo("Bern");
        assertThat(businessPartner.getAddressCountry()).isEqualTo("CH");
        assertThat(businessPartner.getPhoneNumber()).isEqualTo("+41 58 462 00 00");
        assertThat(businessPartner.getEmail()).isEqualTo("company@example.com");
        assertThat(businessPartner.getCorrespondenceLanguage()).isEqualTo("de");
    }

    @Test
    void givenPersonBusinessPartnerDto_whenToModel_thenMapPersonName() {
        final DatahubBusinessPartnerRestDto dto = new DatahubBusinessPartnerRestDto(
                "1000131417",
                "1",
                new DatahubBusinessPartnerRestDto.PersonRestDto("John", "Doe"),
                null,
                new DatahubBusinessPartnerRestDto.AddressRestDto(null, null, null, null, "CH"),
                null,
                null,
                null,
                null);

        assertThat(mapperUnderTest.toModel(dto).getName()).isEqualTo("John Doe");
    }

    @Test
    void givenUnsupportedBusinessPartnerType_whenToModel_thenThrowException() {
        final DatahubBusinessPartnerRestDto dto = new DatahubBusinessPartnerRestDto(
                "1000131418",
                "8",
                null,
                null,
                new DatahubBusinessPartnerRestDto.AddressRestDto(null, null, null, null, "CH"),
                null,
                null,
                null,
                null);

        assertThrows(IllegalStateException.class, () -> mapperUnderTest.toModel(dto));
    }
}
