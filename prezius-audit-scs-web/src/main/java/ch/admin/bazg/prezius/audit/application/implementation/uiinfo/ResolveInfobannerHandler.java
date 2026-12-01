package ch.admin.bazg.prezius.audit.application.implementation.uiinfo;

import ch.admin.bazg.prezius.audit.application.ports.common.AuditCaseAuthorizationServiceInput;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.ResolveInfobannerUseCase;
import ch.admin.bazg.prezius.audit.domain.domainservice.AuditInfoBannerCalculator;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@TransactionalReadReplica
class ResolveInfobannerHandler implements ResolveInfobannerUseCase {

    private final AuditCaseAuthorizationService auditCaseAuthorizationService;

    @Override
    public Output process(final AuditCaseAuthorizationServiceInput input) {
        final AuditCase auditCase = auditCaseAuthorizationService.getAuditCase(input);
        return new Output(AuditInfoBannerCalculator.resolve(auditCase, input.authenticatedActorType()));
    }
}
