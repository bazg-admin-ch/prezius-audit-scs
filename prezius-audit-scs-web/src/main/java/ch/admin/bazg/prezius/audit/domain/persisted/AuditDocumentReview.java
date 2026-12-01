package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import lombok.AccessLevel;
import org.hibernate.Hibernate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PROTECTED)
@Builder(toBuilder = true)
@Embeddable
public class AuditDocumentReview {

    @Enumerated(EnumType.STRING)
    private DocumentReviewStatus status;

    private ZonedDateTime lastRequestedAt;

    @Column(length = 1000)
    private String lastRequestRemark;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "audit_case_flagged_file_name", joinColumns = @JoinColumn(name = "audit_case_id"))
    @Column(name = "file_name")
    @Builder.Default
    private List<String> flaggedFileNames = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "audit_case_id", nullable = false, updatable = false)
    @Builder.Default
    private List<UploadedFile> uploadedFiles = new ArrayList<>();

    static AuditDocumentReview createRequired() {
        return AuditDocumentReview.builder().status(DocumentReviewStatus.DOCUMENTS_REQUIRED).build();
    }

    void requestDocuments(final List<String> fileNames, final String remark, final ZonedDateTime requestedAt) {
        this.status = DocumentReviewStatus.DOCUMENTS_REQUIRED;
        this.lastRequestedAt = requestedAt;
        this.lastRequestRemark = remark;
        this.flaggedFileNames.clear();
        this.flaggedFileNames.addAll(fileNames);
    }

    void submit() {
        this.status = DocumentReviewStatus.DOCUMENTS_SUBMITTED;
    }

    void complete() {
        this.status = DocumentReviewStatus.COMPLETE;
    }

    boolean addUploadedFile(final UUID fileId, final String fileName, final LocalDateTime uploadedAt) {
        if (uploadedFiles.stream().anyMatch(file -> file.getFileId().equals(fileId))) {
            return false;
        }
        uploadedFiles.add(new UploadedFile(fileId, fileName, uploadedAt));
        return true;
    }

    boolean removeUploadedFile(final UUID fileId) {
        return uploadedFiles.removeIf(file -> file.getFileId().equals(fileId));
    }

    /**
     * Hibernate 7 always materializes an embeddable, even when every mapped column is null.
     * Used by AuditCase's @PostLoad callback to normalize such an "empty" instance back to null.
     */
    void initializeCollections() {
        Hibernate.initialize(flaggedFileNames);
        Hibernate.initialize(uploadedFiles);
    }

    boolean isEmpty() {
        return status == null
                && lastRequestedAt == null
                && lastRequestRemark == null
                && (flaggedFileNames == null || flaggedFileNames.isEmpty())
                && (uploadedFiles == null || uploadedFiles.isEmpty());
    }
}
