package ch.admin.bazg.prezius.audit.application.implementation.deleteauditcase;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.DeleteAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.DeleteAuditCasePort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetAuditCasePort;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseCannotBeDeletedException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@Transactional
class DeleteAuditCaseHandler implements DeleteAuditCaseUseCase {

    private final GetAuditCasePort getAuditCasePort;
    private final DeleteAuditCasePort deleteAuditCasePort;

    @Override
    public void delete(final UUID auditCaseId) {
        final AuditCase auditCase = getAuditCasePort.getById(auditCaseId)
                .orElseThrow(() -> new AuditCaseNotFoundException(auditCaseId));
        if (!auditCase.canDelete()) {
            throw new AuditCaseCannotBeDeletedException(auditCaseId);
        }
        deleteAuditCasePort.delete(auditCase);
    }
}
