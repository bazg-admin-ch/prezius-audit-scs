package ch.admin.bazg.prezius.audit.adapter.in.kafka;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.SynchronizeBusinessPartnersUseCase;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerCreatedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class DatahubBusinessPartnerCreatedEventAdapter {

    private final SynchronizeBusinessPartnersUseCase synchronizeBusinessPartnersUseCase;

    @Transactional
    @IdempotentMessageHandler
    public void process(final DatahubBusinesspartnerCreatedEvent event) {
        synchronizeBusinessPartnersUseCase.synchronizeOne(event.getReferences().getBusinesspartnerId().getId());
    }
}
