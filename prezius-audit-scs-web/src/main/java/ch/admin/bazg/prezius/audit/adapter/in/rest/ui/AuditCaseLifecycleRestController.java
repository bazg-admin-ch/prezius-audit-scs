package ch.admin.bazg.prezius.audit.adapter.in.rest.ui;

import ch.admin.bazg.prezius.audit.api.ui.api.AuditCaseLifecycleApi;
import ch.admin.bazg.prezius.audit.api.ui.model.CancelAuditCaseRequestDto;
import ch.admin.bazg.prezius.audit.api.ui.model.CreateManualAuditCase201Response;
import ch.admin.bazg.prezius.audit.api.ui.model.CreateManualAuditCaseRequestDto;
import ch.admin.bazg.prezius.audit.api.ui.model.UpdateAuditDateRequest;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.CancelAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.CreateManualAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.DeleteAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.LegalBasis;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.CloseAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.StartAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.UpdateAuditDateUseCase;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.authorization.PreziusAuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
class AuditCaseLifecycleRestController implements AuditCaseLifecycleApi {

    private static final String RESOURCE_AUDIT_CASE = "auditcase";
    private static final String OPERATION_UPDATE = "update";

    private final PreziusAuthorizationService preziusAuthorizationService;
    private final CancelAuditCaseUseCase cancelAuditCaseUseCase;
    private final CloseAuditCaseUseCase closeAuditCaseUseCase;
    private final StartAuditCaseUseCase startAuditCaseUseCase;
    private final UpdateAuditDateUseCase updateAuditDateUseCase;
    private final CreateManualAuditCaseUseCase createManualAuditCaseUseCase;
    private final DeleteAuditCaseUseCase deleteAuditCaseUseCase;

    @Override
    @PreAuthorize("hasRole('auditcase', 'update')")
    public ResponseEntity<Void> cancelAuditCase(
            final UUID auditCaseId,
            final CancelAuditCaseRequestDto cancelAuditCaseRequestDto) {
        final AuthorizationInfo authorizationInfo =
                preziusAuthorizationService.generateAuthorizationInfo(RESOURCE_AUDIT_CASE, OPERATION_UPDATE);
        if (!authorizationInfo.canAccessAll()) {
            throw new AccessDeniedException("Only MA EMK users can cancel audit cases");
        }
        cancelAuditCaseUseCase.cancel(new CancelAuditCaseUseCase.Input(
                auditCaseId,
                cancelAuditCaseRequestDto.getCancelReason(),
                false));
        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("hasRole('auditcase', 'update')")
    public ResponseEntity<Void> closeAuditCase(final UUID auditCaseId) {
        final AuthorizationInfo authorizationInfo =
                preziusAuthorizationService.generateAuthorizationInfo(RESOURCE_AUDIT_CASE, OPERATION_UPDATE);
        if (!authorizationInfo.canAccessAll()) {
            throw new AccessDeniedException("Only MA EMK users may close audit cases");
        }
        closeAuditCaseUseCase.close(auditCaseId);
        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("hasRole('auditcase', 'create')")
    public ResponseEntity<CreateManualAuditCase201Response> createManualAuditCase(
            final CreateManualAuditCaseRequestDto createManualAuditCaseRequestDto) {
        requireEmployee("create");
        final UUID id = createManualAuditCaseUseCase.create(new CreateManualAuditCaseUseCase.Input(
                createManualAuditCaseRequestDto.getBusinessPartnerId(),
                LegalBasis.valueOf(createManualAuditCaseRequestDto.getLegalBasis().name())));
        return ResponseEntity.status(HttpStatus.CREATED).body(new CreateManualAuditCase201Response().id(id));
    }

    @Override
    @PreAuthorize("hasRole('auditcase', 'delete')")
    public ResponseEntity<Void> deleteManualAuditCase(final UUID auditCaseId) {
        requireEmployee("delete");
        deleteAuditCaseUseCase.delete(auditCaseId);
        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("hasRole('auditcase', 'update')")
    public ResponseEntity<Void> startAuditCase(final UUID auditCaseId) {
        final AuthorizationInfo authorizationInfo =
                preziusAuthorizationService.generateAuthorizationInfo(RESOURCE_AUDIT_CASE, OPERATION_UPDATE);
        if (!authorizationInfo.canAccessAll()) {
            throw new AccessDeniedException("Only MA EMK users can start audit cases");
        }
        startAuditCaseUseCase.start(auditCaseId);
        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("hasRole('auditcase', 'update')")
    public ResponseEntity<Void> updateAuditDate(
            final UUID auditCaseId,
            final UpdateAuditDateRequest updateAuditDateRequest) {
        final AuthorizationInfo authorizationInfo =
                preziusAuthorizationService.generateAuthorizationInfo(RESOURCE_AUDIT_CASE, OPERATION_UPDATE);
        if (!authorizationInfo.canAccessAll()) {
            throw new AccessDeniedException("Authenticated user has no employee-wide permission to update audit cases");
        }
        updateAuditDateUseCase.process(new UpdateAuditDateUseCase.Input(
                auditCaseId,
                updateAuditDateRequest.getAuditOn(),
                updateAuditDateRequest.getAuditDurationInDays()));
        return ResponseEntity.noContent().build();
    }

    private void requireEmployee(final String operation) {
        if (!preziusAuthorizationService.generateAuthorizationInfo(RESOURCE_AUDIT_CASE, operation).canAccessAll()) {
            throw new AccessDeniedException("Only MA EMK users may " + operation + " manual audit cases");
        }
    }
}
