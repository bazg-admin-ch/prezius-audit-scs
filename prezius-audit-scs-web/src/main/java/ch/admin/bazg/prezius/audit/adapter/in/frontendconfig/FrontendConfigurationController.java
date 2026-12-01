package ch.admin.bazg.prezius.audit.adapter.in.frontendconfig;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.info.BuildProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "FrontendConfigurationController",
     description = "Serves configuration information for the frontend as specified by Quadrel-Services/QdAuth.")
@RestController
@RequestMapping("/ui-api/configuration")
@RequiredArgsConstructor
class FrontendConfigurationController {

    @Autowired(required = false)
    private BuildProperties buildProperties;
    private final FrontendAuthProperties frontendAuthProperties;

    @GetMapping("/auth")
    public FrontendAuthConfigurationDto getConfiguration() {
        return FrontendAuthConfigurationDto.builder()
                .applicationUrl(frontendAuthProperties.applicationUrl().toString())
                .pamsEnvironment(frontendAuthProperties.pamsEnvironment())
                .logoutRedirectUri(frontendAuthProperties.logoutRedirectUri().toString())
                .mockPams(frontendAuthProperties.mockPams())
                .pamsAppId(frontendAuthProperties.pamsAppId())
                .tokenAwarePatterns(frontendAuthProperties.tokenAwarePatterns())
                .authority(frontendAuthProperties.authority().toString())
                .redirectUrl(frontendAuthProperties.applicationUrl().toString())
                .clientId(frontendAuthProperties.clientId())
                .useAutoLogin(frontendAuthProperties.useAutoLogin())
                .build();
    }

    @GetMapping("/version")
    public String getVersion() {
        return buildProperties != null ? buildProperties.getVersion() : null;
    }
}
