package ch.admin.bazg.prezius.audit.adapter.out.rest.datahub;

import ch.admin.bit.jeap.security.restclient.JeapOAuth2RestClientBuilderFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
@RequiredArgsConstructor
@Profile("!datahub-mock")
class DatahubBusinessPartnerRestClientConfig {

    private final DatahubBusinessPartnerRestProperties datahubBusinessPartnerRestProperties;
    private final JeapOAuth2RestClientBuilderFactory restClientBuilderFactory;

    @Bean
    @Qualifier
    public RestClient datahubBusinessPartnerRestClient() {
        final JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(Duration.ofSeconds(10));

        return restClientBuilderFactory
                .createForClientRegistryId(datahubBusinessPartnerRestProperties.clientId())
                .requestFactory(requestFactory)
                .baseUrl(datahubBusinessPartnerRestProperties.apiUrl())
                .build();
    }
}
