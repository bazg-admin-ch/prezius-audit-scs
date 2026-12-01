package ch.admin.bazg.prezius.audit.adapter.out.rest.datahub;

import ch.admin.bazg.prezius.audit.application.ports.out.external.GetBusinessPartnersRemotePort;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Profile("datahub-mock")
@Service
@Slf4j
class GetBusinessPartnerRemotePortMock implements GetBusinessPartnersRemotePort {

    private static final List<BusinessPartner> SAMPLE_BPS = List.of(
            BusinessPartner.builder()
                           .id("1000131412")
                           .name("Altersheim Mels")
                           .addressStreet("Teststrasse")
                           .addressNumber("69")
                           .addressZipCode("3027")
                           .addressCity("Zollywood")
                           .addressCountry("CH")
                           .phoneNumber("+41 7891234567")
                           .email("metallo.prezioso@bazg.admin.ch")
                           .correspondenceLanguage("de")
                           .build(),
            BusinessPartner.builder()
                           .id("1000131417")
                           .name("BAUMET AG")
                           .addressStreet("Preziosostrasse")
                           .addressNumber("75")
                           .addressZipCode("3072")
                           .addressCity("Testcity")
                           .addressCountry("CH")
                           .phoneNumber("+41 7891234567")
                           .email("metallo.prezioso@bazg.admin.ch")
                           .correspondenceLanguage("de")
                           .build(),
            BusinessPartner.builder()
                           .id("1000131418")
                           .name("MET Asset Management Holding AG")
                           .addressStreet("Preziosostrasse")
                           .addressNumber("78")
                           .addressZipCode("8051")
                           .addressCity("Zurigo")
                           .addressCountry("CH")
                           .phoneNumber("+41 7891234567")
                           .email("metallo.prezioso@bazg.admin.ch")
                           .correspondenceLanguage("de")
                           .build(),
            BusinessPartner.builder()
                           .id("1000131419")
                           .name("Bricona met GmbH")
                           .addressStreet("Preziosostrasse")
                           .addressNumber("75")
                           .addressZipCode("3072")
                           .addressCity("Testcity")
                           .addressCountry("CH")
                           .phoneNumber("+41 7891234567")
                           .email("metallo.prezioso@bazg.admin.ch")
                           .correspondenceLanguage("it")
                           .build(),
            BusinessPartner.builder()
                           .id("1000131423")
                           .name("Verein Schlau")
                           .addressStreet("Preziosostrasse")
                           .addressNumber("75")
                           .addressZipCode("3072")
                           .addressCity("Testcity")
                           .addressCountry("CH")
                           .phoneNumber("+41 7891234567")
                           .email("metallo.prezioso@bazg.admin.ch")
                           .correspondenceLanguage("de")
                           .build(),
            BusinessPartner.builder()
                           .id("1000131422")
                           .name("Benita Edel")
                           .addressStreet("Preziosostrasse")
                           .addressNumber("75")
                           .addressZipCode("3072")
                           .addressCity("Testcity")
                           .addressCountry("CH")
                           .phoneNumber("+41 7891234567")
                           .email("metallo.prezioso@bazg.admin.ch")
                           .correspondenceLanguage("de")
                           .build(),
            BusinessPartner.builder()
                           .id("1000096366")
                           .name("Pinguin Test 1 CS")
                           .addressStreet("Preziosostrasse")
                           .addressNumber("75")
                           .addressZipCode("3072")
                           .addressCity("Testcity")
                           .addressCountry("CH")
                           .phoneNumber("+41 7891234567")
                           .email("metallo.prezioso@bazg.admin.ch")
                           .correspondenceLanguage("fr")
                           .build(),
            BusinessPartner.builder()
                           .id("1000096367")
                           .name("Pinguin Test 2 CS")
                           .addressStreet("Preziosostrasse")
                           .addressNumber("75")
                           .addressZipCode("3072")
                           .addressCity("Testcity")
                           .addressCountry("CH")
                           .phoneNumber("+41 7891234567")
                           .email("metallo.prezioso@bazg.admin.ch")
                           .correspondenceLanguage("de")
                           .build(),
            BusinessPartner.builder()
                           .id("1000096368")
                           .name("Pinguin Test 3 CS")
                           .addressStreet("Preziosostrasse")
                           .addressNumber("75")
                           .addressZipCode("3072")
                           .addressCity("Testcity")
                           .addressCountry("CH")
                           .phoneNumber("+41 7891234567")
                           .email("metallo.prezioso@bazg.admin.ch")
                           .correspondenceLanguage("de")
                           .build()
    );

    @PostConstruct
    void postConstruct() {
        log.info("Using {} implementation for {}", this.getClass().getSimpleName(), DataHubBusinessPartnerRestApiAdapter.class.getSimpleName());
    }

    @Override
    public List<BusinessPartner> getAll() {
        return SAMPLE_BPS;
    }

    @Override
    public Optional<BusinessPartner> getById(final String id) {
        return SAMPLE_BPS.stream()
                         .filter(businessPartner -> businessPartner.getId().equals(id))
                         .findFirst();
    }
}
