package ch.admin.bazg.prezius.audit.adapter.in.rest;

import ch.admin.bazg.prezius.audit.Application;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@OpenAPIDefinition(
        info = @Info(title = "Prezius Audit Service API"),
        security = {@SecurityRequirement(name = "OIDC")}
)
@Configuration
class OpenApiConfig {

    @Bean
    GroupedOpenApi devOpsApi() {
        return GroupedOpenApi.builder()
                .group("DevOps API")
                .pathsToMatch("/devops-api/**")
                .packagesToScan(this.getClass().getPackageName())
                .build();
    }

    @Bean
    GroupedOpenApi uiApi() {
        return GroupedOpenApi.builder()
                .group("UI API")
                .pathsToMatch("/ui-api/**")
                .packagesToScan(Application.class.getPackageName())
                .build();
    }
}
