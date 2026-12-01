package ch.admin.bazg.prezius.audit.adapter.out.rest.register;

import au.com.dius.pact.consumer.dsl.PactBuilder;
import au.com.dius.pact.consumer.dsl.PactDslJsonArray;
import au.com.dius.pact.consumer.junit.MockServerConfig;
import au.com.dius.pact.consumer.junit5.PactConsumerTest;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationContext;
import ch.admin.bit.jeap.security.test.client.MockJeapOAuth2RestClientBuilderFactory;
import ch.admin.bit.jeap.security.test.client.configuration.JeapOAuth2IntegrationTestClientConfiguration;
import ch.admin.bit.jeap.security.test.jws.JwsBuilderFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.platform.commons.annotation.Testable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@SpringBootTest
@PactConsumerTest
@PactTestFor(pactVersion = PactSpecVersion.V4, providerName = "bazg-prezius-register-scs")
@MockServerConfig(hostInterface = "localhost", port = "8889")
@Import(JeapOAuth2IntegrationTestClientConfiguration.class)
class RegisterServicePactConsumerTest {

    private static final String TYPES = "MELTERS_LICENCE,ASSAYER_LICENCE,ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING";
    private static final String PATH = "/prezius-register/public-api/active-registrations/business-partner-ids";

    @Autowired
    private RegisterServicePublicRestApiAdapter adapter;
    @Autowired
    private MockJeapOAuth2RestClientBuilderFactory restClientBuilderFactory;
    private String token;

    @BeforeEach
    void setUp(@Autowired final JwsBuilderFactory jwsBuilderFactory) {
        token = jwsBuilderFactory.createValidForFixedLongPeriodBuilder("prezius-audit-scs", JeapAuthenticationContext.SYS)
                .withUserRoles(SemanticApplicationRole.builder().system("prezius").resource("registration").operation("read").build())
                .build().serialize();
    }

    @Pact(provider = "bazg-prezius-register-scs", consumer = "bazg-prezius-audit-scs")
    @Testable
    private V4Pact eligibleBusinessPartnerIds(final PactBuilder builder) {
        return builder.given("Business partners with active audit-eligible registrations exist")
                .expectsToReceiveHttpInteraction("A GET request for business partners with active audit-eligible registrations",
                        interaction -> interaction.withRequest(request -> request.method("GET").path(PATH)
                                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                                        .queryParameter("registrationDetailTypes", TYPES))
                                .willRespondWith(response -> response.status(200).header("Content-Type", "application/json")
                                        .body(new PactDslJsonArray().stringType("1000131412"))))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "eligibleBusinessPartnerIds")
    void givenTechnicalRegistrationReadRole_whenQueryEligiblePartners_thenReturnsStringIdsUsingPublishedContract() {
        restClientBuilderFactory.getAuthTokenProvider().setAuthToken(token);

        assertThat(adapter.findByRegistrationDetailTypes(List.of(LicenceType.MELTERS_LICENCE, LicenceType.ASSAYER_LICENCE,
                LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING))).containsExactly("1000131412");
    }
}
