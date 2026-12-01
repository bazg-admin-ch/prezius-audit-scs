package ch.admin.bazg.prezius.audit.adapter.out.rest.register;

import ch.admin.bazg.prezius.register.publicapi.client.ApiClient;
import ch.admin.bazg.prezius.register.publicapi.client.api.ActiveRegistrationsPublicApiApi;
import ch.admin.bit.jeap.security.restclient.JeapOAuth2RestClientBuilderFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
@RequiredArgsConstructor
class RegisterApiClientConfig {

    private final JeapOAuth2RestClientBuilderFactory restClientBuilderFactory;
    private final RegisterApiRestProperties properties;

    @Bean
    ApiClient registerApiClient() {
        final JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory();
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        final RestClient restClient = restClientBuilderFactory.createForClientRegistryId(properties.clientId())
                .requestFactory(requestFactory)
                .build();
        final ApiClient apiClient = new ApiClient(restClient);
        apiClient.setBasePath(properties.apiUrl());
        return apiClient;
    }

    @Bean
    ActiveRegistrationsPublicApiApi activeRegistrationsPublicApiApi() {
        return new ActiveRegistrationsPublicApiApi(registerApiClient());
    }
}
