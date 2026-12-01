package ch.admin.bazg.prezius.audit.application.implementation.confirmauditdate;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.ConfirmAuditDateUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditDocumentReviewStartedEventPort;
import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendAuditDateConfirmationPort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetAuditCasePort;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
class ConfirmAuditDateHandler implements ConfirmAuditDateUseCase {

    private final GetAuditCasePort getAuditCasePort;
    private final SendAuditDateConfirmationPort sendAuditDateConfirmationPort;
    private final PublishAuditDocumentReviewStartedEventPort publishAuditDocumentReviewStartedEventPort;

    @Override
    public void process(final Input input) {
        final AuditCase auditCase = getAuditCasePort.getById(input.auditCaseId())
                .orElseThrow(() -> new AuditCaseNotFoundException(input.auditCaseId()));
        final boolean documentReviewStarted = auditCase.confirmProposedAuditDate(input.auditOn());
        sendAuditDateConfirmationPort.send(new SendAuditDateConfirmationPort.Confirmation(
                auditCase.getId(), auditCase.getBusinessPartner().getId(),
                auditCase.getAuditOn(), auditCase.getAuditDurationInDays()));
        if (documentReviewStarted) {
            publishAuditDocumentReviewStartedEventPort.publish(
                    PublishAuditDocumentReviewStartedEventPort.EventData.from(auditCase));
        }
    }
}
