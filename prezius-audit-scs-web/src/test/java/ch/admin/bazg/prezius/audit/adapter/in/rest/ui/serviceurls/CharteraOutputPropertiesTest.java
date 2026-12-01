package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.serviceurls;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

class CharteraOutputPropertiesTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(PropertiesConfig.class);

    @Test
    void givenNoCharteraUrl_whenStartingContext_thenValidationPreventsStartup() {
        contextRunner.run(context -> assertThat(context).hasFailed());
    }

    @ParameterizedTest
    @ValueSource(strings = {"https://chartera.example.test", "http://localhost:8085/"})
    void givenAbsoluteCharteraUrl_whenStartingContext_thenPropertiesBind(final String baseUrl) {
        contextRunner.withPropertyValues("adapter.chartera-output.ui-base-url=" + baseUrl).run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(CharteraOutputProperties.class).uiBaseUrl()).hasToString(baseUrl);
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"/relative", "javascript:alert(1)", "https://user:password@example.test",
            "https://example.test?query=value", "https://example.test#fragment"})
    void givenInvalidCharteraUrl_whenStartingContext_thenValidationPreventsStartup(final String baseUrl) {
        contextRunner.withPropertyValues("adapter.chartera-output.ui-base-url=" + baseUrl)
                .run(context -> assertThat(context).hasFailed());
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(CharteraOutputProperties.class)
    static class PropertiesConfig {
    }
}
