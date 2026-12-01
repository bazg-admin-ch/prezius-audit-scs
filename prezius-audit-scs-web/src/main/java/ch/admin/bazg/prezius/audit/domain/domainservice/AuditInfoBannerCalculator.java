package ch.admin.bazg.prezius.audit.domain.domainservice;

import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReview;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditScheduling;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.AUDIT_DATE_ACCEPTANCE_REQUIRED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.AUDIT_DATE_CONFIRMATION_REQUIRED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.AUDIT_DATE_PROPOSALS_REQUIRED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.AUDIT_ONGOING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.AWAITING_AUDIT_PROPOSAL;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.AWAITING_EMK_CONFIRMATION;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.CANCELED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.CLOSED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.CLOSE_AUDIT;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.DOCUMENTS_REQUIRED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.DOCUMENTS_SUBMITTED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.INITIAL_DOCUMENTS_REQUIRED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.INITIAL_DOCUMENTS_SUBMITTED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.SCHEDULE_REQUIRED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.SUBMIT_DOCUMENTS_FOR_REVIEW;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.UPLOAD_REPORT;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class AuditInfoBannerCalculator {

    public static List<AuditInfoBannerKey> resolve(final AuditCase auditCase, final ActorType actor) {
        Objects.requireNonNull(auditCase, "auditCase");
        Objects.requireNonNull(actor, "actor");
        return switch (auditCase.getStatus()) {
            case CLOSED -> List.of(CLOSED);
            case CANCELED -> List.of(CANCELED);
            case PLANNING, REVIEWING_DOCUMENTS, AUDIT_ONGOING -> resolveOpenAudit(auditCase, actor);
        };
    }

    private static List<AuditInfoBannerKey> resolveOpenAudit(final AuditCase auditCase, final ActorType actor) {
        final List<AuditInfoBannerKey> keys = new ArrayList<>();
        if (auditCase.getStatus() != AuditStatus.AUDIT_ONGOING) {
            addSchedulingBanner(auditCase, actor, keys);
        }
        if (auditCase.getStatus() != AuditStatus.PLANNING) {
            addDocumentBanners(auditCase, actor, keys);
        }
        return actor == ActorType.EMPLOYEE_EMK
                ? List.copyOf(keys)
                : keys.stream().max(Comparator.comparingInt(AuditInfoBannerKey::businessPartnerPriority)).stream().toList();
    }

    private static void addSchedulingBanner(final AuditCase auditCase, final ActorType actor, final List<AuditInfoBannerKey> keys) {
        final AuditInfoBannerKey key = resolveSchedulingBanner(auditCase, actor);
        if (key != null) {
            keys.add(key);
        }
    }

    private static void addDocumentBanners(final AuditCase auditCase, final ActorType actor, final List<AuditInfoBannerKey> keys) {
        switch (actor) {
            case EMPLOYEE_EMK -> addEmployeeDocumentBanners(auditCase, keys);
            case BUSINESS_PARTNER -> addBusinessPartnerDocumentBanners(auditCase, keys);
        }
    }

    private static void addEmployeeDocumentBanners(final AuditCase auditCase, final List<AuditInfoBannerKey> keys) {
        final AuditDocumentReview review = auditCase.getDocumentReview();
        if (review != null) {
            switch (review.getStatus()) {
                case DOCUMENTS_REQUIRED -> keys.add(DOCUMENTS_REQUIRED);
                case DOCUMENTS_SUBMITTED -> keys.add(review.getFlaggedFileNames().isEmpty()
                        ? INITIAL_DOCUMENTS_SUBMITTED : DOCUMENTS_SUBMITTED);
                case COMPLETE -> { /* No document action remains. */ }
            }
        }
        if (auditCase.getStatus() == AuditStatus.AUDIT_ONGOING) {
            if (!auditCase.isReportUploaded()) {
                keys.add(UPLOAD_REPORT);
            }
            if (auditCase.canClose()) {
                keys.add(CLOSE_AUDIT);
            }
        }
    }

    private static void addBusinessPartnerDocumentBanners(final AuditCase auditCase, final List<AuditInfoBannerKey> keys) {
        final AuditDocumentReview review = auditCase.getDocumentReview();
        if (review == null) {
            return;
        }
        final AuditInfoBannerKey key = switch (review.getStatus()) {
            case DOCUMENTS_REQUIRED -> requiredDocumentsBanner(auditCase, review);
            case DOCUMENTS_SUBMITTED -> submittedDocumentsBanner(auditCase);
            case COMPLETE -> auditCase.getStatus() == AuditStatus.AUDIT_ONGOING
                    ? AUDIT_ONGOING : null;
        };
        if (key != null) {
            keys.add(key);
        }
    }

    private static AuditInfoBannerKey requiredDocumentsBanner(final AuditCase auditCase, final AuditDocumentReview review) {
        // Submission wins the priority-30 tie with initial guidance after the first upload.
        if (auditCase.canSubmitAuditDocuments()) {
            return SUBMIT_DOCUMENTS_FOR_REVIEW;
        }
        // Keep the request visible even if all previously uploaded files were deleted.
        if (!review.getFlaggedFileNames().isEmpty()) {
            return DOCUMENTS_REQUIRED;
        }
        return auditCase.getStatus() == AuditStatus.REVIEWING_DOCUMENTS
                ? INITIAL_DOCUMENTS_REQUIRED : null;
    }

    private static AuditInfoBannerKey submittedDocumentsBanner(final AuditCase auditCase) {
        return auditCase.getStatus() == AuditStatus.AUDIT_ONGOING
                ? AUDIT_ONGOING : DOCUMENTS_SUBMITTED;
    }

    private static AuditInfoBannerKey resolveSchedulingBanner(final AuditCase auditCase, final ActorType actor) {
        final AuditScheduling scheduling = auditCase.getScheduling();
        if (scheduling == null) {
            return actor == ActorType.EMPLOYEE_EMK && auditCase.getStatus() == AuditStatus.PLANNING
                    ? SCHEDULE_REQUIRED : null;
        }
        if (auditCase.getAuditOn() != null) {
            return null;
        }
        return actor == ActorType.EMPLOYEE_EMK
                ? employeeSchedulingBanner(scheduling) : businessPartnerSchedulingBanner(scheduling);
    }

    private static AuditInfoBannerKey employeeSchedulingBanner(final AuditScheduling scheduling) {
        return switch (scheduling.getStatus()) {
            case AWAITING_EMK_CONFIRMATION -> AUDIT_DATE_CONFIRMATION_REQUIRED;
            case AWAITING_BP_RESPONSE -> AWAITING_AUDIT_PROPOSAL;
        };
    }

    private static AuditInfoBannerKey businessPartnerSchedulingBanner(final AuditScheduling scheduling) {
        return switch (scheduling.getStatus()) {
            case AWAITING_BP_RESPONSE -> switch (scheduling.getMode()) {
                case DATE_RANGE -> AUDIT_DATE_PROPOSALS_REQUIRED;
                case BINDING_REQUEST -> AUDIT_DATE_ACCEPTANCE_REQUIRED;
            };
            case AWAITING_EMK_CONFIRMATION -> AWAITING_EMK_CONFIRMATION;
        };
    }
}
