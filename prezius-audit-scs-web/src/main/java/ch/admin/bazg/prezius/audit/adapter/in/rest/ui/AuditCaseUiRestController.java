package ch.admin.bazg.prezius.audit.adapter.in.rest.ui;

import ch.admin.bazg.prezius.audit.api.ui.api.AuditCaseDetailApi;
import ch.admin.bazg.prezius.audit.api.ui.model.AuditCaseDetailDto;
import ch.admin.bazg.prezius.audit.api.ui.model.GetActionListResponseDto;
import ch.admin.bazg.prezius.audit.application.ports.common.AuditCaseAuthorizationServiceInput;
import ch.admin.bazg.prezius.audit.application.ports.in.query.GetAuditCaseQuery;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.DetermineAvailableAuditCaseActionsUseCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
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
class AuditCaseUiRestController implements AuditCaseDetailApi {

    private static final String RESOURCE_AUDIT_CASE = "auditcase";
    private static final String OPERATION_READ = "read";

    private final PreziusAuthorizationService preziusAuthorizationService;
    private final GetAuditCaseQuery getAuditCaseQuery;
    private final DetermineAvailableAuditCaseActionsUseCase determineAvailableAuditCaseActionsUseCase;
    private final AuditCaseResponseMapper auditCaseResponseMapper;
    private final AuditCaseActionsResponseMapper auditCaseActionsResponseMapper;

    @Override
    @PreAuthorize("hasRole('auditcase', 'read')")
    public ResponseEntity<AuditCaseDetailDto> getAuditCase(final UUID auditCaseId) {
        final GetAuditCaseQuery.Output output = getAuditCaseQuery.get(buildInput(auditCaseId));
        return ResponseEntity.ok(auditCaseResponseMapper.toDto(output.auditCase()));
    }

    @Override
    @PreAuthorize("hasRole('auditcase', 'read')")
    public ResponseEntity<GetActionListResponseDto> getAuditCaseActions(final UUID auditCaseId) {
        final DetermineAvailableAuditCaseActionsUseCase.Output output =
                determineAvailableAuditCaseActionsUseCase.process(buildInput(auditCaseId));
        return ResponseEntity.ok(auditCaseActionsResponseMapper.toDto(output));
    }

    private AuditCaseAuthorizationServiceInput buildInput(final UUID auditCaseId) {
        final AuthorizationInfo authorizationInfo =
                preziusAuthorizationService.generateAuthorizationInfo(RESOURCE_AUDIT_CASE, OPERATION_READ);
        if (authorizationInfo.canAccessAll()) {
            return new AuditCaseAuthorizationServiceInput(auditCaseId, ActorType.EMPLOYEE_EMK, null);
        }
        if (authorizationInfo.allowedBusinessPartners() != null
                && authorizationInfo.allowedBusinessPartners().size() == 1) {
            return new AuditCaseAuthorizationServiceInput(
                    auditCaseId,
                    ActorType.BUSINESS_PARTNER,
                    authorizationInfo.allowedBusinessPartners().getFirst());
        }
        throw new AccessDeniedException("Authenticated user has no permission to read audit cases");
    }
}
