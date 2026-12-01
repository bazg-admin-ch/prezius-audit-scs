package ch.admin.bazg.prezius.audit.adapter.in.rest.ui;

import ch.admin.bazg.prezius.audit.application.ports.in.query.GetAuditCaseQuery;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.DetermineAvailableAuditCaseActionsUseCase;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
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
class AuditCaseUiRestControllerIT extends ITBase {

    private static final String AUDIT_CASE_READ_RESOURCE = "auditcase";
    private static final String READ_OPERATION = "read";
    private static final String AUDIT_CASE_API_URL = "/ui-api/audit-cases/{auditCaseId}";

    private final MockMvc mockMvc;

    @MockitoBean
    private final GetAuditCaseQuery getAuditCaseQuery;

    @MockitoBean
    private final DetermineAvailableAuditCaseActionsUseCase determineAvailableAuditCaseActionsUseCase;

    @Test
    void givenEmployeeReadRole_whenGettingManualAuditCase_thenReturnsCompleteDetailJson() throws Exception {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate();
        when(getAuditCaseQuery.get(any())).thenReturn(new GetAuditCaseQuery.Output(auditCase));

        mockMvc.perform(get(AUDIT_CASE_API_URL, auditCase.getId())
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {
                          "id": "%s",
                          "status": "PLANNING",
                          "businessId": "%s",
                          "businessPartner": {
                            "id": "1000131412",
                            "name": "Rolex",
                            "addressStreet": "Rue Rue du soleil la Rochette",
                            "addressNumber": "1b",
                            "addressCity": "Genève",
                            "addressZipCode": "1234",
                            "addressCountry": "CH",
                            "phoneNumber": "0123456789",
                            "email": "office@rolex.ch"
                          },
                          "legalBasis": "EMKG",
                          "auditOrigin": "MANUAL",
                          "applicationId": null,
                          "applicationBusinessId": null,
                          "applicationType": null,
                          "scheduling": null,
                          "documentReview": null,
                          "auditOn": null,
                          "auditDuration": null,
                          "cancelReason": null,
                          "registrationDetailType": null
                        }
                        """.formatted(auditCase.getId(), auditCase.getBusinessId()), JsonCompareMode.STRICT));

        verify(getAuditCaseQuery).get(argThat(input ->
                input.auditCaseId().equals(auditCase.getId())
                        && input.authenticatedActorType() == ActorType.EMPLOYEE_EMK
                        && input.allowedBusinessPartnerId() == null));
    }

    @Test
    void givenOwningBusinessPartnerReadRole_whenGettingAuditCase_thenPassesPartnerActorToQuery() throws Exception {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate();
        when(getAuditCaseQuery.get(any())).thenReturn(new GetAuditCaseQuery.Output(auditCase));

        mockMvc.perform(get(AUDIT_CASE_API_URL, auditCase.getId())
                        .with(authentication(businessPartnerAuthenticationToken(auditCase.getBusinessPartner().getId()))))
                .andExpect(status().isOk());

        verify(getAuditCaseQuery).get(argThat(input ->
                input.auditCaseId().equals(auditCase.getId())
                        && input.authenticatedActorType() == ActorType.BUSINESS_PARTNER
                        && auditCase.getBusinessPartner().getId().equals(input.allowedBusinessPartnerId())));
    }

    @Test
    void givenEmployeeReadRole_whenGettingActions_thenReturnsActionMetadata() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();
        when(determineAvailableAuditCaseActionsUseCase.process(any())).thenReturn(
                new DetermineAvailableAuditCaseActionsUseCase.Output(List.of(
                        new DetermineAvailableAuditCaseActionsUseCase.ActionItem(AuditActionKey.CANCEL_AUDIT, true, false),
                        new DetermineAvailableAuditCaseActionsUseCase.ActionItem(AuditActionKey.VIEW_DOCUMENTS, false, false))));

        mockMvc.perform(get(AUDIT_CASE_API_URL + "/actions", auditCaseId)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {
                          "actions": [
                            {"key": "CANCEL_AUDIT", "enabled": true, "primary": false},
                            {"key": "VIEW_DOCUMENTS", "enabled": false, "primary": false}
                          ]
                        }
                        """, JsonCompareMode.STRICT));

        verify(determineAvailableAuditCaseActionsUseCase).process(argThat(input ->
                input.auditCaseId().equals(auditCaseId)
                        && input.authenticatedActorType() == ActorType.EMPLOYEE_EMK
                        && input.allowedBusinessPartnerId() == null));
    }

    @Test
    void givenMissingReadRole_whenGettingAuditCase_thenReturnsForbidden() throws Exception {
        mockMvc.perform(get(AUDIT_CASE_API_URL, UUID.randomUUID())
                        .with(authentication(JeapAuthenticationTestTokenBuilder.create().build())))
                .andExpect(status().isForbidden());

        verify(getAuditCaseQuery, never()).get(any());
    }

    @Test
    void givenMissingReadRole_whenGettingAuditCaseActions_thenReturnsForbidden() throws Exception {
        mockMvc.perform(get(AUDIT_CASE_API_URL + "/actions", UUID.randomUUID())
                        .with(authentication(JeapAuthenticationTestTokenBuilder.create().build())))
                .andExpect(status().isForbidden());

        verify(determineAvailableAuditCaseActionsUseCase, never()).process(any());
    }

    @Test
    void givenWrongReadRole_whenGettingAuditCase_thenReturnsForbidden() throws Exception {
        final SemanticApplicationRole wrongRole = SemanticApplicationRole.builder()
                .system("prezius")
                .resource("other-resource")
                .operation(READ_OPERATION)
                .build();

        mockMvc.perform(get(AUDIT_CASE_API_URL, UUID.randomUUID())
                        .with(authentication(JeapAuthenticationTestTokenBuilder.create()
                                .withUserRoles(wrongRole)
                                .build())))
                .andExpect(status().isForbidden());

        verify(getAuditCaseQuery, never()).get(any());
    }

    @Test
    void givenMultipleBusinessPartnerReadRoles_whenGettingAuditCase_thenReturnsForbidden() throws Exception {
        final SemanticApplicationRole readRole = readRole();
        final JeapAuthenticationToken token = JeapAuthenticationTestTokenBuilder.create()
                .withBusinessPartnerRoles("bp-one", readRole)
                .withBusinessPartnerRoles("bp-two", readRole)
                .build();

        mockMvc.perform(get(AUDIT_CASE_API_URL, UUID.randomUUID())
                        .with(authentication(token)))
                .andExpect(status().isForbidden());

        verify(getAuditCaseQuery, never()).get(any());
    }

    private JeapAuthenticationToken employeeAuthenticationToken() {
        return JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(readRole())
                .build();
    }

    private JeapAuthenticationToken businessPartnerAuthenticationToken(final String businessPartnerId) {
        return JeapAuthenticationTestTokenBuilder.create()
                .withBusinessPartnerRoles(businessPartnerId, readRole())
                .build();
    }

    private SemanticApplicationRole readRole() {
        return role(READ_OPERATION);
    }

    private SemanticApplicationRole role(final String operation) {
        return SemanticApplicationRole.builder()
                .system("prezius")
                .resource(AUDIT_CASE_READ_RESOURCE)
                .operation(operation)
                .build();
    }
}
