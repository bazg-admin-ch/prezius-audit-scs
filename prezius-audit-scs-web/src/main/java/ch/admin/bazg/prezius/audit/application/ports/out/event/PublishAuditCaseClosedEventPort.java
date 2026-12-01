package ch.admin.bazg.prezius.audit.application.ports.out.event;

import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;

import java.util.UUID;

public interface PublishAuditCaseClosedEventPort {

    void publish(EventData eventData);

    record EventData(
            AuditOrigin auditOrigin,
            UUID auditCaseId,
            String auditCaseBusinessId,
            String businessPartnerId,
            UUID applicationId,
            String applicationBusinessId) {
    }
}
