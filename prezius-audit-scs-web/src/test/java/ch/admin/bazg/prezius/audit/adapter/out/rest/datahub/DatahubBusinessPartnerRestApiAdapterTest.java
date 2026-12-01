package ch.admin.bazg.prezius.audit.adapter.out.rest.datahub;

import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class DatahubBusinessPartnerRestApiAdapterTest {

    private static final String EMK_CODE = "ZKH16";

    private MockWebServer mockWebServer;
    private DataHubBusinessPartnerRestApiAdapter adapterUnderTest;

    @BeforeEach
    void setUp() throws Exception {
        mockWebServer = new MockWebServer();
        mockWebServer.start();
        final DatahubBusinessPartnerRestProperties properties = new DatahubBusinessPartnerRestProperties(
                "datahub-client",
                mockWebServer.url("/").toString(),
                EMK_CODE);
        adapterUnderTest = new DataHubBusinessPartnerRestApiAdapter(
                RestClient.builder().baseUrl(properties.apiUrl()).build(),
                properties,
                new DatahubBusinessPartnerRestDtoMapperImpl());
    }

    @AfterEach
    void tearDown() throws Exception {
        mockWebServer.shutdown();
    }

    @Test
    void givenBusinessPartnersFromDatahub_whenGetAll_thenReturnMappedBusinessPartners() throws Exception {
        mockWebServer.enqueue(jsonResponse("""
                [{
                  "id": "1000131412",
                  "businessPartnerType": "2",
                  "company": {"name": "Test company"},
                  "address": {"street": "Street", "number": "1", "zipCode": "3000", "city": "Bern", "country": "CH"},
                  "phoneNumber": "+41 58 462 00 00",
                  "email": "company@example.com",
                  "correspondenceLanguage": "de",
                  "roles": [{"businessId": "ZKH16"}]
                }]
                """));

        final List<BusinessPartner> businessPartners = adapterUnderTest.getAll();
        final RecordedRequest request = mockWebServer.takeRequest();

        assertThat(request.getMethod()).isEqualTo("GET");
        assertThat(request.getPath()).isEqualTo("/with-role/ZKH16");
        assertThat(businessPartners).singleElement().satisfies(businessPartner -> {
            assertThat(businessPartner.getId()).isEqualTo("1000131412");
            assertThat(businessPartner.getName()).isEqualTo("Test company");
        });
    }

    @Test
    void givenBusinessPartnersFromDatahub_whenGetById_thenReturnPartnerWithConfiguredRole() throws Exception {
        mockWebServer.enqueue(jsonResponse("""
                [
                  {"id": "1000131412", "businessPartnerType": "2", "company": {"name": "Other company"},
                   "address": {"country": "CH"}, "roles": [{"businessId": "OTHER"}]},
                  {"id": "1000131412", "businessPartnerType": "2", "company": {"name": "Test company"},
                   "address": {"country": "CH"}, "roles": [{"businessId": "ZKH16"}]}
                ]
                """));

        final Optional<BusinessPartner> businessPartner = adapterUnderTest.getById("1000131412");
        final RecordedRequest request = mockWebServer.takeRequest();

        assertThat(request.getMethod()).isEqualTo("POST");
        assertThat(request.getPath()).isEqualTo("/?withRoles=true");
        assertThat(request.getBody().readUtf8()).isEqualTo("[\"1000131412\"]");
        assertThat(businessPartner).get().extracting(BusinessPartner::getName).isEqualTo("Test company");
    }

    @Test
    void givenNoBusinessPartnersFromDatahub_whenGetById_thenReturnEmpty() {
        mockWebServer.enqueue(jsonResponse("[]"));

        assertThat(adapterUnderTest.getById("1000131412")).isEmpty();
    }

    private MockResponse jsonResponse(final String body) {
        return new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(body);
    }
}
