package ch.admin.bazg.prezius.audit.application.implementation.requestdocuments;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.RequestDocumentsUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditDocumentsRequestedEventPort;
import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendDocumentsRequestedNotificationPort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetAuditCasePort;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
class RequestDocumentsHandler implements RequestDocumentsUseCase {

    private final GetAuditCasePort getAuditCasePort;
    private final SendDocumentsRequestedNotificationPort sendDocumentsRequestedNotificationPort;
    private final PublishAuditDocumentsRequestedEventPort publishAuditDocumentsRequestedEventPort;

    @Override
    public void process(final Input input) {
        final AuditCase auditCase = getAuditCasePort.getById(input.auditCaseId())
                .orElseThrow(() -> new AuditCaseNotFoundException(input.auditCaseId()));

        auditCase.requestDocuments(input.flaggedFileNames(), input.remark());

        sendDocumentsRequestedNotificationPort.send(new SendDocumentsRequestedNotificationPort.DocumentsRequested(
                auditCase.getId(),
                auditCase.getBusinessId(),
                auditCase.getBusinessPartner().getId()));
        publishAuditDocumentsRequestedEventPort.publish(new PublishAuditDocumentsRequestedEventPort.EventData(
                auditCase.getOrigin(),
                auditCase.getId(),
                auditCase.getBusinessId(),
                auditCase.getBusinessPartner().getId(),
                auditCase.getDocumentReview().getLastRequestedAt(),
                auditCase.getDocumentReview().getFlaggedFileNames()));
    }
}
