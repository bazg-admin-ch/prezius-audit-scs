package ch.admin.bazg.prezius.audit.adapter.out.kafka.notification;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.MessageSourceAutoConfiguration;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.MessageSource;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AuditSchedulingNotificationMessageSourceIT {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            .withConfiguration(AutoConfigurations.of(MessageSourceAutoConfiguration.class));

    @Test
    void givenApplicationConfiguration_whenResolvingSchedulingTexts_thenFindsAllLanguagesAndModes() {
        contextRunner.run(context -> {
            assertThat(context.getEnvironment().getProperty("spring.messages.basename"))
                    .isEqualTo("adapter.out.kafka.notification.notifications");
            final MessageSource messageSource = context.getBean(MessageSource.class);
            assertThat(messageSource).isInstanceOf(ResourceBundleMessageSource.class);
            for (final AuditSchedulingNotificationLanguage language : AuditSchedulingNotificationLanguage.values()) {
                final String prefix = "audit.scheduling.%s".formatted(language.getLocale().getLanguage());
                for (final String key : List.of(
                        "greeting",
                        "introduction",
                        "additional-information",
                        "signature",
                        "signature-office",
                        "link-title",
                        "date-range.subject",
                        "date-range.details",
                        "date-range.action",
                        "binding-request.subject",
                        "binding-request.details",
                        "binding-request.action",
                        "confirmation.subject",
                        "confirmation.range",
                        "confirmation.body",
                        "documents-requested.subject",
                        "documents-requested.body",
                        "reminder.subject",
                        "reminder.body")) {
                    assertThat(messageSource.getMessage("%s.%s".formatted(prefix, key), null, language.getLocale()))
                            .isNotBlank();
                }
            }
        });
    }
}
