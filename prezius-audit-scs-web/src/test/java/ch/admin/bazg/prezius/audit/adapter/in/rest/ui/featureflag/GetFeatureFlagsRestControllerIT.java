package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.featureflag;

import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import ch.admin.bit.jeap.security.test.resource.configuration.JeapOAuth2IntegrationTestResourceConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(JeapOAuth2IntegrationTestResourceConfiguration.class)
class GetFeatureFlagsRestControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void get_whenAuthenticated_thenReturnFeatureStates() throws Exception {
        mockMvc.perform(get("/ui-api/features")
                        .with(SecurityMockMvcRequestPostProcessors.authentication(
                                JeapAuthenticationTestTokenBuilder.create().build())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.PREZIUS_TEST_FEATURE_FLAG").value(true));
    }

    @Test
    void get_whenNotAuthenticated_thenReturnUnauthorized() throws Exception {
        mockMvc.perform(get("/ui-api/features"))
                .andExpect(status().isUnauthorized());
    }
}
