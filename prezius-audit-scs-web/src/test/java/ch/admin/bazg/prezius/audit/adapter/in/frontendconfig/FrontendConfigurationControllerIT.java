package ch.admin.bazg.prezius.audit.adapter.in.frontendconfig;

import ch.admin.bazg.prezius.audit.common.ITBase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class FrontendConfigurationControllerIT extends ITBase {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getAuthConfiguration_whenRequestIsValid_thenReturnAuditFrontendConfiguration() throws Exception {
        mockMvc.perform(get("/ui-api/configuration/auth"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationUrl", is("http://localhost:4265/")))
                .andExpect(jsonPath("$.pamsAppId", is("someAppId")))
                .andExpect(jsonPath("$.useAutoLogin", is(false)));
    }
}
