package ch.admin.bazg.prezius.audit.application.implementation.uiinfo;

import ch.admin.bazg.prezius.audit.application.ports.common.AuditCaseAuthorizationServiceInput;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.ResolveProgressTableUseCase;
import ch.admin.bazg.prezius.audit.domain.domainservice.AuditProgressCalculator;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseAccessDeniedException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReview;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@TransactionalReadReplica
class ResolveProgressTableHandler implements ResolveProgressTableUseCase {

    private final AuditCaseAuthorizationService auditCaseAuthorizationService;

    @Override
    public Output process(final AuditCaseAuthorizationServiceInput input) {
        if (input.authenticatedActorType() != ActorType.BUSINESS_PARTNER) {
            throw new AuditCaseAccessDeniedException("Only business partners may read audit progress");
        }
        final AuditCase auditCase = auditCaseAuthorizationService.getAuditCase(input);
        final AuditDocumentReview review = auditCase.getDocumentReview();
        return new Output(AuditProgressCalculator.calculate(
                auditCase.getStatus(), auditCase.getAuditOn(), review == null ? null : review.getStatus()));
    }
}
