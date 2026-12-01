package ch.admin.bazg.prezius.audit.adapter.in.frontendconfig;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.util.List;

/**
 * Configuration properties that will be forwarded to the UI
 *
 * @param authority Authentication server to be used.
 * @param applicationUrl URL of the application for the redirect URI after a login.
 * @param logoutRedirectUri URL to go to after a logout.
 * @param mockPams Should PAMS mock be used.
 * @param pamsAppId PAMS application identifier.
 * @param pamsEnvironment PAMS environment to be used.
 * @param tokenAwarePattern List of backends where a token shall be sent.
 * @param clientId OIDC client id.
 * @param silentRenew Should silent renew be used.
 * @param systemName Default system name for the authorization filter.
 * @param renewUserInfoAfterTokenRenew Should new claims be submitted after a token was renewed.
 * @param tokenAwarePatterns List of backends where a token shall be sent.
 * @param useAutoLogin Whether to log in automatically.
 */
@ConfigurationProperties(prefix = "frontend.auth")
@Validated
record FrontendAuthProperties(
        URI authority,
        @NotNull URI applicationUrl,
        @NotNull URI logoutRedirectUri,
        boolean mockPams,
        @NotEmpty String pamsAppId,
        @NotNull String pamsEnvironment,
        List<String> tokenAwarePattern,
        @NotNull String clientId,
        boolean silentRenew,
        @NotNull String systemName,
        boolean renewUserInfoAfterTokenRenew,
        List<String> tokenAwarePatterns,
        boolean useAutoLogin
) {
}
