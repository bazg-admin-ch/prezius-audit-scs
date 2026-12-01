package ch.admin.bazg.prezius.audit.adapter.in.kafka;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.CancelAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetAuditCasePort;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.event.application.canceled.v1.PreziusApplicationCanceledEvent;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class PreziusApplicationCanceledEventAdapter {

    private final GetAuditCasePort getAuditCasePort;
    private final CancelAuditCaseUseCase cancelAuditCaseUseCase;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusApplicationCanceledEvent event) {
        final UUID applicationId = UUID.fromString(
                event.getReferences().getApplicationReference().getApplicationId());
        getAuditCasePort.getByApplicationId(applicationId)
                .filter(auditCase -> auditCase.getStatus() != AuditStatus.CANCELED)
                .ifPresent(auditCase -> cancelAuditCaseUseCase.cancel(new CancelAuditCaseUseCase.Input(
                        auditCase.getId(),
                        CancelAuditCaseUseCase.APPLICATION_CANCELED_REASON,
                        true)));
    }
}
