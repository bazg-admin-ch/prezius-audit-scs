package ch.admin.bazg.prezius.audit.adapter.in.rest.ui;

import ch.admin.bazg.prezius.audit.api.ui.api.AuditSchedulingApi;
import ch.admin.bazg.prezius.audit.api.ui.model.ConfirmAuditDateRequestDto;
import ch.admin.bazg.prezius.audit.api.ui.model.ProposeAuditDatesRequestDto;
import ch.admin.bazg.prezius.audit.api.ui.model.StartAuditSchedulingRequestDto;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.StartAuditSchedulingUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.AcceptAuditDateRequestUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.ConfirmAuditDateUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.ProposeAuditDatesUseCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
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
class AuditSchedulingRestController implements AuditSchedulingApi {

    private static final String RESOURCE_AUDIT_CASE = "auditcase";
    private static final String OPERATION_UPDATE = "update";

    private final PreziusAuthorizationService preziusAuthorizationService;
    private final StartAuditSchedulingUseCase startAuditSchedulingUseCase;
    private final ProposeAuditDatesUseCase proposeAuditDatesUseCase;
    private final AcceptAuditDateRequestUseCase acceptAuditDateRequestUseCase;
    private final ConfirmAuditDateUseCase confirmAuditDateUseCase;

    @Override
    @PreAuthorize("hasRole('auditcase', 'update')")
    public ResponseEntity<Void> acceptAuditDateRequest(final UUID auditCaseId) {
        final AuthorizationInfo authorizationInfo =
                preziusAuthorizationService.generateAuthorizationInfo(RESOURCE_AUDIT_CASE, OPERATION_UPDATE);
        if (authorizationInfo.canAccessAll()) {
            throw new AccessDeniedException("Only business partners can accept binding audit dates");
        }
        acceptAuditDateRequestUseCase.process(new AcceptAuditDateRequestUseCase.Input(
                auditCaseId, authorizationInfo.allowedBusinessPartners()));
        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("hasRole('auditcase', 'update')")
    public ResponseEntity<Void> confirmAuditDate(
            final UUID auditCaseId,
            final ConfirmAuditDateRequestDto confirmAuditDateRequestDto) {
        final AuthorizationInfo authorizationInfo =
                preziusAuthorizationService.generateAuthorizationInfo(RESOURCE_AUDIT_CASE, OPERATION_UPDATE);
        if (!authorizationInfo.canAccessAll()) {
            throw new AccessDeniedException("Only MA EMK users can confirm proposed audit dates");
        }
        confirmAuditDateUseCase.process(new ConfirmAuditDateUseCase.Input(
                auditCaseId, confirmAuditDateRequestDto.getAuditOn()));
        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("hasRole('auditcase', 'update')")
    public ResponseEntity<Void> proposeAuditDates(
            final UUID auditCaseId,
            final ProposeAuditDatesRequestDto proposeAuditDatesRequestDto) {
        final AuthorizationInfo authorizationInfo =
                preziusAuthorizationService.generateAuthorizationInfo(RESOURCE_AUDIT_CASE, OPERATION_UPDATE);
        proposeAuditDatesUseCase.process(new ProposeAuditDatesUseCase.Input(
                auditCaseId,
                authorizationInfo.allowedBusinessPartners(),
                proposeAuditDatesRequestDto.getProposedAuditDates()));
        return ResponseEntity.noContent().build();
    }

    @Override
    @PreAuthorize("hasRole('auditcase', 'update')")
    public ResponseEntity<Void> startAuditScheduling(
            final UUID auditCaseId,
            final StartAuditSchedulingRequestDto startAuditSchedulingRequestDto) {
        final AuthorizationInfo authorizationInfo =
                preziusAuthorizationService.generateAuthorizationInfo(RESOURCE_AUDIT_CASE, OPERATION_UPDATE);
        if (!authorizationInfo.canAccessAll()) {
            throw new AccessDeniedException("Only MA EMK users can start or restart audit scheduling");
        }
        startAuditSchedulingUseCase.process(new StartAuditSchedulingUseCase.Input(
                auditCaseId,
                SchedulingMode.valueOf(startAuditSchedulingRequestDto.getMode().getValue()),
                startAuditSchedulingRequestDto.getRequestedRangeStartOn(),
                startAuditSchedulingRequestDto.getRequestedRangeEndOn(),
                startAuditSchedulingRequestDto.getRequestedDate(),
                startAuditSchedulingRequestDto.getMessageToBp(),
                startAuditSchedulingRequestDto.getAuditDurationInDays()));
        return ResponseEntity.noContent().build();
    }

}
