package ch.admin.bazg.prezius.audit.adapter.out.jpa;

import ch.admin.bazg.prezius.audit.domain.persisted.UploadedFile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface UploadedFileRepository extends JpaRepository<UploadedFile, UUID> {
}
