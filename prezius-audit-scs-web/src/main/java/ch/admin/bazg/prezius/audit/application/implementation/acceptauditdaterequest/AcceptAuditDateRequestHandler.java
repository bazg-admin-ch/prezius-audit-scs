package ch.admin.bazg.prezius.audit.application.implementation.acceptauditdaterequest;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.AcceptAuditDateRequestUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditDocumentReviewStartedEventPort;
import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendAuditDateConfirmationPort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetAuditCasePort;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
class AcceptAuditDateRequestHandler implements AcceptAuditDateRequestUseCase {

    private final GetAuditCasePort getAuditCasePort;
    private final SendAuditDateConfirmationPort sendAuditDateConfirmationPort;
    private final PublishAuditDocumentReviewStartedEventPort publishAuditDocumentReviewStartedEventPort;

    @Override
    public void process(final Input input) {
        final AuditCase auditCase = getAuditCasePort.getById(input.auditCaseId())
                .orElseThrow(() -> new AuditCaseNotFoundException(input.auditCaseId()));
        if (!input.allowedBusinessPartnerIds().contains(auditCase.getBusinessPartner().getId())) {
            throw new AuditCaseNotOwnedByBusinessPartnerException(
                    auditCase, input.allowedBusinessPartnerIds().toString());
        }
        final boolean documentReviewStarted = auditCase.acceptAuditDateRequest();
        sendAuditDateConfirmationPort.send(new SendAuditDateConfirmationPort.Confirmation(
                auditCase.getId(), auditCase.getBusinessPartner().getId(),
                auditCase.getAuditOn(), auditCase.getAuditDurationInDays()));
        if (documentReviewStarted) {
            publishAuditDocumentReviewStartedEventPort.publish(
                    PublishAuditDocumentReviewStartedEventPort.EventData.from(auditCase));
        }
    }
}
