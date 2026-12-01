package ch.admin.bazg.prezius.audit.application.ports.in.query;

import ch.admin.bazg.prezius.audit.application.ports.common.AuditCaseAuthorizationServiceInput;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

@Validated
public interface GetAuditCaseQuery {

    Output get(@NotNull @Valid AuditCaseAuthorizationServiceInput input);

    record Output(AuditCase auditCase) {
    }
}
