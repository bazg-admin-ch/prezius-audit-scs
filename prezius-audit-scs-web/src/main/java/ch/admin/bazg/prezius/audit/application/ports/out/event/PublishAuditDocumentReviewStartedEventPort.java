package ch.admin.bazg.prezius.audit.application.ports.out.event;

import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;

import java.util.UUID;

public interface PublishAuditDocumentReviewStartedEventPort {

    void publish(EventData eventData);

    record EventData(
            AuditOrigin auditOrigin,
            UUID auditCaseId,
            String auditCaseBusinessId,
            String businessPartnerId,
            UUID applicationId,
            String applicationBusinessId) {

        public static EventData from(final AuditCase auditCase) {
            final boolean isApplicationAuditCase = auditCase instanceof ApplicationAuditCase;
            final ApplicationAuditCase applicationAuditCase = isApplicationAuditCase
                    ? (ApplicationAuditCase) auditCase : null;
            return new EventData(
                    auditCase.getOrigin(),
                    auditCase.getId(),
                    auditCase.getBusinessId(),
                    auditCase.getBusinessPartner().getId(),
                    isApplicationAuditCase ? applicationAuditCase.getApplicationId() : null,
                    isApplicationAuditCase ? applicationAuditCase.getApplicationBusinessId() : null);
        }
    }
}
