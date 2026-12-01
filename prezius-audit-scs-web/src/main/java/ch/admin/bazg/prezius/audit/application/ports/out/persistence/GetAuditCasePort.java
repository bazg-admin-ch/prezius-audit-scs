package ch.admin.bazg.prezius.audit.application.ports.out.persistence;

import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GetAuditCasePort {

    Optional<AuditCase> getById(UUID auditCaseId);

    List<UUID> findIdsDueForAuditDateReminder(LocalDate today);

    Optional<ApplicationAuditCase> getByApplicationId(UUID applicationId);
}
