package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.serviceurls;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.util.stream.Stream;

@ConfigurationProperties(prefix = "prezius-urls")
@Validated
record PreziusServicesUrlProperties(
        @NotNull URI registerServiceRootUrl,
        @NotNull URI applicationServiceRootUrl,
        @NotNull URI matchmakingServiceRootUrl,
        @NotNull URI billingServiceRootUrl,
        @NotNull URI reportingServiceRootUrl,
        @NotNull URI orderServiceRootUrl,
        @NotNull URI analysisServiceRootUrl,
        @NotNull URI inputServiceRootUrl
) {
    @AssertTrue(message = "All service URLs must be absolute HTTP(S) URLs")
    public boolean isValidServiceUrls() {
        return Stream.of(
                        registerServiceRootUrl,
                        applicationServiceRootUrl,
                        matchmakingServiceRootUrl,
                        billingServiceRootUrl,
                        reportingServiceRootUrl,
                        orderServiceRootUrl,
                        analysisServiceRootUrl,
                        inputServiceRootUrl)
                .allMatch(PreziusServicesUrlProperties::isHttpUrl);
    }

    private static boolean isHttpUrl(final URI url) {
        return url != null
                && ("http".equalsIgnoreCase(url.getScheme()) || "https".equalsIgnoreCase(url.getScheme()))
                && url.getHost() != null;
    }
}
