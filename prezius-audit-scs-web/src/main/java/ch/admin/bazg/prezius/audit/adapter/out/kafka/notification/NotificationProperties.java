package ch.admin.bazg.prezius.audit.adapter.out.kafka.notification;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "adapter.notification")
@Validated
record NotificationProperties(
        @NotNull Integer applicationId,
        @NotBlank String businessPartnerProfileGroup,
        @NotBlank String auditCaseUrl) {
}
