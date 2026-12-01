package ch.admin.bazg.prezius.audit.application.ports.in.usecase;

import ch.admin.bazg.prezius.audit.domain.valueobject.LegalBasis;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

@Validated
public interface CreateManualAuditCaseUseCase {

    UUID create(@Valid @NotNull Input input);

    record Input(@NotBlank String businessPartnerId, @NotNull LegalBasis legalBasis) {
    }
}
