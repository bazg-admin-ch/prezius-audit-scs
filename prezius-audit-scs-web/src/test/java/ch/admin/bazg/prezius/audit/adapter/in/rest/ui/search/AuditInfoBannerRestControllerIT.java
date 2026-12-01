package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.search;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.ResolveInfobannerUseCase;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class AuditInfoBannerRestControllerIT extends ITBase {

    private static final UUID AUDIT_ID = UUID.randomUUID();
    private static final String URL = "/ui-api/audit-cases/" + AUDIT_ID + "/info-banner";
    private final MockMvc mockMvc;
    @MockitoBean
    private final ResolveInfobannerUseCase useCase;

    @ParameterizedTest
    @EnumSource(AuditInfoBannerKey.class)
    void givenEmployeeReadRole_whenGettingBanner_thenMapsCompleteResponseAndInput(final AuditInfoBannerKey key) throws Exception {
        when(useCase.process(any())).thenReturn(new ResolveInfobannerUseCase.Output(List.of(key)));

        mockMvc.perform(get(URL).with(authentication(employeeToken())))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"bannerKeys\":[\"" + key.name() + "\"]}", JsonCompareMode.STRICT));
        verify(useCase).process(argThat(input -> AUDIT_ID.equals(input.auditCaseId())
                && input.authenticatedActorType() == ActorType.EMPLOYEE_EMK && input.allowedBusinessPartnerId() == null));
    }

    @Test
    void givenPartnerReadRoleAndNoBanner_whenGettingBanner_thenReturnsEmptyResponseAndPartnerScope() throws Exception {
        when(useCase.process(any())).thenReturn(new ResolveInfobannerUseCase.Output(List.of()));
        final JeapAuthenticationToken token = JeapAuthenticationTestTokenBuilder.create()
                .withBusinessPartnerRoles("bp-1", readRole()).build();

        mockMvc.perform(get(URL).with(authentication(token)))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"bannerKeys\": []}", JsonCompareMode.STRICT));
        verify(useCase).process(argThat(input -> AUDIT_ID.equals(input.auditCaseId())
                && input.authenticatedActorType() == ActorType.BUSINESS_PARTNER
                && "bp-1".equals(input.allowedBusinessPartnerId())));
    }

    @ParameterizedTest
    @EnumSource(value = AuditInfoBannerKey.class, names = {"INITIAL_DOCUMENTS_REQUIRED", "AUDIT_ONGOING"})
    void given_partner_read_role_when_getting_banner_then_returns_complete_response_and_partner_scope(
            final AuditInfoBannerKey key) throws Exception {
        when(useCase.process(any())).thenReturn(new ResolveInfobannerUseCase.Output(List.of(key)));
        final JeapAuthenticationToken token = JeapAuthenticationTestTokenBuilder.create()
                .withBusinessPartnerRoles("bp-1", readRole()).build();

        mockMvc.perform(get(URL).with(authentication(token)))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"bannerKeys\":[\"" + key.name() + "\"]}", JsonCompareMode.STRICT));
        verify(useCase).process(argThat(input -> AUDIT_ID.equals(input.auditCaseId())
                && input.authenticatedActorType() == ActorType.BUSINESS_PARTNER
                && "bp-1".equals(input.allowedBusinessPartnerId())));
    }

    @Test
    void givenMultipleEmployeeBanners_whenGettingBanners_thenPreservesAllKeysAndOrder() throws Exception {
        when(useCase.process(any())).thenReturn(new ResolveInfobannerUseCase.Output(List.of(
                AuditInfoBannerKey.DOCUMENTS_REQUIRED, AuditInfoBannerKey.UPLOAD_REPORT)));

        mockMvc.perform(get(URL).with(authentication(employeeToken())))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"bannerKeys\":[\"DOCUMENTS_REQUIRED\",\"UPLOAD_REPORT\"]}", JsonCompareMode.STRICT));
    }

    @Test
    void givenMissingOrWrongRole_whenGettingBanner_thenReturnsForbiddenWithoutCallingUseCase() throws Exception {
        mockMvc.perform(get(URL).with(authentication(JeapAuthenticationTestTokenBuilder.create().build())))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(URL).with(authentication(JeapAuthenticationTestTokenBuilder.create()
                        .withUserRoles(SemanticApplicationRole.builder().system("prezius")
                                .resource("auditcase").operation("update").build()).build())))
                .andExpect(status().isForbidden());
        verify(useCase, never()).process(any());
    }

    @Test
    void givenMultiplePartnerScopes_whenGettingBanner_thenReturnsForbiddenWithoutCallingUseCase() throws Exception {
        mockMvc.perform(get(URL).with(authentication(JeapAuthenticationTestTokenBuilder.create()
                        .withBusinessPartnerRoles("bp-1", readRole()).withBusinessPartnerRoles("bp-2", readRole()).build())))
                .andExpect(status().isForbidden());
        verify(useCase, never()).process(any());
    }

    private JeapAuthenticationToken employeeToken() {
        return JeapAuthenticationTestTokenBuilder.create().withUserRoles(readRole()).build();
    }

    private SemanticApplicationRole readRole() {
        return SemanticApplicationRole.builder().system("prezius").resource("auditcase").operation("read").build();
    }
}
