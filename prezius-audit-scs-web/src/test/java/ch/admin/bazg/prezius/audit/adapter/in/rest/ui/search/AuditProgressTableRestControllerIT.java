package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.search;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.ResolveProgressTableUseCase;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep.StepState.ACTIVE;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep.StepState.COMPLETED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep.StepState.UPCOMING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStepKey.PERFORM_AUDIT;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStepKey.SCHEDULE_AUDIT_DATE;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStepKey.SUBMIT_AUDIT_DOCUMENTS;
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
class AuditProgressTableRestControllerIT extends ITBase {

    private static final String URL = "/ui-api/audit-cases/{auditCaseId}/progress-table";
    private final MockMvc mockMvc;

    @MockitoBean
    private final ResolveProgressTableUseCase resolveProgressTableUseCase;

    @Test
    void givenPartnerReadRole_whenGettingProgress_thenReturnsCompleteOrderedJson() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();
        when(resolveProgressTableUseCase.process(any())).thenReturn(new ResolveProgressTableUseCase.Output(List.of(
                new AuditProgressStep(SCHEDULE_AUDIT_DATE, COMPLETED),
                new AuditProgressStep(SUBMIT_AUDIT_DOCUMENTS, ACTIVE),
                new AuditProgressStep(PERFORM_AUDIT, UPCOMING))));

        mockMvc.perform(get(URL, auditCaseId).with(authentication(JeapAuthenticationTestTokenBuilder.create()
                        .withBusinessPartnerRoles("bp-1", readRole()).build())))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"steps": [
                          {"labelKey": "scheduleAuditDate", "stepState": "COMPLETED"},
                          {"labelKey": "submitAuditDocuments", "stepState": "ACTIVE"},
                          {"labelKey": "performAudit", "stepState": "UPCOMING"}
                        ]}
                        """, JsonCompareMode.STRICT));
        verify(resolveProgressTableUseCase).process(argThat(input -> input.auditCaseId().equals(auditCaseId)
                && input.authenticatedActorType() == ActorType.BUSINESS_PARTNER
                && "bp-1".equals(input.allowedBusinessPartnerId())));
    }

    @ParameterizedTest
    @MethodSource("unauthorizedTokens")
    void givenUnauthorizedActor_whenGettingProgress_thenReturnsForbiddenWithoutCallingUseCase(
            final JeapAuthenticationToken token) throws Exception {
        mockMvc.perform(get(URL, UUID.randomUUID()).with(authentication(token)))
                .andExpect(status().isForbidden());
        verify(resolveProgressTableUseCase, never()).process(any());
    }

    static Stream<JeapAuthenticationToken> unauthorizedTokens() {
        return Stream.of(
                JeapAuthenticationTestTokenBuilder.create().build(),
                JeapAuthenticationTestTokenBuilder.create().withUserRoles(readRole()).build(),
                JeapAuthenticationTestTokenBuilder.create().withUserRoles(readRole())
                        .withBusinessPartnerRoles("bp-1", readRole()).build(),
                JeapAuthenticationTestTokenBuilder.create().withBusinessPartnerRoles("bp-1", readRole())
                        .withBusinessPartnerRoles("bp-2", readRole()).build(),
                JeapAuthenticationTestTokenBuilder.create().withBusinessPartnerRoles("bp-1",
                        SemanticApplicationRole.builder().system("prezius").resource("auditcase").operation("update").build())
                        .build());
    }

    private static SemanticApplicationRole readRole() {
        return SemanticApplicationRole.builder().system("prezius").resource("auditcase").operation("read").build();
    }
}
