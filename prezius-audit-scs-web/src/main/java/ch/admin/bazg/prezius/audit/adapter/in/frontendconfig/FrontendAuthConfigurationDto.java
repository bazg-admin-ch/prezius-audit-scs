package ch.admin.bazg.prezius.audit.adapter.in.frontendconfig;

import lombok.Builder;

import java.util.List;

@Builder
record FrontendAuthConfigurationDto(
        String applicationUrl,
        String logoutRedirectUri,
        boolean mockPams,
        String pamsAppId,
        String pamsEnvironment,
        List<String> tokenAwarePatterns,
        String authority,
        String redirectUrl,
        String clientId,
        boolean useAutoLogin
) {
}
