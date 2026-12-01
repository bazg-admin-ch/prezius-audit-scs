package ch.admin.bazg.prezius.audit.adapter.in.rest.ui;

import ch.admin.bazg.prezius.audit.application.ports.in.query.GetEligibleBusinessPartnersQuery;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.CreateManualAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.DeleteAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseCannotBeDeletedException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.BusinessPartnerNotEligibleForAuditException;
import ch.admin.bazg.prezius.audit.domain.exception.BusinessPartnerNotFoundException;
import ch.admin.bazg.prezius.audit.domain.valueobject.LegalBasis;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class ManualAuditCaseRestControllerIT extends ITBase {

    private static final String CREATE = "/ui-api/manual-audit-cases";
    private static final String ELIGIBLE = "/ui-api/audit-cases/eligible-business-partners";
    private static final UUID ID = UUID.fromString("11111111-1111-4111-8111-111111111111");

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private CreateManualAuditCaseUseCase createUseCase;
    @MockitoBean
    private GetEligibleBusinessPartnersQuery query;
    @MockitoBean
    private DeleteAuditCaseUseCase deleteUseCase;

    @Test
    void givenEmployeeCreateRole_whenCreateManualAuditCase_thenReturnsCreatedCaseId() throws Exception {
        when(createUseCase.create(any())).thenReturn(ID);
        mockMvc.perform(createRequest().with(authentication(token("create", false))))
                .andExpect(status().isCreated())
                .andExpect(content().json("{\"id\":\"" + ID + "\"}", JsonCompareMode.STRICT));
        verify(createUseCase).create(new CreateManualAuditCaseUseCase.Input("1000131412", LegalBasis.GWG));
    }

    @Test
    void givenEmployeeReadRole_whenGetEligibleBusinessPartners_thenReturnsCompletePartnerList() throws Exception {
        when(query.getEligibleBusinessPartners()).thenReturn(List.of(
                new GetEligibleBusinessPartnersQuery.EligibleBusinessPartner("1000131412", "Gold AG")));
        mockMvc.perform(get(ELIGIBLE).with(authentication(token("read", false))))
                .andExpect(status().isOk())
                .andExpect(content().json("[{\"businessPartnerId\":\"1000131412\",\"name\":\"Gold AG\"}]", JsonCompareMode.STRICT));
    }

    @Test
    void givenEmployeeDeleteRole_whenDeleteManualAuditCase_thenReturnsNoContent() throws Exception {
        mockMvc.perform(delete(CREATE + "/" + ID).with(authentication(token("delete", false))))
                .andExpect(status().isNoContent()).andExpect(content().string(""));
        verify(deleteUseCase).delete(ID);
    }

    @ParameterizedTest
    @ValueSource(strings = {"read", "create", "delete"})
    void givenMissingOperationRole_whenCallingManualAuditEndpoint_thenReturnsForbidden(final String operation) throws Exception {
        mockMvc.perform(request(operation).with(authentication(JeapAuthenticationTestTokenBuilder.create().build())))
                .andExpect(status().isForbidden());
        verifyNoInteractions(createUseCase, query, deleteUseCase);
    }

    @ParameterizedTest
    @ValueSource(strings = {"read", "create", "delete"})
    void givenPartnerScopedRole_whenCallingManualAuditEndpoint_thenReturnsForbidden(final String operation) throws Exception {
        mockMvc.perform(request(operation).with(authentication(token(operation, true))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(createUseCase, query, deleteUseCase);
    }

    @Test
    void givenIneligibleBusinessPartner_whenCreateManualAuditCase_thenReturnsUnprocessableEntityWithMessage() throws Exception {
        when(createUseCase.create(any())).thenThrow(new BusinessPartnerNotEligibleForAuditException("1000131412"));
        mockMvc.perform(createRequest().with(authentication(token("create", false))))
                .andExpect(status().is(422))
                .andExpect(content().string("[BUSINESS_LOGIC] Business partner 1000131412 is not eligible for a manual audit"));
    }

    @Test
    void givenUnknownBusinessPartner_whenCreateManualAuditCase_thenReturnsNotFound() throws Exception {
        when(createUseCase.create(any())).thenThrow(new BusinessPartnerNotFoundException("1000131412"));
        mockMvc.perform(createRequest().with(authentication(token("create", false)))).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"businessPartnerId\":\"1000131412\"}", "{\"legalBasis\":\"GWG\"}",
            "{\"businessPartnerId\":\"1000131412\",\"legalBasis\":\"INVALID\"}"})
    void givenInvalidCreateInput_whenCreateManualAuditCase_thenReturnsBadRequest(final String body) throws Exception {
        mockMvc.perform(post(CREATE).contentType(MediaType.APPLICATION_JSON).content(body)
                        .with(authentication(token("create", false))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(createUseCase);
    }

    @Test
    void givenSchedulingOrApplicationOrigin_whenDeleteManualAuditCase_thenReturnsConflict() throws Exception {
        doThrow(new AuditCaseCannotBeDeletedException(ID)).when(deleteUseCase).delete(ID);
        mockMvc.perform(delete(CREATE + "/" + ID).with(authentication(token("delete", false))))
                .andExpect(status().isConflict());
    }

    @Test
    void givenUnknownCase_whenDeleteManualAuditCase_thenReturnsNotFound() throws Exception {
        doThrow(new AuditCaseNotFoundException(ID)).when(deleteUseCase).delete(ID);
        mockMvc.perform(delete(CREATE + "/" + ID).with(authentication(token("delete", false))))
                .andExpect(status().isNotFound()).andExpect(content().string(""));
    }

    @Test
    void givenInvalidAuditUuid_whenDeleteManualAuditCase_thenReturnsBadRequestWithoutCallingUseCase() throws Exception {
        mockMvc.perform(delete(CREATE + "/invalid-uuid").with(authentication(token("delete", false))))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(deleteUseCase);
    }

    private MockHttpServletRequestBuilder request(final String operation) {
        return switch (operation) {
            case "read" -> get(ELIGIBLE);
            case "create" -> createRequest();
            case "delete" -> delete(CREATE + "/" + ID);
            default -> throw new IllegalArgumentException(operation);
        };
    }

    private MockHttpServletRequestBuilder createRequest() {
        return post(CREATE).contentType(MediaType.APPLICATION_JSON)
                .content("{\"businessPartnerId\":\"1000131412\",\"legalBasis\":\"GWG\"}");
    }

    private JeapAuthenticationToken token(final String operation, final boolean partnerScoped) {
        final SemanticApplicationRole role = SemanticApplicationRole.builder()
                .system("prezius").resource("auditcase").operation(operation).build();
        return partnerScoped
                ? JeapAuthenticationTestTokenBuilder.create().withBusinessPartnerRoles("1000131412", role).build()
                : JeapAuthenticationTestTokenBuilder.create().withUserRoles(role).build();
    }
}
