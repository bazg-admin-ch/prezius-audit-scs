package ch.admin.bazg.prezius.audit.adapter.in.rest.ui;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.RequestDocumentsUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.SubmitDocumentsForReviewUseCase;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.audit.domain.exception.DocumentsCannotBeRequestedException;
import ch.admin.bazg.prezius.audit.domain.exception.DocumentsCannotBeSubmittedException;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class AuditCaseDocumentReviewRestControllerIT extends ITBase {

    private static final String REQUEST_DOCUMENTS_API_URL = "/ui-api/audit-cases/{auditCaseId}/document-review/requests";
    private static final String VALID_REQUEST = """
            {
              "flaggedFileNames": ["a.pdf", "b.pdf"],
              "remark": "Please resend"
            }
            """;

    private static final String SUBMIT_DOCUMENTS_API_URL = "/ui-api/audit-cases/{auditCaseId}/document-review/submission";

    private final MockMvc mockMvc;

    @MockitoBean
    private final RequestDocumentsUseCase requestDocumentsUseCase;

    @MockitoBean
    private final SubmitDocumentsForReviewUseCase submitDocumentsForReviewUseCase;

    @Test
    void givenEmployeeUpdateRole_whenRequestingDocuments_thenDelegatesAndReturnsNoContent() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();

        mockMvc.perform(post(REQUEST_DOCUMENTS_API_URL, auditCaseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(requestDocumentsUseCase).process(
                new RequestDocumentsUseCase.Input(auditCaseId, List.of("a.pdf", "b.pdf"), "Please resend"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            """
            {"flaggedFileNames": [], "remark": "Please resend"}
            """,
            """
            {"flaggedFileNames": ["a.pdf"], "remark": ""}
            """,
            """
            {"flaggedFileNames": [""], "remark": "Please resend"}
            """,
            """
            {"flaggedFileNames": ["a.pdf"]}
            """,
            """
            {"remark": "Please resend"}
            """,
            "{}"
    })
    void givenInvalidRequestBody_whenRequestingDocuments_thenReturnsBadRequest(final String body) throws Exception {
        mockMvc.perform(post(REQUEST_DOCUMENTS_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isBadRequest());

        verify(requestDocumentsUseCase, never()).process(any());
    }

    @Test
    void givenBlankRemark_whenRequestingDocuments_thenReturnsBadRequestWithViolationMessage() throws Exception {
        doThrow(new ConstraintViolationException("remark must not be blank", Set.of()))
                .when(requestDocumentsUseCase).process(any());

        mockMvc.perform(post(REQUEST_DOCUMENTS_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"flaggedFileNames": ["a.pdf"], "remark": "   "}
                                """)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("remark must not be blank"));
    }

    @Test
    void givenMissingUpdateRole_whenRequestingDocuments_thenReturnsForbidden() throws Exception {
        mockMvc.perform(post(REQUEST_DOCUMENTS_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST)
                        .with(authentication(JeapAuthenticationTestTokenBuilder.create().build())))
                .andExpect(status().isForbidden());

        verify(requestDocumentsUseCase, never()).process(any());
    }

    @Test
    void givenWrongRole_whenRequestingDocuments_thenReturnsForbidden() throws Exception {
        final SemanticApplicationRole wrongRole = SemanticApplicationRole.builder()
                .system("prezius")
                .resource("other-resource")
                .operation("update")
                .build();

        mockMvc.perform(post(REQUEST_DOCUMENTS_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST)
                        .with(authentication(JeapAuthenticationTestTokenBuilder.create()
                                .withUserRoles(wrongRole)
                                .build())))
                .andExpect(status().isForbidden());

        verify(requestDocumentsUseCase, never()).process(any());
    }

    @Test
    void givenBusinessPartnerScopedUpdateRole_whenRequestingDocuments_thenReturnsForbidden() throws Exception {
        mockMvc.perform(post(REQUEST_DOCUMENTS_API_URL, UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST)
                        .with(authentication(businessPartnerAuthenticationToken())))
                .andExpect(status().isForbidden());

        verify(requestDocumentsUseCase, never()).process(any());
    }

    @Test
    void givenUnknownAuditCase_whenRequestingDocuments_thenReturnsNotFound() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();
        doThrow(new AuditCaseNotFoundException(auditCaseId)).when(requestDocumentsUseCase).process(any());

        mockMvc.perform(post(REQUEST_DOCUMENTS_API_URL, auditCaseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isNotFound())
                .andExpect(content().string(""));
    }

    @Test
    void givenDocumentsCannotBeRequested_whenRequestingDocuments_thenReturnsConflictWithMessage() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();
        doThrow(new DocumentsCannotBeRequestedException(auditCaseId)).when(requestDocumentsUseCase).process(any());

        mockMvc.perform(post(REQUEST_DOCUMENTS_API_URL, auditCaseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST)
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isConflict())
                .andExpect(content().string("[BUSINESS_LOGIC] Documents cannot be requested for audit case %s"
                        .formatted(auditCaseId)));
    }

    @Test
    void givenBusinessPartnerUpdateRole_whenSubmittingDocuments_thenDelegatesAuthorizedIdAndReturnsNoContent() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();

        mockMvc.perform(post(SUBMIT_DOCUMENTS_API_URL, auditCaseId)
                        .with(authentication(businessPartnerAuthenticationToken())))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(submitDocumentsForReviewUseCase).process(
                new SubmitDocumentsForReviewUseCase.Input(auditCaseId, List.of("business-partner")));
    }

    @Test
    void givenEmployee_whenSubmittingDocuments_thenReturnsForbidden() throws Exception {
        mockMvc.perform(post(SUBMIT_DOCUMENTS_API_URL, UUID.randomUUID())
                        .with(authentication(employeeAuthenticationToken())))
                .andExpect(status().isForbidden());

        verify(submitDocumentsForReviewUseCase, never()).process(any());
    }

    @Test
    void givenMissingUpdateRole_whenSubmittingDocuments_thenReturnsForbidden() throws Exception {
        mockMvc.perform(post(SUBMIT_DOCUMENTS_API_URL, UUID.randomUUID())
                        .with(authentication(JeapAuthenticationTestTokenBuilder.create().build())))
                .andExpect(status().isForbidden());

        verify(submitDocumentsForReviewUseCase, never()).process(any());
    }

    @Test
    void givenCaseOwnedByOtherBusinessPartner_whenSubmittingDocuments_thenReturnsForbidden() throws Exception {
        doThrow(new AuditCaseNotOwnedByBusinessPartnerException(
                ManualAuditCaseGenerator.generate(), "business-partner"))
                .when(submitDocumentsForReviewUseCase).process(any());

        mockMvc.perform(post(SUBMIT_DOCUMENTS_API_URL, UUID.randomUUID())
                        .with(authentication(businessPartnerAuthenticationToken())))
                .andExpect(status().isForbidden());
    }

    @Test
    void givenUnknownAuditCase_whenSubmittingDocuments_thenReturnsNotFound() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();
        doThrow(new AuditCaseNotFoundException(auditCaseId)).when(submitDocumentsForReviewUseCase).process(any());

        mockMvc.perform(post(SUBMIT_DOCUMENTS_API_URL, auditCaseId)
                        .with(authentication(businessPartnerAuthenticationToken())))
                .andExpect(status().isNotFound());
    }

    @Test
    void givenDocumentsCannotBeSubmitted_whenSubmittingDocuments_thenReturnsConflictWithMessage() throws Exception {
        final UUID auditCaseId = UUID.randomUUID();
        doThrow(new DocumentsCannotBeSubmittedException(auditCaseId)).when(submitDocumentsForReviewUseCase).process(any());

        mockMvc.perform(post(SUBMIT_DOCUMENTS_API_URL, auditCaseId)
                        .with(authentication(businessPartnerAuthenticationToken())))
                .andExpect(status().isConflict())
                .andExpect(content().string("[BUSINESS_LOGIC] Documents cannot be submitted for audit case %s"
                        .formatted(auditCaseId)));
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
                .resource("auditcase")
                .operation("update")
                .build();
    }
}
