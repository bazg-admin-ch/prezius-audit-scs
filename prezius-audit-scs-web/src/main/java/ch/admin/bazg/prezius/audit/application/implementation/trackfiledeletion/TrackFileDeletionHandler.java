package ch.admin.bazg.prezius.audit.application.implementation.trackfiledeletion;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.TrackFileDeletionUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.DeleteUploadedFilePort;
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
class TrackFileDeletionHandler implements TrackFileDeletionUseCase {

    private final GetAuditCasePort getAuditCasePort;
    private final DeleteUploadedFilePort deleteUploadedFilePort;

    @Override
    public void process(final Input input) {
        if (input.documentType() == DocumentType.AUDIT_PROOF) {
            if (getAuditCase(input.auditCaseId()).trackAuditProofDeleted(input.fileId())) {
                deleteUploadedFilePort.deleteByFileId(input.fileId());
            }
        } else if (input.documentType() == DocumentType.AUDIT_REPORT && input.wasLastFileOfDocument()) {
            getAuditCase(input.auditCaseId()).trackAuditReportDeleted();
        }
    }

    private AuditCase getAuditCase(final UUID auditCaseId) {
        return getAuditCasePort.getById(auditCaseId)
                .orElseThrow(() -> new AuditCaseNotFoundException(auditCaseId));
    }
}
