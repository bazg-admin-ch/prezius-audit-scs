package ch.admin.bazg.prezius.audit.application.ports.in.usecase;

import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

@Validated
public interface TrackFileDeletionUseCase {

    void process(@Valid @NotNull Input input);

    record Input(
            @NotNull UUID auditCaseId,
            @NotNull UUID fileId,
            @NotNull DocumentType documentType,
            boolean wasLastFileOfDocument) {
    }
}
