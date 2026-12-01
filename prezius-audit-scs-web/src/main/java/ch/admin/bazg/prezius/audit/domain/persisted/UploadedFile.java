package ch.admin.bazg.prezius.audit.domain.persisted;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "audit_case_uploaded_file")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UploadedFile {

    @Id
    private UUID fileId;

    @Column(nullable = false)
    private String fileName;

    @Column(nullable = false)
    private LocalDateTime uploadedAt;

    public UploadedFile(final UUID fileId, final String fileName, final LocalDateTime uploadedAt) {
        this.fileId = fileId;
        this.fileName = fileName;
        this.uploadedAt = uploadedAt;
    }
}
