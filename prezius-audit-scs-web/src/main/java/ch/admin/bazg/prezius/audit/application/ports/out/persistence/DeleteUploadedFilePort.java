package ch.admin.bazg.prezius.audit.application.ports.out.persistence;

import java.util.UUID;

public interface DeleteUploadedFilePort {

    void deleteByFileId(UUID fileId);
}
