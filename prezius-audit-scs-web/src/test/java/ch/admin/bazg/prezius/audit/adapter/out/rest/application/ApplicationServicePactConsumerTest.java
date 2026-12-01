package ch.admin.bazg.prezius.audit.adapter.out.rest.application;

import au.com.dius.pact.consumer.dsl.PactBuilder;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.junit.MockServerConfig;
import au.com.dius.pact.consumer.junit5.PactConsumerTest;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationContext;
import ch.admin.bit.jeap.security.test.client.MockJeapOAuth2RestClientBuilderFactory;
import ch.admin.bit.jeap.security.test.client.configuration.JeapOAuth2IntegrationTestClientConfiguration;
import ch.admin.bit.jeap.security.test.jws.JwsBuilderFactory;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.platform.commons.annotation.Testable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest(properties = "logging.level.au.com.dius.pact=DEBUG")
@PactConsumerTest
@PactTestFor(pactVersion = PactSpecVersion.V4, providerName = "bazg-prezius-application-scs")
@MockServerConfig(hostInterface = "localhost", port = "8888")
@RequiredArgsConstructor(onConstructor_ = @Autowired)
@Import(JeapOAuth2IntegrationTestClientConfiguration.class)
@SuppressWarnings({"ConstantConditions", "SpringJavaInjectionPointsAutowiringInspection"})
final class ApplicationServicePactConsumerTest {

    private static final String CONSUMER = "bazg-prezius-audit-scs";
    private static final String PROVIDER = "bazg-prezius-application-scs";
    private static final String APPLICATION_ID = "719df86e-eb0f-4d9a-933d-68460e71e9ab";
    private static final String API_PATH = "/prezius-application/public-api/applications/%s";
    private static final String BUSINESS_PARTNER_ID = "test-bp-pact";
    private static final String APPLICATION_BUSINESS_ID = "application-business-id";
    private static final String SUBJECT_REGISTRATION_EXPIRES_ON = "2027-12-31";

    private final ApplicationServicePublicRestApiAdapter applicationServicePublicRestApiAdapter;
    private final MockJeapOAuth2RestClientBuilderFactory restClientBuilderFactory;

    private String token;

    @BeforeEach
    void init(@Autowired final JwsBuilderFactory jwsBuilderFactory) {
        final SemanticApplicationRole semanticApplicationRole = SemanticApplicationRole.builder()
                .system("prezius")
                .resource("application")
                .operation("read")
                .build();

        token = jwsBuilderFactory.createValidForFixedLongPeriodBuilder(
                        "prezius-audit-scs",
                        JeapAuthenticationContext.SYS)
                .withUserRoles(semanticApplicationRole)
                .build()
                .serialize();
    }

    @Pact(provider = PROVIDER, consumer = CONSUMER)
    @Testable
    private V4Pact getApplicationById(final PactBuilder builder) {
        final String path = API_PATH.formatted(APPLICATION_ID);
        return builder
                .given("An application with a pending audit exists with id %s".formatted(APPLICATION_ID))
                .expectsToReceiveHttpInteraction("A GET request to " + path, httpInteractionBuilder -> httpInteractionBuilder
                        .withRequest(httpRequestBuilder -> httpRequestBuilder
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                                .method(HttpMethod.GET.name())
                                .path(path))
                        .willRespondWith(httpResponseBuilder -> httpResponseBuilder
                                .status(200)
                                .header("content-type", "application/json")
                                .body(new PactDslJsonBody()
                                        .stringType("businessPartnerId", BUSINESS_PARTNER_ID)
                                        .stringType("registrationDetailType", "RESPONSIBILITY_MARK")
                                        .stringType("status", "APPROVED")
                                        .booleanType("auditPending", true)
                                        .stringType("businessId", APPLICATION_BUSINESS_ID)
                                        .stringType("submittedAt", "2026-09-02")
                                        .stringType("subjectRegistrationExpiresOn", SUBJECT_REGISTRATION_EXPIRES_ON)
                                        .stringType("applicationType", "RENEWAL")
                                        .asBody())))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "getApplicationById")
    void givenApplicationId_whenGetById_thenReturnMappedApplication() {
        restClientBuilderFactory.getAuthTokenProvider().setAuthToken(token);

        final var applicationData = applicationServicePublicRestApiAdapter.getById(UUID.fromString(APPLICATION_ID));

        assertThat(applicationData.auditPending()).isTrue();
        assertThat(applicationData.applicationBusinessId()).isEqualTo(APPLICATION_BUSINESS_ID);
        assertThat(applicationData.applicationType()).isEqualTo(ch.admin.bazg.prezius.audit.domain.valueobject.ApplicationType.RENEWAL);
        assertThat(applicationData.subjectRegistrationExpiresOn()).isEqualTo(LocalDate.parse(SUBJECT_REGISTRATION_EXPIRES_ON));
    }
}
