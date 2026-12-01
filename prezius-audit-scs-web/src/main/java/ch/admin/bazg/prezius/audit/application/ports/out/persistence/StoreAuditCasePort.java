package ch.admin.bazg.prezius.audit.application.ports.out.persistence;

import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;

public interface StoreAuditCasePort {

    AuditCase store(AuditCase auditCase);
}
