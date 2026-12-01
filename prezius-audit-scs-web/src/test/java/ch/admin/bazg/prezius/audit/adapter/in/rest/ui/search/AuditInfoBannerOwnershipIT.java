package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.search;

import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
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
class AuditInfoBannerOwnershipIT extends ITBase {

    private final MockMvc mockMvc;
    private final AuditCaseRepository auditCaseRepository;
    private final BusinessPartnerRepository businessPartnerRepository;

    @Test
    void givenForeignPersistedAudit_whenPartnerGetsBanner_thenReturnsForbiddenWithoutAuditData() throws Exception {
        final BusinessPartner partner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        final ManualAuditCase auditCase = auditCaseRepository.save(ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(partner)));

        mockMvc.perform(get(url(auditCase.getId())).with(authentication(JeapAuthenticationTestTokenBuilder.create()
                        .withBusinessPartnerRoles("foreign-bp", readRole()).build())))
                .andExpect(status().isForbidden())
                .andExpect(content().string("Access to audit case denied"));
    }

    @Test
    void givenOwnedPersistedAudit_whenPartnerGetsBanner_thenReturnsEmptySelection() throws Exception {
        final BusinessPartner partner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        final ManualAuditCase auditCase = auditCaseRepository.save(ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(partner)));

        mockMvc.perform(get(url(auditCase.getId())).with(authentication(JeapAuthenticationTestTokenBuilder.create()
                        .withBusinessPartnerRoles(partner.getId(), readRole()).build())))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"bannerKeys\": []}", JsonCompareMode.STRICT));
    }

    @Test
    void givenMissingAudit_whenEmployeeGetsBanner_thenReturnsNotFound() throws Exception {
        mockMvc.perform(get(url(UUID.randomUUID())).with(authentication(JeapAuthenticationTestTokenBuilder.create()
                        .withUserRoles(readRole()).build())))
                .andExpect(status().isNotFound())
                .andExpect(content().string(""));
    }

    private String url(final UUID id) {
        return "/ui-api/audit-cases/" + id + "/info-banner";
    }

    private SemanticApplicationRole readRole() {
        return SemanticApplicationRole.builder().system("prezius").resource("auditcase").operation("read").build();
    }
}
