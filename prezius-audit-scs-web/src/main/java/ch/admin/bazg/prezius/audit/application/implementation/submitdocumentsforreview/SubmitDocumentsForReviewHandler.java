package ch.admin.bazg.prezius.audit.application.implementation.submitdocumentsforreview;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.SubmitDocumentsForReviewUseCase;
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
class SubmitDocumentsForReviewHandler implements SubmitDocumentsForReviewUseCase {

    private final GetAuditCasePort getAuditCasePort;

    @Override
    public void process(final Input input) {
        final AuditCase auditCase = getAuditCasePort.getById(input.auditCaseId())
                .orElseThrow(() -> new AuditCaseNotFoundException(input.auditCaseId()));
        if (!input.allowedBusinessPartnerIds().contains(auditCase.getBusinessPartner().getId())) {
            throw new AuditCaseNotOwnedByBusinessPartnerException(
                    auditCase, input.allowedBusinessPartnerIds().toString());
        }

        auditCase.submitAuditDocuments();
    }
}
