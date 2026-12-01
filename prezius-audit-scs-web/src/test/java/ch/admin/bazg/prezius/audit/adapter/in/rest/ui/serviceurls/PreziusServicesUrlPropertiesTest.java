package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.serviceurls;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class PreziusServicesUrlPropertiesTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesConfig.class)
            .withPropertyValues(
                    "prezius-urls.register-service-root-url=https://example.org/register/",
                    "prezius-urls.matchmaking-service-root-url=https://example.org/matchmaking/",
                    "prezius-urls.billing-service-root-url=https://example.org/billing/",
                    "prezius-urls.reporting-service-root-url=https://example.org/reporting/",
                    "prezius-urls.order-service-root-url=https://example.org/order/",
                    "prezius-urls.analysis-service-root-url=https://example.org/analysis/");

    @Test
    void givenAllServiceUrls_whenStartingContext_thenPropertiesBind() {
        contextRunner.withPropertyValues(
                        "prezius-urls.application-service-root-url=https://example.org/application/",
                        "prezius-urls.input-service-root-url=https://example.org/input/")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBean(PreziusServicesUrlProperties.class).applicationServiceRootUrl())
                            .hasToString("https://example.org/application/");
                    assertThat(context.getBean(PreziusServicesUrlProperties.class).inputServiceRootUrl())
                            .hasToString("https://example.org/input/");
                });
    }

    @Test
    void givenMissingApplicationServiceUrl_whenStartingContext_thenValidationPreventsStartup() {
        contextRunner.withPropertyValues("prezius-urls.input-service-root-url=https://example.org/input/")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void givenMissingInputServiceUrl_whenStartingContext_thenValidationPreventsStartup() {
        contextRunner.withPropertyValues("prezius-urls.application-service-root-url=https://example.org/application/")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void givenRelativeServiceUrl_whenStartingContext_thenValidationPreventsStartup() {
        contextRunner.withPropertyValues(
                        "prezius-urls.application-service-root-url=https://example.org/application/",
                        "prezius-urls.input-service-root-url=https://example.org/input/",
                        "prezius-urls.register-service-root-url=register/")
                .run(context -> assertThat(context).hasFailed());
    }

    @ParameterizedTest
    @ValueSource(strings = {"input/", "ftp://example.org/input/"})
    void givenInvalidInputServiceUrl_whenStartingContext_thenValidationPreventsStartup(final String inputUrl) {
        contextRunner.withPropertyValues(
                        "prezius-urls.application-service-root-url=https://example.org/application/",
                        "prezius-urls.input-service-root-url=" + inputUrl)
                .run(context -> assertThat(context).hasFailed());
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(PreziusServicesUrlProperties.class)
    static class PropertiesConfig {
    }
}
