package ch.admin.bazg.prezius.audit.application.ports.out.notification;

import java.util.UUID;

public interface SendDocumentsRequestedNotificationPort {

    void send(DocumentsRequested notification);

    record DocumentsRequested(UUID auditCaseId, String auditCaseBusinessId, String businessPartnerId) {
    }
}
