package ch.admin.bazg.prezius.audit.application.ports.out.message;

import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;

public interface PublishAuditCaseCanceledEventPort {

    void publishAuditCaseCanceledEvent(AuditCase auditCase);
}
