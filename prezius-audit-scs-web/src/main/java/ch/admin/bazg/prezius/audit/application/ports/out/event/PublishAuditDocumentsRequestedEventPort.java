package ch.admin.bazg.prezius.audit.application.ports.out.event;

import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

public interface PublishAuditDocumentsRequestedEventPort {

    void publish(EventData eventData);

    record EventData(
            AuditOrigin auditOrigin,
            UUID auditCaseId,
            String auditCaseBusinessId,
            String businessPartnerId,
            ZonedDateTime requestedAt,
            List<String> flaggedFileNames) {
    }
}
