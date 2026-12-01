package ch.admin.bazg.prezius.audit.application.ports.in.usecase;

import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

@Validated
public interface DeleteAuditCaseUseCase {

    void delete(@NotNull UUID auditCaseId);
}
