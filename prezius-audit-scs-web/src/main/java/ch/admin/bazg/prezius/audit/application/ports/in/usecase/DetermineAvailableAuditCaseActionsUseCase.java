package ch.admin.bazg.prezius.audit.application.ports.in.usecase;

import ch.admin.bazg.prezius.audit.application.ports.common.AuditCaseAuthorizationServiceInput;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.util.List;

@Validated
public interface DetermineAvailableAuditCaseActionsUseCase {

    Output process(@NotNull @Valid AuditCaseAuthorizationServiceInput input);

    record Output(List<ActionItem> actions) {
    }

    record ActionItem(
            AuditActionKey key,
            boolean enabled,
            boolean primary
    ) {
    }
}
