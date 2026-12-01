package ch.admin.bazg.prezius.audit.application.implementation.trackfileupload;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.TrackFileUploadUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetAuditCasePort;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@Transactional
class TrackFileUploadHandler implements TrackFileUploadUseCase {

    private final GetAuditCasePort getAuditCasePort;

    @Override
    public void process(final Input input) {
        if (input.documentType() == DocumentType.AUDIT_PROOF) {
            getAuditCase(input.auditCaseId()).trackAuditProofUploaded(input.fileId(), input.fileName(), input.uploadedAt());
        } else if (input.documentType() == DocumentType.AUDIT_REPORT) {
            getAuditCase(input.auditCaseId()).trackAuditReportUploaded();
        }
    }

    private AuditCase getAuditCase(final UUID auditCaseId) {
        return getAuditCasePort.getById(auditCaseId)
                .orElseThrow(() -> new AuditCaseNotFoundException(auditCaseId));
    }
}
