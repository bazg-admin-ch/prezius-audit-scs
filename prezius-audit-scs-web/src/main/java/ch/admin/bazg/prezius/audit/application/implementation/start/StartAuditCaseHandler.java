package ch.admin.bazg.prezius.audit.application.implementation.start;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.StartAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditStartedEventPort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetAuditCasePort;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCannotBeStartedException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class StartAuditCaseHandler implements StartAuditCaseUseCase {

    private final GetAuditCasePort getAuditCasePort;
    private final PublishAuditStartedEventPort publishAuditStartedEventPort;

    @Override
    @Transactional
    public void start(final UUID auditCaseId) {
        final AuditCase auditCase = getAuditCasePort.getById(auditCaseId)
                .orElseThrow(() -> new AuditCaseNotFoundException(auditCaseId));
        if (!auditCase.canStart()) {
            throw new AuditCannotBeStartedException(auditCaseId);
        }
        auditCase.markStarted();
        publishAuditStartedEventPort.publish(PublishAuditStartedEventPort.EventData.from(auditCase));
    }
}
