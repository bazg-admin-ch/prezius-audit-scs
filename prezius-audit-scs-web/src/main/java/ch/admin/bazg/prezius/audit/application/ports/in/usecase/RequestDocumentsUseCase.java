package ch.admin.bazg.prezius.audit.application.ports.in.usecase;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.UUID;

@Validated
public interface RequestDocumentsUseCase {

    void process(@Valid @NotNull Input input);

    record Input(
            @NotNull UUID auditCaseId,
            @NotEmpty List<@NotBlank String> flaggedFileNames,
            @NotBlank @Size(max = 1000) String remark) {
    }
}
