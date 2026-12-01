package ch.admin.bazg.prezius.audit.application.ports.in.usecase;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDate;
import java.util.UUID;

@Validated
public interface ConfirmAuditDateUseCase {

    void process(@Valid @NotNull Input input);

    record Input(@NotNull UUID auditCaseId, @NotNull LocalDate auditOn) {
    }
}
