package ch.admin.bazg.prezius.audit.adapter.in.kafka;

import ch.admin.bazg.prezius.PreziusFileDeletedEvent;
import ch.admin.bazg.prezius.PreziusFileUploadedEvent;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.TrackFileDeletionUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.TrackFileUploadUseCase;
import ch.admin.bazg.prezius.common.domain.documents.DocumentType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Mapper(componentModel = "spring")
interface PreziusFileEventMapper {

    @Mapping(target = "auditCaseId", source = "payload.correlationId")
    @Mapping(target = "fileId", source = "references.fileUploadedReference.fileId")
    @Mapping(target = "fileName", source = "references.fileUploadedReference.fileName")
    @Mapping(target = "documentType", source = "payload.documentType")
    @Mapping(target = "uploadedAt", source = "identity.created")
    TrackFileUploadUseCase.Input toInput(PreziusFileUploadedEvent event);

    @Mapping(target = "auditCaseId", source = "payload.correlationId")
    @Mapping(target = "fileId", source = "references.fileDeletedReference.fileId")
    @Mapping(target = "documentType", source = "payload.documentType")
    @Mapping(target = "wasLastFileOfDocument", source = "payload.wasLastFileOfDocument")
    TrackFileDeletionUseCase.Input toInput(PreziusFileDeletedEvent event);

    /**
     * File events are published for all document types, unknown values are mapped to null.
     */
    default DocumentType toDocumentType(final String documentType) {
        try {
            return documentType == null ? null : DocumentType.valueOf(documentType);
        } catch (final IllegalArgumentException e) {
            return null;
        }
    }

    default LocalDateTime toLocalDateTime(final Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneId.systemDefault());
    }
}
