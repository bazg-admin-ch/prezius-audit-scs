package ch.admin.bazg.prezius.audit.application.implementation.uiinfo;

import ch.admin.bazg.prezius.audit.application.ports.common.AuditCaseAuthorizationServiceInput;
import ch.admin.bazg.prezius.audit.application.ports.in.query.GetAuditCaseQuery;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class GetAuditCaseHandler implements GetAuditCaseQuery {

    private final AuditCaseAuthorizationService auditCaseAuthorizationService;

    @Override
    @TransactionalReadReplica
    public Output get(final AuditCaseAuthorizationServiceInput input) {
        return new Output(auditCaseAuthorizationService.getAuditCase(input));
    }
}
