package ch.admin.bazg.prezius.audit.application.ports.in.usecase;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

@Validated
public interface CancelAuditCaseUseCase {

    String APPLICATION_CANCELED_REASON = "Application canceled";

    void cancel(@Valid @NotNull Input input);

    record Input(
            @NotNull UUID auditCaseId,
            @NotBlank @Size(max = 1000) String cancelReason,
            boolean forced) {

        public Input(final UUID auditCaseId, final String cancelReason) {
            this(auditCaseId, cancelReason, false);
        }
    }
}
