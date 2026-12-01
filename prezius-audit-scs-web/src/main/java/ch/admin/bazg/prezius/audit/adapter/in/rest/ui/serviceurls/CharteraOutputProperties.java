package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.serviceurls;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;

@Validated
@ConfigurationProperties(prefix = "adapter.chartera-output")
record CharteraOutputProperties(@NotNull URI uiBaseUrl) {

    @AssertTrue(message = "Chartera Output base URL must be an absolute HTTP(S) URL without credentials, query or fragment")
    public boolean isValidBaseUrl() {
        return uiBaseUrl != null && (
                ("http".equalsIgnoreCase(uiBaseUrl.getScheme()) || "https".equalsIgnoreCase(uiBaseUrl.getScheme()))
                        && uiBaseUrl.getHost() != null
                        && uiBaseUrl.getUserInfo() == null
                        && uiBaseUrl.getRawQuery() == null
                        && uiBaseUrl.getRawFragment() == null);
    }
}
