package ch.admin.bazg.prezius.audit.adapter.in.kafka;

import ch.admin.bazg.prezius.PreziusFileDeletedEvent;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.TrackFileDeletionUseCase;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
class PreziusFileDeletedEventAdapter {

    private final TrackFileDeletionUseCase trackFileDeletionUseCase;
    private final PreziusFileEventMapper mapper;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusFileDeletedEvent event) {
        final TrackFileDeletionUseCase.Input input = mapper.toInput(event);
        if (input.documentType() == null) {
            log.warn("Ignoring PreziusFileDeletedEvent with unknown document type {}", event.getPayload().getDocumentType());
            return;
        }
        trackFileDeletionUseCase.process(input);
    }
}
