package ch.admin.bazg.prezius.audit.adapter.in.kafka;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.CreateApplicationAuditCaseUseCase;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import ch.admin.bazg.prezius.event.application.accepted.v1.PreziusApplicationAcceptedEvent;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class PreziusApplicationAcceptedEventAdapter {

    private final CreateApplicationAuditCaseUseCase createApplicationAuditCaseUseCase;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusApplicationAcceptedEvent event) {
        final var applicationReference = event.getReferences().getApplicationReference();
        final var businessPartnerReference = event.getReferences().getBusinessPartnerReference();
        final CreateApplicationAuditCaseUseCase.Input input = new CreateApplicationAuditCaseUseCase.Input(
                businessPartnerReference.getBusinessPartnerId(),
                RegistrationDetailType.fromName(applicationReference.getRegistrationDetailType().name()),
                UUID.fromString(applicationReference.getApplicationId()));
        createApplicationAuditCaseUseCase.process(input);
    }
}
