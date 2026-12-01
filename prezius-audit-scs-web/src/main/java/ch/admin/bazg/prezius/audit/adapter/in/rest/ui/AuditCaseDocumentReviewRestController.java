package ch.admin.bazg.prezius.audit.adapter.in.rest.ui;

import ch.admin.bazg.prezius.audit.api.ui.api.AuditCaseDocumentReviewApi;
import ch.admin.bazg.prezius.audit.api.ui.model.RequestDocumentsRequestDto;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.RequestDocumentsUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.SubmitDocumentsForReviewUseCase;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.authorization.PreziusAuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
class AuditCaseDocumentReviewRestController implements AuditCaseDocumentReviewApi {

    private static final String RESOURCE_AUDIT_CASE = "auditcase";
    private static final String OPERATION_UPDATE = "update";

    private final PreziusAuthorizationService preziusAuthorizationService;
    private final RequestDocumentsUseCase requestDocumentsUseCase;
    private final SubmitDocumentsForReviewUseCase submitDocumentsForReviewUseCase;

    @Override
    @PreAuthorize("hasRole('auditcase', 'update')")
    public ResponseEntity<Void> requestDocuments(
            final UUID auditCaseId,
            final RequestDocumentsRequestDto requestDocumentsRequestDto) {
        final AuthorizationInfo authorizationInfo =
                preziusAuthorizationService.generateAuthorizationInfo(RESOURCE_AUDIT_CASE, OPERATION_UPDATE);
        if (!authorizationInfo.canAccessAll()) {
            throw new AccessDeniedException("Only MA EMK users can request documents");
        }
        requestDocumentsUseCase.process(new RequestDocumentsUseCase.Input(
                auditCaseId,
                requestDocumentsRequestDto.getFlaggedFileNames(),
                requestDocumentsRequestDto.getRemark()));
        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("hasRole('auditcase', 'update')")
    public ResponseEntity<Void> submitDocumentsForReview(final UUID auditCaseId) {
        final AuthorizationInfo authorizationInfo =
                preziusAuthorizationService.generateAuthorizationInfo(RESOURCE_AUDIT_CASE, OPERATION_UPDATE);
        if (authorizationInfo.canAccessAll()) {
            throw new AccessDeniedException("Only business partners can submit documents for review");
        }
        submitDocumentsForReviewUseCase.process(new SubmitDocumentsForReviewUseCase.Input(
                auditCaseId, authorizationInfo.allowedBusinessPartners()));
        return ResponseEntity.noContent().build();
    }
}
