package ch.admin.bazg.prezius.audit.application.ports.out.notification;

import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;

import java.time.LocalDate;
import java.util.UUID;

public interface SendAuditSchedulingNotificationPort {

    void send(Notification notification);

    record Notification(
            UUID auditCaseId,
            String businessPartnerId,
            SchedulingMode mode,
            LocalDate requestedRangeStartOn,
            LocalDate requestedRangeEndOn,
            LocalDate requestedDate,
            String messageToBp) {
    }
}
