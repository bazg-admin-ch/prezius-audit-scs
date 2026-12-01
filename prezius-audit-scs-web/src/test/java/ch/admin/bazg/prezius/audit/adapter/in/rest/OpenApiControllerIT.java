package ch.admin.bazg.prezius.audit.adapter.in.rest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class OpenApiControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getApiDocs_whenRequested_thenReturnOpenApiDocument() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").isNotEmpty())
                .andExpect(jsonPath("$.info.title").value("Prezius Audit Service API"));
    }

    @Test
    void givenDevOpsApiGroup_whenGetApiDocs_thenContainSynchronizationEndpoint() throws Exception {
        mockMvc.perform(get("/api-docs/{group}", "DevOps API"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/devops-api/synchronize-business-partners']").exists());
    }

    @Test
    void givenUiApiGroup_whenGetApiDocs_thenUseGlobalOidcSecurity() throws Exception {
        mockMvc.perform(get("/api-docs/{group}", "UI API"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.OIDC").exists())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth").doesNotExist())
                .andExpect(jsonPath("$.security[0].OIDC").isArray())
                .andExpect(jsonPath("$.paths['/ui-api/audit-cases/{auditCaseId}'].get.security").doesNotExist());
    }
}
