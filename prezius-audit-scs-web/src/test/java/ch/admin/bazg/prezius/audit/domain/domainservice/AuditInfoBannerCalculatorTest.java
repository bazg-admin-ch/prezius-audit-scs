package ch.admin.bazg.prezius.audit.domain.domainservice;

import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReviewGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditSchedulingGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.UploadedFile;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AuditInfoBannerCalculatorTest {
    private static final LocalDateTime REQUESTED_AT = LocalDateTime.of(2026, 10, 20, 12, 0);

    @ParameterizedTest
    @CsvSource({
            "PLANNING, EMPLOYEE_EMK, SCHEDULE_REQUIRED",
            "PLANNING, BUSINESS_PARTNER,",
            "REVIEWING_DOCUMENTS, EMPLOYEE_EMK,",
            "REVIEWING_DOCUMENTS, BUSINESS_PARTNER,",
            "AUDIT_ONGOING, EMPLOYEE_EMK, UPLOAD_REPORT",
            "AUDIT_ONGOING, BUSINESS_PARTNER,",
            "CLOSED, EMPLOYEE_EMK, CLOSED",
            "CLOSED, BUSINESS_PARTNER, CLOSED",
            "CANCELED, EMPLOYEE_EMK, CANCELED",
            "CANCELED, BUSINESS_PARTNER, CANCELED"
    })
    void givenAbsentDocumentReview_whenResolving_thenReturnsApplicableLifecycleBanner(
            final AuditStatus status, final ActorType actor, final AuditInfoBannerKey expected) {
        final ManualAuditCase audit = ManualAuditCaseGenerator.generate(builder -> builder
                .status(status).scheduling(null).documentReview(null).reportUploaded(false));

        assertThat(resolve(audit, actor)).isEqualTo(expected == null ? List.of() : List.of(expected));
    }

    @ParameterizedTest
    @CsvSource({
            "false, false, INITIAL_DOCUMENTS_REQUIRED",
            "false, true, SUBMIT_DOCUMENTS_FOR_REVIEW",
            "true, false, DOCUMENTS_REQUIRED",
            "true, true, SUBMIT_DOCUMENTS_FOR_REVIEW"
    })
    void givenRequiredDocuments_whenResolving_thenUsesSubmissionReadinessAndPreservesRequestsWithoutFiles(
            final boolean history, final boolean uploaded, final AuditInfoBannerKey expected) {
        final ManualAuditCase audit = audit(AuditStatus.REVIEWING_DOCUMENTS, DocumentReviewStatus.DOCUMENTS_REQUIRED,
                history, uploaded ? List.of(file(REQUESTED_AT.plusSeconds(1))) : List.of(), false);
        assertThat(resolve(audit, ActorType.BUSINESS_PARTNER)).containsExactly(expected);
    }

    @ParameterizedTest
    @CsvSource({"-1, DOCUMENTS_REQUIRED", "0, DOCUMENTS_REQUIRED", "1, SUBMIT_DOCUMENTS_FOR_REVIEW"})
    void givenRepeatRequest_whenResolving_thenRequiresUploadStrictlyAfterRequest(final int seconds, final AuditInfoBannerKey expected) {
        final ManualAuditCase audit = audit(AuditStatus.REVIEWING_DOCUMENTS, DocumentReviewStatus.DOCUMENTS_REQUIRED,
                true, List.of(file(REQUESTED_AT.plusSeconds(seconds))), false);
        assertThat(resolve(audit, ActorType.BUSINESS_PARTNER)).containsExactly(expected);
    }

    @ParameterizedTest
    @CsvSource({
            "AWAITING_BP_RESPONSE, DATE_RANGE, DOCUMENTS_REQUIRED, AUDIT_DATE_PROPOSALS_REQUIRED",
            "AWAITING_BP_RESPONSE, BINDING_REQUEST, DOCUMENTS_REQUIRED, AUDIT_DATE_ACCEPTANCE_REQUIRED",
            "AWAITING_EMK_CONFIRMATION, DATE_RANGE, DOCUMENTS_REQUIRED, DOCUMENTS_REQUIRED",
            "AWAITING_EMK_CONFIRMATION, DATE_RANGE, DOCUMENTS_SUBMITTED, AWAITING_EMK_CONFIRMATION"
    })
    void givenOverlappingPartnerConditions_whenResolving_thenSelectsHighestPriority(final SchedulingStatus schedulingStatus, final SchedulingMode mode,
                           final DocumentReviewStatus reviewStatus, final AuditInfoBannerKey expected) {
        final ManualAuditCase audit = audit(AuditStatus.REVIEWING_DOCUMENTS, reviewStatus, true, List.of(), false)
                .toBuilder().auditOn(null).scheduling(AuditSchedulingGenerator.generate(builder -> builder
                        .status(schedulingStatus).mode(mode))).build();
        assertThat(resolve(audit, ActorType.BUSINESS_PARTNER)).containsExactly(expected);
    }

    @ParameterizedTest
    @CsvSource({
            "DOCUMENTS_REQUIRED, false, DOCUMENTS_REQUIRED, UPLOAD_REPORT",
            "DOCUMENTS_SUBMITTED, false, DOCUMENTS_SUBMITTED, UPLOAD_REPORT",
            "DOCUMENTS_SUBMITTED, true, DOCUMENTS_SUBMITTED, CLOSE_AUDIT"
    })
    void givenMatchingEmployeeConditions_whenResolving_thenReturnsDocumentAndReportBanners(final DocumentReviewStatus status, final boolean report,
                                                      final AuditInfoBannerKey documents, final AuditInfoBannerKey reportBanner) {
        assertThat(resolve(audit(AuditStatus.AUDIT_ONGOING, status, true, List.of(), report), ActorType.EMPLOYEE_EMK))
                .containsExactly(documents, reportBanner);
    }

    @Test
    void givenEmployeeSchedulingAndDocuments_whenResolving_thenReturnsBothBanners() {
        final ManualAuditCase audit = audit(AuditStatus.REVIEWING_DOCUMENTS, DocumentReviewStatus.DOCUMENTS_SUBMITTED,
                false, List.of(), false).toBuilder().auditOn(null)
                .scheduling(AuditSchedulingGenerator.generate(builder -> builder.status(SchedulingStatus.AWAITING_EMK_CONFIRMATION)))
                .build();
        assertThat(resolve(audit, ActorType.EMPLOYEE_EMK)).containsExactly(
                AuditInfoBannerKey.AUDIT_DATE_CONFIRMATION_REQUIRED, AuditInfoBannerKey.INITIAL_DOCUMENTS_SUBMITTED);
    }

    @ParameterizedTest
    @CsvSource({
            "REVIEWING_DOCUMENTS, DOCUMENTS_SUBMITTED, DOCUMENTS_SUBMITTED",
            "AUDIT_ONGOING, DOCUMENTS_SUBMITTED, AUDIT_ONGOING",
            "AUDIT_ONGOING, COMPLETE, AUDIT_ONGOING",
            "AUDIT_ONGOING, DOCUMENTS_REQUIRED, DOCUMENTS_REQUIRED",
            "CLOSED, DOCUMENTS_REQUIRED, CLOSED",
            "CANCELED, DOCUMENTS_SUBMITTED, CANCELED"
    })
    void givenPartnerLifecycleState_whenResolving_thenReturnsApplicableBanner(final AuditStatus status, final DocumentReviewStatus review, final AuditInfoBannerKey expected) {
        assertThat(resolve(audit(status, review, true, List.of(), true), ActorType.BUSINESS_PARTNER)).containsExactly(expected);
    }

    @Test
    void givenCompleteOrRequiredReview_whenResolving_thenCloseGuidanceRequiresCompleteReview() {
        assertThat(resolve(audit(AuditStatus.AUDIT_ONGOING, DocumentReviewStatus.COMPLETE, false, List.of(), true),
                ActorType.EMPLOYEE_EMK)).containsExactly(AuditInfoBannerKey.CLOSE_AUDIT);
        assertThat(resolve(audit(AuditStatus.AUDIT_ONGOING, DocumentReviewStatus.DOCUMENTS_REQUIRED, true, List.of(), true),
                ActorType.EMPLOYEE_EMK)).containsExactly(AuditInfoBannerKey.DOCUMENTS_REQUIRED);
    }

    private ManualAuditCase audit(final AuditStatus status, final DocumentReviewStatus review, final boolean history,
                                  final List<UploadedFile> files, final boolean report) {
        return ManualAuditCaseGenerator.generate(builder -> builder.status(status).reportUploaded(report)
                .documentReview(AuditDocumentReviewGenerator.generate(review, document -> document
                        .flaggedFileNames(history ? List.of("proof.pdf") : List.of())
                        .lastRequestedAt(history ? REQUESTED_AT.atZone(ZoneId.systemDefault()) : null)
                        .uploadedFiles(files))));
    }

    private UploadedFile file(final LocalDateTime uploadedAt) {
        return new UploadedFile(UUID.randomUUID(), "proof.pdf", uploadedAt);
    }

    private List<AuditInfoBannerKey> resolve(final ManualAuditCase audit, final ActorType actor) {
        return AuditInfoBannerCalculator.resolve(audit, actor);
    }
}
