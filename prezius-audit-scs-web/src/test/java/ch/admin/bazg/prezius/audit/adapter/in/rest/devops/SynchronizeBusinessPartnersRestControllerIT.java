package ch.admin.bazg.prezius.audit.adapter.in.rest.devops;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.SynchronizeBusinessPartnersUseCase;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class SynchronizeBusinessPartnersRestControllerIT extends ITBase {

    private static final String URL = "/devops-api/synchronize-business-partners";
    private static final SemanticApplicationRole ERROR_HANDLING_RETRY_ROLE = SemanticApplicationRole.builder()
            .system("prezius")
            .resource("errorhandling")
            .operation("retry")
            .build();

    private final MockMvc mockMvc;

    @MockitoBean
    private final SynchronizeBusinessPartnersUseCase synchronizeBusinessPartnersUseCase;

    @Test
    void givenRetryRole_whenSynchronizeBusinessPartners_thenSynchronizeAll() throws Exception {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(ERROR_HANDLING_RETRY_ROLE)
                .build();

        mockMvc.perform(put(URL).with(authentication(authenticationToken)))
                .andExpect(status().isOk());

        verify(synchronizeBusinessPartnersUseCase).synchronizeAll();
    }

    @Test
    void givenMissingRetryRole_whenSynchronizeBusinessPartners_thenReturnForbidden() throws Exception {
        final JeapAuthenticationToken authenticationToken = JeapAuthenticationTestTokenBuilder.create().build();

        mockMvc.perform(put(URL).with(authentication(authenticationToken)))
                .andExpect(status().isForbidden());
    }
}
