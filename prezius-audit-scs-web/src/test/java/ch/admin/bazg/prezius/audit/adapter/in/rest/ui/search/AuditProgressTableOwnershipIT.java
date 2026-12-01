package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.search;

import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class AuditProgressTableOwnershipIT extends ITBase {

    private static final String URL = "/ui-api/audit-cases/{auditCaseId}/progress-table";
    private final MockMvc mockMvc;
    private final AuditCaseRepository auditCaseRepository;
    private final BusinessPartnerRepository businessPartnerRepository;

    @Test
    void givenOwnedPlanningAudit_whenGettingProgress_thenReturnsCalculatedSteps() throws Exception {
        final ManualAuditCase auditCase = saveAudit(AuditStatus.PLANNING);

        mockMvc.perform(get(URL, auditCase.getId()).with(authentication(partnerToken(auditCase.getBusinessPartner().getId()))))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"steps": [
                          {"labelKey": "scheduleAuditDate", "stepState": "ACTIVE"},
                          {"labelKey": "submitAuditDocuments", "stepState": "UPCOMING"},
                          {"labelKey": "performAudit", "stepState": "UPCOMING"}
                        ]}
                        """, JsonCompareMode.STRICT));
    }

    @Test
    void givenForeignAudit_whenGettingProgress_thenReturnsForbiddenWithoutAuditData() throws Exception {
        final ManualAuditCase auditCase = saveAudit(AuditStatus.PLANNING);

        mockMvc.perform(get(URL, auditCase.getId()).with(authentication(partnerToken("foreign-bp"))))
                .andExpect(status().isForbidden())
                .andExpect(content().string("Access to audit case denied"));
    }

    @Test
    void givenOwnedCanceledAudit_whenGettingProgress_thenReturnsEmptySteps() throws Exception {
        final ManualAuditCase auditCase = saveAudit(AuditStatus.CANCELED);

        mockMvc.perform(get(URL, auditCase.getId()).with(authentication(partnerToken(auditCase.getBusinessPartner().getId()))))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"steps\": []}", JsonCompareMode.STRICT));
    }

    @Test
    void givenMissingAudit_whenPartnerGetsProgress_thenReturnsNotFound() throws Exception {
        mockMvc.perform(get(URL, UUID.randomUUID()).with(authentication(partnerToken("bp-1"))))
                .andExpect(status().isNotFound());
    }

    private ManualAuditCase saveAudit(final AuditStatus status) {
        final var partner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        return auditCaseRepository.save(ManualAuditCaseGenerator.generate(builder -> builder.businessPartner(partner).status(status)));
    }

    private JeapAuthenticationToken partnerToken(final String partnerId) {
        return JeapAuthenticationTestTokenBuilder.create().withBusinessPartnerRoles(partnerId,
                SemanticApplicationRole.builder().system("prezius").resource("auditcase").operation("read").build()).build();
    }
}
