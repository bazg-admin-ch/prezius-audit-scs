package ch.admin.bazg.prezius.audit.application.implementation.updateauditdate;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.UpdateAuditDateUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetAuditCasePort;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseCannotBeUpdatedException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
class UpdateAuditDateHandler implements UpdateAuditDateUseCase {

    private final GetAuditCasePort getAuditCasePort;

    @Override
    public void process(final Input input) {
        final AuditCase auditCase = getAuditCasePort.getById(input.auditCaseId())
                .orElseThrow(() -> new AuditCaseNotFoundException(input.auditCaseId()));

        if (auditCase.getStatus() != AuditStatus.AUDIT_ONGOING) {
            throw new AuditCaseCannotBeUpdatedException(auditCase.getId(), auditCase.getStatus());
        }

        auditCase.updateAuditDate(input.auditOn(), input.auditDurationInDays());
    }
}
