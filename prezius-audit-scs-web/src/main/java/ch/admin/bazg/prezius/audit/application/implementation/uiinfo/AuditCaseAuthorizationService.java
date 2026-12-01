package ch.admin.bazg.prezius.audit.application.implementation.uiinfo;

import ch.admin.bazg.prezius.audit.application.ports.common.AuditCaseAuthorizationServiceInput;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetAuditCasePort;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseAccessDeniedException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class AuditCaseAuthorizationService {

    private final GetAuditCasePort getAuditCasePort;

    AuditCase getAuditCase(final AuditCaseAuthorizationServiceInput input) {
        final AuditCase auditCase = getAuditCasePort.getById(input.auditCaseId())
                .orElseThrow(() -> new AuditCaseNotFoundException(input.auditCaseId()));

        if (input.authenticatedActorType() == ActorType.EMPLOYEE_EMK) {
            return auditCase;
        }
        if (input.authenticatedActorType() == ActorType.BUSINESS_PARTNER
                && input.allowedBusinessPartnerId() != null
                && input.allowedBusinessPartnerId().equals(auditCase.getBusinessPartner().getId())) {
            return auditCase;
        }
        if (input.authenticatedActorType() == ActorType.BUSINESS_PARTNER) {
            throw new AuditCaseNotOwnedByBusinessPartnerException(auditCase, input.allowedBusinessPartnerId());
        }
        throw new AuditCaseAccessDeniedException("Authenticated actor is not allowed to read audit cases");
    }
}
