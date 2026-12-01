package ch.admin.bazg.prezius.audit.adapter.out.rest.register;

import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.register.publicapi.client.ApiClient;
import ch.admin.bazg.prezius.register.publicapi.client.api.ActiveRegistrationsPublicApiApi;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.ResourceAccessException;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegisterServicePublicRestApiAdapterTest {

    private static final List<LicenceType> TYPES = List.of(LicenceType.MELTERS_LICENCE,
            LicenceType.ASSAYER_LICENCE, LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING);
    private MockWebServer server;
    private RegisterServicePublicRestApiAdapter adapter;

    @BeforeEach
    void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        final JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(Duration.ofSeconds(3));
        final ApiClient client = new ApiClient(RestClient.builder().requestFactory(requestFactory)
                .defaultHeader("Authorization", "Bearer test-token").build());
        client.setBasePath(server.url("/prezius-register").toString());
        adapter = new RegisterServicePublicRestApiAdapter(new ActiveRegistrationsPublicApiApi(client));
    }

    @AfterEach
    void tearDown() throws Exception {
        server.shutdown();
    }

    @Test
    void givenEligibleIds_whenQueryRegister_thenUsesPublishedClientWithCsvTypesAndReturnsStrings() throws Exception {
        server.enqueue(json("[\"1000131412\",\"1000000001\"]"));
        assertThat(adapter.findByRegistrationDetailTypes(TYPES)).containsExactly("1000131412", "1000000001");
        final RecordedRequest request = server.takeRequest(5, TimeUnit.SECONDS);
        assertThat(request).isNotNull();
        assertThat(request.getMethod()).isEqualTo("GET");
        assertThat(request.getRequestUrl().encodedPath()).isEqualTo("/prezius-register/public-api/active-registrations/business-partner-ids");
        assertThat(request.getRequestUrl().queryParameterValues("registrationDetailTypes")).containsExactly(
                "MELTERS_LICENCE,ASSAYER_LICENCE,ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING");
        assertThat(request.getHeader("Authorization")).isEqualTo("Bearer test-token");
    }

    @Test
    void givenNoEligibleIds_whenQueryRegister_thenReturnsEmptyList() {
        server.enqueue(json("[]"));
        assertThat(adapter.findByRegistrationDetailTypes(TYPES)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 403, 500, 503})
    void givenFailedProviderResponse_whenQueryRegister_thenPropagatesClientFailure(final int status) {
        server.enqueue(new MockResponse().setResponseCode(status));
        assertThatThrownBy(() -> adapter.findByRegistrationDetailTypes(TYPES))
                .isInstanceOfSatisfying(RestClientResponseException.class,
                        exception -> assertThat(exception.getStatusCode().value()).isEqualTo(status));
    }

    @Test
    void givenProviderIds_whenQueryRegister_thenReturnsIdsWithoutLocalValidation() {
        server.enqueue(json("[null,\"not-an-id\"]"));
        assertThat(adapter.findByRegistrationDetailTypes(TYPES)).containsExactly(null, "not-an-id");
    }

    @Test
    void givenInvalidJson_whenQueryRegister_thenPropagatesClientFailure() {
        server.enqueue(json("invalid-json"));
        assertThatThrownBy(() -> adapter.findByRegistrationDetailTypes(TYPES))
                .isInstanceOf(RestClientException.class);
    }

    @Test
    void givenUnreachableProvider_whenQueryRegister_thenPropagatesClientFailure() throws Exception {
        server.shutdown();
        assertThatThrownBy(() -> adapter.findByRegistrationDetailTypes(TYPES))
                .isInstanceOf(ResourceAccessException.class);
    }

    private MockResponse json(final String body) {
        return new MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(body);
    }
}
