package ch.admin.bazg.prezius.audit.adapter.in.kafka;

import ch.admin.bazg.prezius.PreziusFileUploadedEvent;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.TrackFileUploadUseCase;
import ch.admin.bit.jeap.messaging.idempotence.messagehandler.IdempotentMessageHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
class PreziusFileUploadedEventAdapter {

    private final TrackFileUploadUseCase trackFileUploadUseCase;
    private final PreziusFileEventMapper mapper;

    @Transactional
    @IdempotentMessageHandler
    public void process(final PreziusFileUploadedEvent event) {
        final TrackFileUploadUseCase.Input input = mapper.toInput(event);
        if (input.documentType() == null) {
            log.warn("Ignoring PreziusFileUploadedEvent with unknown document type {}", event.getPayload().getDocumentType());
            return;
        }
        trackFileUploadUseCase.process(input);
    }
}
