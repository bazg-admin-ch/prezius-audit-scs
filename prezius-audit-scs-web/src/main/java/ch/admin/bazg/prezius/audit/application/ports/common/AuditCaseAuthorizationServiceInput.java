package ch.admin.bazg.prezius.audit.application.ports.common;

import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;

import java.util.UUID;

public record AuditCaseAuthorizationServiceInput(
        UUID auditCaseId,
        ActorType authenticatedActorType,
        String allowedBusinessPartnerId
) {
}
