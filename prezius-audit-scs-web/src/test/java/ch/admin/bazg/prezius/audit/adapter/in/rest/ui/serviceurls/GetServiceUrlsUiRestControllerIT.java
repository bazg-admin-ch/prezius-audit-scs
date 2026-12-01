package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.serviceurls;

import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class GetServiceUrlsUiRestControllerIT extends ITBase {

    private static final String SERVICE_URLS_URL = "/ui-api/service-urls";
    private static final String EXPECTED_URLS = """
            {
              "preziusRegisterServiceBaseUrl": "http://localhost:4290/prezius-register/",
              "preziusApplicationServiceBaseUrl": "http://localhost:4297/prezius-application/",
              "preziusMatchmakingServiceBaseUrl": "http://localhost:4221/prezius-matchmaking/",
              "preziusBillingServiceBaseUrl": "http://localhost:4203/prezius-billing/",
              "preziusReportingServiceBaseUrl": "http://localhost:4206/prezius-reporting/",
              "preziusOrderServiceBaseUrl": "http://localhost:4200/prezius-order/",
              "preziusAnalysisServiceBaseUrl": "http://localhost:4269/prezius-analysis/",
              "preziusInputServiceBaseUrl": "http://localhost:4205/prezius-input/",
              "charteraOutputBaseUrl": "https://chartera.example.test"
            }
            """;

    private final MockMvc mockMvc;

    @Test
    void givenAnonymousClient_whenGettingServiceUrls_thenReturnsCompleteNavigationUrls() throws Exception {
        mockMvc.perform(get(SERVICE_URLS_URL))
                .andExpect(status().isOk())
                .andExpect(content().json(EXPECTED_URLS, JsonCompareMode.STRICT));
    }

    @Test
    void givenAuthenticatedClientWithoutAuditRole_whenGettingServiceUrls_thenReturnsCompleteNavigationUrls()
            throws Exception {
        mockMvc.perform(get(SERVICE_URLS_URL)
                        .with(authentication(JeapAuthenticationTestTokenBuilder.create().build())))
                .andExpect(status().isOk())
                .andExpect(content().json(EXPECTED_URLS, JsonCompareMode.STRICT));
    }
}
