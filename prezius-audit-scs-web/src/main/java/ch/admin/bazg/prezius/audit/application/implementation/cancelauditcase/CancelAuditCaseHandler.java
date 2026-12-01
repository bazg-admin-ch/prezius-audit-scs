package ch.admin.bazg.prezius.audit.application.implementation.cancelauditcase;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.CancelAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.message.PublishAuditCaseCanceledEventPort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetAuditCasePort;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditStatusTransitionNotAllowedException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
class CancelAuditCaseHandler implements CancelAuditCaseUseCase {

    private final GetAuditCasePort getAuditCasePort;
    private final PublishAuditCaseCanceledEventPort publishAuditCaseCanceledEventPort;

    @Override
    public void cancel(final Input input) {
        final AuditCase auditCase = getAuditCasePort.getById(input.auditCaseId())
                .orElseThrow(() -> new AuditCaseNotFoundException(input.auditCaseId()));

        if (auditCase.getStatus() == AuditStatus.CANCELED) {
            return;
        }
        if (!input.forced() && !auditCase.canCancel()) {
            throw new AuditStatusTransitionNotAllowedException(auditCase.getStatus(), AuditStatus.CANCELED);
        }

        auditCase.cancel(input.cancelReason());
        publishAuditCaseCanceledEventPort.publishAuditCaseCanceledEvent(auditCase);
    }
}
