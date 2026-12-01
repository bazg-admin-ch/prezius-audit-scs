package ch.admin.bazg.prezius.audit.application.implementation.close;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.CloseAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditCaseClosedEventPort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetAuditCasePort;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class CloseAuditCaseHandler implements CloseAuditCaseUseCase {

    private final GetAuditCasePort getAuditCasePort;
    private final PublishAuditCaseClosedEventPort publishAuditCaseClosedEventPort;

    @Override
    @Transactional
    public void close(final UUID auditCaseId) {
        final AuditCase auditCase = getAuditCasePort.getById(auditCaseId)
                .orElseThrow(() -> new AuditCaseNotFoundException(auditCaseId));
        auditCase.markClosed();

        final UUID applicationId;
        final String applicationBusinessId;
        if (auditCase instanceof ApplicationAuditCase applicationAuditCase) {
            applicationId = applicationAuditCase.getApplicationId();
            applicationBusinessId = applicationAuditCase.getApplicationBusinessId();
        } else {
            applicationId = null;
            applicationBusinessId = null;
        }

        publishAuditCaseClosedEventPort.publish(new PublishAuditCaseClosedEventPort.EventData(
                auditCase.getOrigin(),
                auditCase.getId(),
                auditCase.getBusinessId(),
                auditCase.getBusinessPartner().getId(),
                applicationId,
                applicationBusinessId));
    }
}
