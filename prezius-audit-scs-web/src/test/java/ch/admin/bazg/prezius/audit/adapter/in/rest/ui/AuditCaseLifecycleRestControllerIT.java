package ch.admin.bazg.prezius.audit.adapter.in.rest.ui;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.CancelAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.CloseAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.StartAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.UpdateAuditDateUseCase;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseCannotBeUpdatedException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCannotBeStartedException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditStatusTransitionNotAllowedException;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class AuditCaseLifecycleRestControllerIT extends ITBase {

    private static final String START_AUDIT_CASE_API_URL =
            "/ui-api/audit-cases/{auditCaseId}/transitions/start";
    private static final String CANCEL_AUDIT_CASE_API_URL =
            "/ui-api/audit-cases/{auditCaseId}/transitions/cancel";
    private static final String CLOSE_AUDIT_CASE_API_URL =
            "/ui-api/audit-cases/{auditCaseId}/transitions/close";
    private static final String AUDIT_CASE_RESOURCE = "auditcase";
    private static final String UPDATE_OPERATION = "update";
    private static final String UPDATE_AUDIT_DATE_API_URL = "/ui-api/audit-cases/{auditCaseId}/audit-date";
    private static final String UPDATE_AUDIT_DATE_REQUEST = """
            {
              "auditOn": "2099-09-10",
              "auditDurationInDays": 2.5
            }
            """;

    private final MockMvc mockMvc;

    @MockitoBean
    private final StartAuditCaseUseCase startAuditCaseUseCase;

    @MockitoBean
    private final CancelAuditCaseUseCase cancelAuditCaseUseCase;

    @MockitoBean
    private final CloseAuditCaseUseCase closeAuditCaseUseCase;

    @MockitoBean
    private final UpdateAuditDateUseCase updateAuditDateUseCase;

    @Test
    void givenEmployeeUpdateRole_whenCancelingAuditCase_thenDelegatesAndReturnsNoContent() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();
        final String cancelReason = "No longer required";

        mockMvc.perform(post(CANCEL_AUDIT_CASE_API_URL, auditCaseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cancelReason":"No longer required"}
                                """)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isNoContent());

        verify(cancelAuditCaseUseCase).cancel(argThat(input ->
                input.auditCaseId().equals(auditCaseId)
                        && input.cancelReason().equals(cancelReason)
                        && !input.forced()));
    }

    @Test
    void givenMissingUpdateRole_whenCancelingAuditCase_thenReturnsForbidden() throws Exception {
        mockMvc.perform(post(CANCEL_AUDIT_CASE_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cancelReason":"No longer required"}
                                """)
                        .with(authentication(JeapAuthenticationTestTokenBuilder.create().build())))
                .andExpect(status().isForbidden());

        verify(cancelAuditCaseUseCase, never()).cancel(any());
    }

    @Test
    void givenInvalidInput_whenCancelingAuditCase_thenReturnsBadRequest() throws Exception {
        doThrow(new ConstraintViolationException(Set.of()))
                .when(cancelAuditCaseUseCase).cancel(any());

        mockMvc.perform(post(CANCEL_AUDIT_CASE_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cancelReason":"No longer required"}
                                """)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void givenUnknownAuditCase_whenCancelingAuditCase_thenReturnsNotFound() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();
        doThrow(new AuditCaseNotFoundException(auditCaseId))
                .when(cancelAuditCaseUseCase).cancel(any());

        mockMvc.perform(post(CANCEL_AUDIT_CASE_API_URL, auditCaseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cancelReason":"No longer required"}
                                """)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isNotFound());
    }

    @Test
    void givenAuditCaseInInvalidStatus_whenCancelingAuditCase_thenReturnsConflict() throws Exception {
        doThrow(new AuditStatusTransitionNotAllowedException(AuditStatus.CLOSED, AuditStatus.CANCELED))
                .when(cancelAuditCaseUseCase).cancel(any());

        mockMvc.perform(post(CANCEL_AUDIT_CASE_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"cancelReason":"No longer required"}
                                """)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isConflict());
    }

    @Test
    void given_employee_update_role_when_closing_audit_case_then_delegates_and_returns_no_content() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();

        mockMvc.perform(post(CLOSE_AUDIT_CASE_API_URL, auditCaseId)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isNoContent());
        verify(closeAuditCaseUseCase).close(auditCaseId);
    }

    @Test
    void givenEmployeeUpdateRole_whenStartingAuditCase_thenDelegatesAndReturnsNoContent() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();

        mockMvc.perform(post(START_AUDIT_CASE_API_URL, auditCaseId)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isNoContent());

        verify(startAuditCaseUseCase).start(auditCaseId);
    }

    @Test
    void givenEmployeeUpdateRole_whenUpdatingAuditDate_thenDelegatesAndReturnsNoContent() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();

        mockMvc.perform(put(UPDATE_AUDIT_DATE_API_URL, auditCaseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_AUDIT_DATE_REQUEST)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isNoContent());

        verify(updateAuditDateUseCase).process(argThat(input ->
                input.auditCaseId().equals(auditCaseId)
                        && input.auditOn().toString().equals("2099-09-10")
                        && input.auditDurationInDays().toPlainString().equals("2.5")));
    }

    @Test
    void givenMissingUpdateRole_whenStartingAuditCase_thenReturnsForbidden() throws Exception {
        mockMvc.perform(post(START_AUDIT_CASE_API_URL, UUID.randomUUID())
                        .with(authentication(JeapAuthenticationTestTokenBuilder.create().build())))
                .andExpect(status().isForbidden());

        verify(startAuditCaseUseCase, never()).start(any());
    }

    @Test
    void given_missing_update_role_when_closing_audit_case_then_returns_forbidden() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();

        mockMvc.perform(post(CLOSE_AUDIT_CASE_API_URL, auditCaseId)
                        .with(authentication(JeapAuthenticationTestTokenBuilder.create().build())))
                .andExpect(status().isForbidden());

        verify(closeAuditCaseUseCase, never()).close(any());
    }

    @Test
    void given_wrong_update_role_when_closing_audit_case_then_returns_forbidden() throws Exception {
        final SemanticApplicationRole wrongRole = SemanticApplicationRole.builder()
                .system("prezius")
                .resource("other-resource")
                .operation(UPDATE_OPERATION)
                .build();

        mockMvc.perform(post(CLOSE_AUDIT_CASE_API_URL, UUID.randomUUID())
                        .with(authentication(JeapAuthenticationTestTokenBuilder.create()
                                .withUserRoles(wrongRole)
                                .build())))
                .andExpect(status().isForbidden());

        verify(closeAuditCaseUseCase, never()).close(any());
    }

    @Test
    void givenMissingUpdateRole_whenUpdatingAuditDate_thenReturnsForbidden() throws Exception {
        mockMvc.perform(put(UPDATE_AUDIT_DATE_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_AUDIT_DATE_REQUEST)
                        .with(authentication(JeapAuthenticationTestTokenBuilder.create().build())))
                .andExpect(status().isForbidden());

        verify(updateAuditDateUseCase, never()).process(any());
    }

    @Test
    void givenWrongUpdateRole_whenStartingAuditCase_thenReturnsForbidden() throws Exception {
        final SemanticApplicationRole wrongRole = SemanticApplicationRole.builder()
                .system("prezius")
                .resource("other-resource")
                .operation(UPDATE_OPERATION)
                .build();

        mockMvc.perform(post(START_AUDIT_CASE_API_URL, UUID.randomUUID())
                        .with(authentication(JeapAuthenticationTestTokenBuilder.create()
                                .withUserRoles(wrongRole)
                                .build())))
                .andExpect(status().isForbidden());

        verify(startAuditCaseUseCase, never()).start(any());
    }

    @Test
    void givenPartnerScopedUpdateRole_whenUpdatingAuditDate_thenReturnsForbidden() throws Exception {
        mockMvc.perform(put(UPDATE_AUDIT_DATE_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_AUDIT_DATE_REQUEST)
                        .with(authentication(businessPartnerAuthenticationToken())))
                .andExpect(status().isForbidden());

        verify(updateAuditDateUseCase, never()).process(any());
    }

    @Test
    void givenBusinessPartnerUpdateRole_whenStartingAuditCase_thenReturnsForbidden() throws Exception {
        mockMvc.perform(post(START_AUDIT_CASE_API_URL, UUID.randomUUID())
                        .with(authentication(businessPartnerAuthenticationToken())))
                .andExpect(status().isForbidden());

        verify(startAuditCaseUseCase, never()).start(any());
    }

    @Test
    void given_business_partner_update_role_when_closing_audit_case_then_returns_forbidden() throws Exception {
        mockMvc.perform(post(CLOSE_AUDIT_CASE_API_URL, UUID.randomUUID())
                        .with(authentication(businessPartnerAuthenticationToken())))
                .andExpect(status().isForbidden());

        verify(closeAuditCaseUseCase, never()).close(any());
    }

    @Test
    void givenInvalidInput_whenUpdatingAuditDate_thenReturnsBadRequest() throws Exception {
        doThrow(new ConstraintViolationException(Set.of()))
                .when(updateAuditDateUseCase).process(any());

        mockMvc.perform(put(UPDATE_AUDIT_DATE_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_AUDIT_DATE_REQUEST)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void givenUnknownAuditCase_whenStartingAuditCase_thenReturnsNotFound() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();
        doThrow(new AuditCaseNotFoundException(auditCaseId)).when(startAuditCaseUseCase).start(auditCaseId);

        mockMvc.perform(post(START_AUDIT_CASE_API_URL, auditCaseId)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isNotFound());
    }

    @Test
    void given_unknown_audit_case_when_closing_audit_case_then_returns_not_found() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();
        doThrow(new AuditCaseNotFoundException(auditCaseId))
                .when(closeAuditCaseUseCase).close(auditCaseId);

        mockMvc.perform(post(CLOSE_AUDIT_CASE_API_URL, auditCaseId)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isNotFound());
    }

    @Test
    void givenUnknownAuditCase_whenUpdatingAuditDate_thenReturnsNotFound() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();
        doThrow(new AuditCaseNotFoundException(auditCaseId))
                .when(updateAuditDateUseCase).process(any());

        mockMvc.perform(put(UPDATE_AUDIT_DATE_API_URL, auditCaseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_AUDIT_DATE_REQUEST)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isNotFound());
    }

    @Test
    void givenAuditCannotBeStarted_whenStartingAuditCase_thenReturnsConflict() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();
        doThrow(new AuditCannotBeStartedException(auditCaseId)).when(startAuditCaseUseCase).start(auditCaseId);

        mockMvc.perform(post(START_AUDIT_CASE_API_URL, auditCaseId)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isConflict());
    }

    @Test
    void given_audit_case_not_ongoing_when_closing_audit_case_then_returns_conflict() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();
        doThrow(new AuditStatusTransitionNotAllowedException(AuditStatus.REVIEWING_DOCUMENTS, AuditStatus.CLOSED))
                .when(closeAuditCaseUseCase).close(auditCaseId);

        mockMvc.perform(post(CLOSE_AUDIT_CASE_API_URL, auditCaseId)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isConflict());
    }

    @Test
    void givenAuditCaseInInvalidStatus_whenUpdatingAuditDate_thenReturnsConflict() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();
        doThrow(new AuditCaseCannotBeUpdatedException(auditCaseId, AuditStatus.CLOSED))
                .when(updateAuditDateUseCase).process(any());

        mockMvc.perform(put(UPDATE_AUDIT_DATE_API_URL, auditCaseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_AUDIT_DATE_REQUEST)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isConflict());
    }

    private JeapAuthenticationToken employeeAuthenticationToken() {
        return JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(updateRole())
                .build();
    }

    private JeapAuthenticationToken businessPartnerAuthenticationToken() {
        return JeapAuthenticationTestTokenBuilder.create()
                .withBusinessPartnerRoles("business-partner", updateRole())
                .build();
    }

    private SemanticApplicationRole updateRole() {
        return SemanticApplicationRole.builder()
                .system("prezius")
                .resource(AUDIT_CASE_RESOURCE)
                .operation(UPDATE_OPERATION)
                .build();
    }
}
