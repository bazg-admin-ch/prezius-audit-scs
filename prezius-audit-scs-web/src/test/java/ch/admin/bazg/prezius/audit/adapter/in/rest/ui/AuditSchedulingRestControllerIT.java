package ch.admin.bazg.prezius.audit.adapter.in.rest.ui;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.StartAuditSchedulingUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.AcceptAuditDateRequestUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.ConfirmAuditDateUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.ProposeAuditDatesUseCase;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditDatesCannotBeProposedException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditDateRequestCannotBeAcceptedException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditDateCannotBeConfirmedException;
import ch.admin.bazg.prezius.audit.domain.exception.ConfirmedAuditDateIsNotProposedException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditSchedulingCannotBeStartedException;
import ch.admin.bazg.prezius.audit.domain.exception.ProposalIsNotWithinDateRangeException;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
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

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class AuditSchedulingRestControllerIT extends ITBase {

    private static final String START_SCHEDULING_API_URL =
            "/ui-api/audit-cases/{auditCaseId}/scheduling";
    private static final String PROPOSE_DATES_API_URL = START_SCHEDULING_API_URL + "/proposals";
    private static final String ACCEPT_DATE_API_URL = START_SCHEDULING_API_URL + "/acceptance";
    private static final String CONFIRM_DATE_API_URL = START_SCHEDULING_API_URL + "/confirmation";
    private static final String CONFIRM_DATE_REQUEST = """
            {"auditOn":"2099-09-15"}
            """;
    private static final String PROPOSALS_REQUEST = """
            {"proposedAuditDates":["2099-09-10","2099-09-15","2099-09-20"]}
            """;
    private static final String AUDIT_CASE_RESOURCE = "auditcase";
    private static final String UPDATE_OPERATION = "update";
    private static final String DATE_RANGE_REQUEST = """
            {
              "mode": "DATE_RANGE",
              "requestedRangeStartOn": "2099-09-10",
              "requestedRangeEndOn": "2099-09-23",
              "messageToBp": "Please propose three dates.",
              "auditDurationInDays": 2.5
            }
            """;
    private static final String BINDING_REQUEST = """
            {
              "mode": "BINDING_REQUEST",
              "requestedDate": "2099-09-10",
              "messageToBp": "Please confirm the requested date.",
              "auditDurationInDays": 1.5
            }
            """;

    private final MockMvc mockMvc;

    @MockitoBean
    private final StartAuditSchedulingUseCase startAuditSchedulingUseCase;

    @MockitoBean
    private final ProposeAuditDatesUseCase proposeAuditDatesUseCase;

    @MockitoBean
    private final AcceptAuditDateRequestUseCase acceptAuditDateRequestUseCase;

    @MockitoBean
    private final ConfirmAuditDateUseCase confirmAuditDateUseCase;

    @Test
    void givenEmployeeUpdateRole_whenConfirmingProposedDate_thenDelegatesAndReturnsNoContent() throws Exception {
        final UUID caseId = UUID.randomUUID();

        mockMvc.perform(post(CONFIRM_DATE_API_URL, caseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONFIRM_DATE_REQUEST)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isNoContent());

        verify(confirmAuditDateUseCase).process(argThat(input ->
                input.auditCaseId().equals(caseId)
                        && input.auditOn().equals(LocalDate.of(2099, 9, 15))));
    }

    @Test
    void givenMissingUpdateRole_whenConfirmingProposedDate_thenReturnsForbidden() throws Exception {
        mockMvc.perform(post(CONFIRM_DATE_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONFIRM_DATE_REQUEST)
                        .with(authentication(JeapAuthenticationTestTokenBuilder.create().build())))
                .andExpect(status().isForbidden());
        verify(confirmAuditDateUseCase, never()).process(any());
    }

    @Test
    void givenPartnerUpdateRole_whenConfirmingProposedDate_thenReturnsForbidden() throws Exception {
        mockMvc.perform(post(CONFIRM_DATE_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONFIRM_DATE_REQUEST)
                        .with(authentication(businessPartnerAuthenticationToken())))
                .andExpect(status().isForbidden());
        verify(confirmAuditDateUseCase, never()).process(any());
    }

    @Test
    void givenWrongSchedulingStatus_whenConfirmingProposedDate_thenReturnsConflict() throws Exception {
        final UUID caseId = UUID.randomUUID();
        doThrow(new AuditDateCannotBeConfirmedException(caseId)).when(confirmAuditDateUseCase).process(any());

        mockMvc.perform(post(CONFIRM_DATE_API_URL, caseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONFIRM_DATE_REQUEST)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isConflict());
    }

    @Test
    void givenForeignDate_whenConfirmingProposedDate_thenReturnsConflict() throws Exception {
        final UUID caseId = UUID.randomUUID();
        doThrow(new ConfirmedAuditDateIsNotProposedException(caseId, LocalDate.of(2099, 9, 15)))
                .when(confirmAuditDateUseCase).process(any());

        mockMvc.perform(post(CONFIRM_DATE_API_URL, caseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONFIRM_DATE_REQUEST)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isConflict());
    }

    @Test
    void givenUnknownCase_whenConfirmingProposedDate_thenReturnsNotFound() throws Exception {
        final UUID caseId = UUID.randomUUID();
        doThrow(new AuditCaseNotFoundException(caseId)).when(confirmAuditDateUseCase).process(any());

        mockMvc.perform(post(CONFIRM_DATE_API_URL, caseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CONFIRM_DATE_REQUEST)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isNotFound());
    }

    @Test
    void givenMalformedDate_whenConfirmingProposedDate_thenReturnsBadRequest() throws Exception {
        mockMvc.perform(post(CONFIRM_DATE_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"auditOn\":\"not-a-date\"}")
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isBadRequest());
        verify(confirmAuditDateUseCase, never()).process(any());
    }

    @Test
    void givenMissingDate_whenConfirmingProposedDate_thenReturnsBadRequest() throws Exception {
        mockMvc.perform(post(CONFIRM_DATE_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isBadRequest());
        verify(confirmAuditDateUseCase, never()).process(any());
    }

    @Test
    void givenOwningPartnerRole_whenAcceptingBindingDate_thenDelegatesScopeAndReturnsNoContent() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();
        mockMvc.perform(post(ACCEPT_DATE_API_URL, auditCaseId)
                        .with(authentication(businessPartnerAuthenticationToken())))
                .andExpect(status().isNoContent());

        verify(acceptAuditDateRequestUseCase).process(argThat(input ->
                input.auditCaseId().equals(auditCaseId)
                        && input.allowedBusinessPartnerIds().equals(List.of("business-partner"))));
    }

    @Test
    void givenEmployeeUpdateRole_whenAcceptingBindingDate_thenReturnsForbidden() throws Exception {
        mockMvc.perform(post(ACCEPT_DATE_API_URL, UUID.randomUUID())
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isForbidden());
        verify(acceptAuditDateRequestUseCase, never()).process(any());
    }

    @Test
    void givenMissingUpdateRole_whenAcceptingBindingDate_thenReturnsForbidden() throws Exception {
        mockMvc.perform(post(ACCEPT_DATE_API_URL, UUID.randomUUID())
                        .with(authentication(JeapAuthenticationTestTokenBuilder.create().build())))
                .andExpect(status().isForbidden());
        verify(acceptAuditDateRequestUseCase, never()).process(any());
    }

    @Test
    void givenForeignPartner_whenAcceptingBindingDate_thenReturnsForbidden() throws Exception {
        doThrow(new AuditCaseNotOwnedByBusinessPartnerException(
                ManualAuditCaseGenerator.generate(), "business-partner"))
                .when(acceptAuditDateRequestUseCase).process(any());
        mockMvc.perform(post(ACCEPT_DATE_API_URL, UUID.randomUUID())
                        .with(authentication(businessPartnerAuthenticationToken())))
                .andExpect(status().isForbidden());
    }

    @Test
    void givenInvalidBindingState_whenAcceptingBindingDate_thenReturnsConflict() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();
        doThrow(new AuditDateRequestCannotBeAcceptedException(auditCaseId))
                .when(acceptAuditDateRequestUseCase).process(any());
        mockMvc.perform(post(ACCEPT_DATE_API_URL, auditCaseId)
                        .with(authentication(businessPartnerAuthenticationToken())))
                .andExpect(status().isConflict());
    }

    @Test
    void givenBusinessPartnerUpdateRole_whenProposingAuditDates_thenDelegatesAuthorizedIdAndReturnsNoContent() throws Exception {
        final UUID caseId = UUID.randomUUID();

        mockMvc.perform(post(PROPOSE_DATES_API_URL, caseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PROPOSALS_REQUEST)
                        .with(authentication(businessPartnerAuthenticationToken())))
                .andExpect(status().isNoContent());

        verify(proposeAuditDatesUseCase).process(argThat(input ->
                input.auditCaseId().equals(caseId)
                        && input.allowedBusinessPartnerIds().equals(List.of("business-partner"))
                        && input.proposedAuditDates().equals(List.of(
                                LocalDate.of(2099, 9, 10),
                                LocalDate.of(2099, 9, 15),
                                LocalDate.of(2099, 9, 20)))));
    }

    @Test
    void givenMissingUpdateRole_whenProposingAuditDates_thenReturnsForbidden() throws Exception {
        mockMvc.perform(post(PROPOSE_DATES_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PROPOSALS_REQUEST)
                        .with(authentication(JeapAuthenticationTestTokenBuilder.create().build())))
                .andExpect(status().isForbidden());
        verify(proposeAuditDatesUseCase, never()).process(any());
    }

    @Test
    void givenEmployeeUpdateRole_whenProposingAuditDates_thenInvalidScopeReturnsBadRequest() throws Exception {
        doThrow(new ConstraintViolationException(Set.of())).when(proposeAuditDatesUseCase)
                .process(argThat(input -> input.allowedBusinessPartnerIds() == null
                        || input.allowedBusinessPartnerIds().isEmpty()));
        mockMvc.perform(post(PROPOSE_DATES_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PROPOSALS_REQUEST)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void givenMultiplePartnerUpdateRoles_whenProposingAuditDates_thenInvalidScopeReturnsBadRequest() throws Exception {
        doThrow(new ConstraintViolationException(Set.of())).when(proposeAuditDatesUseCase)
                .process(argThat(input -> input.allowedBusinessPartnerIds() != null
                        && input.allowedBusinessPartnerIds().size() > 1));
        final JeapAuthenticationToken token = JeapAuthenticationTestTokenBuilder.create()
                .withBusinessPartnerRoles("first", updateRole())
                .withBusinessPartnerRoles("second", updateRole())
                .build();
        mockMvc.perform(post(PROPOSE_DATES_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PROPOSALS_REQUEST)
                        .with(authentication(token)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void givenForeignPartner_whenProposingAuditDates_thenReturnsForbidden() throws Exception {
        doThrow(new AuditCaseNotOwnedByBusinessPartnerException(
                ManualAuditCaseGenerator.generate(), "business-partner"))
                .when(proposeAuditDatesUseCase).process(any());
        mockMvc.perform(post(PROPOSE_DATES_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PROPOSALS_REQUEST)
                        .with(authentication(businessPartnerAuthenticationToken())))
                .andExpect(status().isForbidden());
    }

    @Test
    void givenInvalidDates_whenProposingAuditDates_thenReturnsBadRequest() throws Exception {
        doThrow(new ConstraintViolationException(Set.of())).when(proposeAuditDatesUseCase).process(any());
        mockMvc.perform(post(PROPOSE_DATES_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PROPOSALS_REQUEST)
                        .with(authentication(businessPartnerAuthenticationToken())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void givenUnknownCase_whenProposingAuditDates_thenReturnsNotFound() throws Exception {
        final UUID caseId = UUID.randomUUID();
        doThrow(new AuditCaseNotFoundException(caseId)).when(proposeAuditDatesUseCase).process(any());
        mockMvc.perform(post(PROPOSE_DATES_API_URL, caseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PROPOSALS_REQUEST)
                        .with(authentication(businessPartnerAuthenticationToken())))
                .andExpect(status().isNotFound());
    }

    @Test
    void givenInvalidSchedulingState_whenProposingAuditDates_thenReturnsConflict() throws Exception {
        final UUID caseId = UUID.randomUUID();
        doThrow(new AuditDatesCannotBeProposedException(caseId)).when(proposeAuditDatesUseCase).process(any());
        mockMvc.perform(post(PROPOSE_DATES_API_URL, caseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PROPOSALS_REQUEST)
                        .with(authentication(businessPartnerAuthenticationToken())))
                .andExpect(status().isConflict());
    }

    @Test
    void givenDateOutsideAllowedRange_whenProposingAuditDates_thenReturnsConflict() throws Exception {
        final UUID caseId = UUID.randomUUID();
        doThrow(new ProposalIsNotWithinDateRangeException(caseId, LocalDate.of(2099, 9, 20)))
                .when(proposeAuditDatesUseCase).process(any());
        mockMvc.perform(post(PROPOSE_DATES_API_URL, caseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(PROPOSALS_REQUEST)
                        .with(authentication(businessPartnerAuthenticationToken())))
                .andExpect(status().isConflict());
    }

    @Test
    void givenEmployeeUpdateRole_whenStartingScheduling_thenDelegatesAndReturnsNoContent() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();

        mockMvc.perform(post(START_SCHEDULING_API_URL, auditCaseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(DATE_RANGE_REQUEST)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isNoContent());

        verify(startAuditSchedulingUseCase).process(argThat(input ->
                input.auditCaseId().equals(auditCaseId)
                        && input.mode() == SchedulingMode.DATE_RANGE
                        && input.requestedRangeStartOn().toString().equals("2099-09-10")
                        && input.requestedRangeEndOn().toString().equals("2099-09-23")
                        && input.requestedDate() == null
                        && input.messageToBp().equals("Please propose three dates.")
                        && input.auditDurationInDays().toPlainString().equals("2.5")));
    }

    @Test
    void givenEmployeeUpdateRole_whenStartingBindingRequestScheduling_thenMapsTheRequestedDate() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();

        mockMvc.perform(post(START_SCHEDULING_API_URL, auditCaseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(BINDING_REQUEST)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isNoContent());

        verify(startAuditSchedulingUseCase).process(argThat(input ->
                input.auditCaseId().equals(auditCaseId)
                        && input.mode() == SchedulingMode.BINDING_REQUEST
                        && input.requestedRangeStartOn() == null
                        && input.requestedRangeEndOn() == null
                        && input.requestedDate().toString().equals("2099-09-10")
                        && input.messageToBp().equals("Please confirm the requested date.")
                        && input.auditDurationInDays().toPlainString().equals("1.5")));
    }

    @Test
    void givenMissingUpdateRole_whenStartingScheduling_thenReturnsForbidden() throws Exception {
        mockMvc.perform(post(START_SCHEDULING_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(DATE_RANGE_REQUEST)
                        .with(authentication(JeapAuthenticationTestTokenBuilder.create().build())))
                .andExpect(status().isForbidden());

        verify(startAuditSchedulingUseCase, never()).process(any());
    }

    @Test
    void givenBusinessPartnerUpdateRole_whenStartingScheduling_thenReturnsForbidden() throws Exception {
        mockMvc.perform(post(START_SCHEDULING_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(DATE_RANGE_REQUEST)
                        .with(authentication(businessPartnerAuthenticationToken())))
                .andExpect(status().isForbidden());

        verify(startAuditSchedulingUseCase, never()).process(any());
    }

    @Test
    void givenInvalidInput_whenStartingScheduling_thenReturnsBadRequest() throws Exception {
        doThrow(new ConstraintViolationException(Set.of()))
                .when(startAuditSchedulingUseCase)
                .process(any());

        mockMvc.perform(post(START_SCHEDULING_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(DATE_RANGE_REQUEST)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void givenUnknownAuditCase_whenStartingScheduling_thenReturnsNotFound() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();
        doThrow(new AuditCaseNotFoundException(auditCaseId))
                .when(startAuditSchedulingUseCase)
                .process(any());

        mockMvc.perform(post(START_SCHEDULING_API_URL, auditCaseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(DATE_RANGE_REQUEST)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isNotFound());
    }

    @Test
    void givenAuditCaseInInvalidStatus_whenStartingScheduling_thenReturnsConflict() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();
        doThrow(new AuditSchedulingCannotBeStartedException(auditCaseId, AuditStatus.AUDIT_ONGOING))
                .when(startAuditSchedulingUseCase)
                .process(any());

        mockMvc.perform(post(START_SCHEDULING_API_URL, auditCaseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(DATE_RANGE_REQUEST)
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
