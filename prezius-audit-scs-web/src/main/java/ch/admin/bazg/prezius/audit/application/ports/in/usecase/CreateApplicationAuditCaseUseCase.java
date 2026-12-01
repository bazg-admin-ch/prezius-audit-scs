package ch.admin.bazg.prezius.audit.application.ports.in.usecase;

import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;

@Validated
public interface CreateApplicationAuditCaseUseCase {

    void process(@Valid @NotNull Input input);

    record Input(
            @NotEmpty String businessPartnerId,
            @NotNull RegistrationDetailType registrationDetailType,
            @NotNull UUID applicationId) {
    }
}
