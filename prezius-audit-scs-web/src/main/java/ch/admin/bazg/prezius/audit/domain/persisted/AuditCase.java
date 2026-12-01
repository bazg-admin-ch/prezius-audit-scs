package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.domainservice.AuditBusinessCalendar;
import ch.admin.bazg.prezius.audit.domain.domainservice.AuditStatusTransitionService;
import ch.admin.bazg.prezius.audit.domain.exception.AuditSchedulingCannotBeStartedException;
import ch.admin.bazg.prezius.audit.domain.exception.DocumentsCannotBeRequestedException;
import ch.admin.bazg.prezius.audit.domain.exception.DocumentsCannotBeSubmittedException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditDateRequestCannotBeAcceptedException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditDateCannotBeConfirmedException;
import ch.admin.bazg.prezius.audit.domain.exception.ConfirmedAuditDateIsNotProposedException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditDatesCannotBeProposedException;
import ch.admin.bazg.prezius.audit.domain.exception.ProposalIsNotWithinDateRangeException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditStatusTransitionNotAllowedException;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.LegalBasis;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PostLoad;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "audit_case")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "origin", discriminatorType = DiscriminatorType.STRING)
public abstract class AuditCase {

    public static final int AUDIT_DATE_REMINDER_DAYS_AHEAD = 14;

    @Id
    protected final UUID id = UUID.randomUUID();

    @Enumerated(EnumType.STRING)
    @Column(name = "origin", nullable = false, insertable = false, updatable = false)
    protected AuditOrigin origin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    protected LegalBasis legalBasis;

    @Column(nullable = false, unique = true)
    protected String businessId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    protected AuditStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "business_partner_id")
    protected BusinessPartner businessPartner;

    protected LocalDate auditOn;

    protected BigDecimal auditDurationInDays;

    @Embedded
    @AttributeOverride(name = "mode", column = @Column(name = "scheduling_mode"))
    @AttributeOverride(name = "status", column = @Column(name = "scheduling_status"))
    @AttributeOverride(name = "requestedRangeStartOn", column = @Column(name = "scheduling_requested_range_start_on"))
    @AttributeOverride(name = "requestedRangeEndOn", column = @Column(name = "scheduling_requested_range_end_on"))
    @AttributeOverride(name = "requestedAuditOn", column = @Column(name = "scheduling_requested_audit_on"))
    @AttributeOverride(name = "messageToBp", column = @Column(name = "scheduling_message_to_bp"))
    protected AuditScheduling scheduling;

    @Embedded
    @AttributeOverride(name = "status", column = @Column(name = "document_review_status"))
    @AttributeOverride(name = "lastRequestedAt", column = @Column(name = "document_review_last_requested_at"))
    @AttributeOverride(name = "lastRequestRemark", column = @Column(name = "document_review_last_request_remark"))
    protected AuditDocumentReview documentReview;

    @Column(nullable = false)
    protected boolean reportUploaded;

    @Column(length = 1000)
    protected String cancelReason;
    protected LocalDateTime canceledAt;
    protected LocalDateTime startedAt;
    protected LocalDateTime closedAt;
    protected LocalDateTime createdAt;
    protected LocalDateTime modifiedAt;

    @Column(nullable = false)
    protected boolean auditDateReminderRequired;

    protected LocalDateTime auditDateReminderSentAt;

    protected AuditCase(
            final AuditOrigin origin,
            final LegalBasis legalBasis,
            final String businessId,
            final AuditStatus status,
            final BusinessPartner businessPartner,
            final LocalDate auditOn,
            final BigDecimal auditDurationInDays,
            final AuditScheduling scheduling,
            final AuditDocumentReview documentReview,
            final boolean reportUploaded,
            final String cancelReason,
            final LocalDateTime canceledAt,
            final LocalDateTime startedAt,
            final LocalDateTime closedAt,
            final LocalDateTime createdAt,
            final LocalDateTime modifiedAt,
            final boolean auditDateReminderRequired,
            final LocalDateTime auditDateReminderSentAt) {
        this.origin = origin;
        this.legalBasis = legalBasis;
        this.businessId = businessId;
        this.status = status;
        this.businessPartner = businessPartner;
        this.auditOn = auditOn;
        this.auditDurationInDays = auditDurationInDays;
        this.scheduling = scheduling;
        this.documentReview = documentReview;
        this.reportUploaded = reportUploaded;
        this.cancelReason = cancelReason;
        this.canceledAt = canceledAt;
        this.startedAt = startedAt;
        this.closedAt = closedAt;
        this.createdAt = createdAt;
        this.modifiedAt = modifiedAt;
        this.auditDateReminderRequired = auditDateReminderRequired;
        this.auditDateReminderSentAt = auditDateReminderSentAt;
    }

    public boolean canDelete() {
        return status == AuditStatus.PLANNING && scheduling == null && origin == AuditOrigin.MANUAL;
    }

    public boolean canStart() {
        return auditOn != null
                && documentReview != null
                && documentReview.getStatus() == DocumentReviewStatus.DOCUMENTS_SUBMITTED;
    }

    public boolean canClose() {
        return reportUploaded
                && documentReview != null
                && documentReview.getStatus() != DocumentReviewStatus.DOCUMENTS_REQUIRED;
    }

    public boolean canRequestNewDocuments() {
        return isDocumentReviewPhase()
                && documentReview != null
                && documentReview.getStatus() != DocumentReviewStatus.DOCUMENTS_REQUIRED;
    }

    public boolean canSubmitAuditDocuments() {
        return isDocumentReviewPhase()
                && documentReview != null
                && documentReview.getStatus() == DocumentReviewStatus.DOCUMENTS_REQUIRED
                && hasFileUploadedAfterLastRequest();
    }

    private boolean isDocumentReviewPhase() {
        return status == AuditStatus.REVIEWING_DOCUMENTS || status == AuditStatus.AUDIT_ONGOING;
    }

    private boolean hasFileUploadedAfterLastRequest() {
        final ZonedDateTime lastRequestedAt = documentReview.getLastRequestedAt();
        return documentReview.getUploadedFiles().stream()
                .anyMatch(file -> lastRequestedAt == null
                        || file.getUploadedAt().atZone(ZoneId.systemDefault()).isAfter(lastRequestedAt));
    }

    /**
     * A reminder is due while the confirmed audit date lies in the future and at most
     * {@link #AUDIT_DATE_REMINDER_DAYS_AHEAD} days ahead, and none has been sent yet.
     */
    public boolean isAuditDateReminderDue(final LocalDate today) {
        return auditDateReminderRequired
                && auditDateReminderSentAt == null
                && status == AuditStatus.REVIEWING_DOCUMENTS
                && auditOn != null
                && auditOn.isAfter(today)
                && !auditOn.isAfter(today.plusDays(AUDIT_DATE_REMINDER_DAYS_AHEAD));
    }

    public void markAuditDateReminderSent(final LocalDateTime sentAt) {
        this.auditDateReminderSentAt = sentAt;
        this.modifiedAt = sentAt;
    }

    public boolean canCancel() {
        return status == AuditStatus.PLANNING
                || status == AuditStatus.REVIEWING_DOCUMENTS
                || status == AuditStatus.AUDIT_ONGOING;
    }

    /**
     * Sets auditOn, requests an audit date reminder if the date is more than 14 days ahead,
     * and transitions the AuditCase to REVIEWING_DOCUMENTS.
     *
     * @return true if the document review was initialized by this call, false if it already existed
     */
    public boolean confirmAuditDate(final LocalDate auditOn) {
        AuditStatusTransitionService.ensureTransitionAllowed(status, AuditStatus.REVIEWING_DOCUMENTS);
        if (auditOn == null || auditOn.isBefore(LocalDate.now())) {
            throw new AuditStatusTransitionNotAllowedException(
                    status,
                    AuditStatus.REVIEWING_DOCUMENTS,
                    "auditOn must be set and not in the past");
        }
        this.auditOn = auditOn;
        this.auditDateReminderRequired = requiresAuditDateReminder(auditOn, AuditBusinessCalendar.today());
        this.auditDateReminderSentAt = null;
        AuditStatusTransitionService.transitionTo(this, AuditStatus.REVIEWING_DOCUMENTS);
        if (documentReview == null) {
            documentReview = AuditDocumentReview.createRequired();
            return true;
        }
        return false;
    }

    /**
     * A reminder is only required when the audit date is confirmed more than
     * {@link #AUDIT_DATE_REMINDER_DAYS_AHEAD} days ahead, i.e. before the reminder window has started.
     */
    public static boolean requiresAuditDateReminder(final LocalDate auditOn, final LocalDate confirmedOn) {
        return auditOn.isAfter(confirmedOn.plusDays(AUDIT_DATE_REMINDER_DAYS_AHEAD));
    }

    public void updateAuditDate(final LocalDate auditOn, final BigDecimal auditDurationInDays) {
        this.auditOn = auditOn;
        this.auditDurationInDays = auditDurationInDays;
        this.modifiedAt = LocalDateTime.now();
    }

    public void startScheduling(final AuditScheduling scheduling, final BigDecimal auditDurationInDays) {
        if (status != AuditStatus.PLANNING && status != AuditStatus.REVIEWING_DOCUMENTS) {
            throw new AuditSchedulingCannotBeStartedException(id, status);
        }
        if (this.scheduling != null && this.scheduling.getProposedAuditDates() != null) {
            this.scheduling.getProposedAuditDates().clear();
        }
        if (status == AuditStatus.REVIEWING_DOCUMENTS) {
            this.auditOn = null;
        }
        this.scheduling = scheduling;
        this.auditDurationInDays = auditDurationInDays;
        this.auditDateReminderRequired = false;
        this.auditDateReminderSentAt = null;
        this.modifiedAt = LocalDateTime.now();
    }

    public boolean canPerformSchedulingAction() {
        return (status == AuditStatus.PLANNING || status == AuditStatus.REVIEWING_DOCUMENTS)
                && auditOn == null
                && scheduling != null;
    }

    public boolean canConfirmAuditDate() {
        return canPerformSchedulingAction() && scheduling.getStatus() == SchedulingStatus.AWAITING_EMK_CONFIRMATION;
    }

    public boolean confirmProposedAuditDate(final LocalDate proposedDate) {
        if (!canConfirmAuditDate()
                || (scheduling.getMode() != SchedulingMode.DATE_RANGE
                && scheduling.getMode() != SchedulingMode.BINDING_REQUEST)) {
            throw new AuditDateCannotBeConfirmedException(id);
        }
        if (proposedDate == null || scheduling.getProposedAuditDates() == null
                || !scheduling.getProposedAuditDates().contains(proposedDate)) {
            throw new ConfirmedAuditDateIsNotProposedException(id, proposedDate);
        }
        if (proposedDate.isBefore(LocalDate.now())) {
            throw new AuditDateCannotBeConfirmedException(id);
        }
        return confirmAuditDate(proposedDate);
    }

    public boolean canProposeAuditDates() {
        return canPerformSchedulingAction() && scheduling.getStatus() == SchedulingStatus.AWAITING_BP_RESPONSE;
    }

    public void proposeAuditDates(final List<LocalDate> proposedDates) {
        if (!canProposeAuditDates() || scheduling.getMode() == null) {
            throw new AuditDatesCannotBeProposedException(id);
        }
        validateProposedDates(proposedDates);
        if (scheduling.getMode() == SchedulingMode.DATE_RANGE) {
            validateDateRangeProposals(proposedDates);
        } else {
            validateBindingRequestProposals(proposedDates);
        }
        scheduling.setProposedAuditDates(proposedDates);
        modifiedAt = LocalDateTime.now();
    }

    private void validateProposedDates(final List<LocalDate> proposedDates) {
        if (proposedDates == null
                || proposedDates.isEmpty()
                || proposedDates.size() > 3
                || (scheduling.getMode() == SchedulingMode.DATE_RANGE && proposedDates.size() != 3)
                || proposedDates.stream().anyMatch(Objects::isNull)
                || new HashSet<>(proposedDates).size() != proposedDates.size()
                || proposedDates.stream().anyMatch(date -> date.isBefore(LocalDate.now()))) {
            throw new IllegalArgumentException("Proposals must contain distinct, non-past dates (three for DATE_RANGE, one to three for BINDING_REQUEST)");
        }
    }

    private void validateDateRangeProposals(final List<LocalDate> proposedDates) {
        if (auditDurationInDays == null
                || auditDurationInDays.signum() <= 0
                || scheduling.getRequestedRangeStartOn() == null
                || scheduling.getRequestedRangeEndOn() == null) {
            throw new AuditDatesCannotBeProposedException(id);
        }
        final int auditDurationInCalendarDays =
                auditDurationInDays.setScale(0, RoundingMode.CEILING).intValueExact();
        for (final LocalDate proposedDate : proposedDates) {
            final LocalDate auditEnd = proposedDate.plusDays(auditDurationInCalendarDays - 1);
            if (proposedDate.isBefore(scheduling.getRequestedRangeStartOn())
                    || auditEnd.isAfter(scheduling.getRequestedRangeEndOn())) {
                throw new ProposalIsNotWithinDateRangeException(id, proposedDate);
            }
        }
    }

    private void validateBindingRequestProposals(final List<LocalDate> proposedDates) {
        final LocalDate expiry = this instanceof ApplicationAuditCase applicationAuditCase
                ? applicationAuditCase.getSubjectRegistrationExpiresOn() : null;
        final LocalDate bindingRangeEnd = scheduling.calculateAllowedProposalEndOn(expiry);
        if (bindingRangeEnd == null || scheduling.getRequestedAuditOn() == null) {
            throw new AuditDatesCannotBeProposedException(id);
        }
        for (final LocalDate proposedDate : proposedDates) {
            if (proposedDate.isBefore(scheduling.getRequestedAuditOn()) || proposedDate.isAfter(bindingRangeEnd)) {
                throw new ProposalIsNotWithinDateRangeException(id, proposedDate);
            }
        }
    }

    public boolean canAcceptAuditDates() {
        return canPerformSchedulingAction()
                && scheduling.getStatus() == SchedulingStatus.AWAITING_BP_RESPONSE
                && scheduling.getMode() == SchedulingMode.BINDING_REQUEST;
    }

    public boolean acceptAuditDateRequest() {
        if (!canAcceptAuditDates() || scheduling.getRequestedAuditOn() == null) {
            throw new AuditDateRequestCannotBeAcceptedException(id);
        }
        return confirmAuditDate(scheduling.getRequestedAuditOn());
    }

    /**
     * Applies a status change decided by {@link AuditStatusTransitionService}. Not named
     * "set..." on purpose, since AuditCase must not expose public setters.
     */
    public void changeStatus(final AuditStatus newStatus) {
        this.status = newStatus;
        this.modifiedAt = LocalDateTime.now();
    }

    public void cancel(final String reason) {
        AuditStatusTransitionService.transitionTo(this, AuditStatus.CANCELED);
        this.cancelReason = reason;
        this.canceledAt = LocalDateTime.now();
    }

    public void markStarted() {
        AuditStatusTransitionService.transitionTo(this, AuditStatus.AUDIT_ONGOING);
        this.startedAt = LocalDateTime.now();
        documentReview.complete();
    }

    public void requestDocuments(final List<String> flaggedFileNames, final String remark) {
        if (!canRequestNewDocuments()) {
            throw new DocumentsCannotBeRequestedException(id);
        }
        final ZonedDateTime now = ZonedDateTime.now();
        documentReview.requestDocuments(flaggedFileNames, remark, now);
        this.modifiedAt = now.toLocalDateTime();
    }

    public void submitAuditDocuments() {
        if (!canSubmitAuditDocuments()) {
            throw new DocumentsCannotBeSubmittedException(id);
        }
        documentReview.submit();
        this.modifiedAt = LocalDateTime.now();
    }

    public void trackAuditProofUploaded(final UUID fileId, final String fileName, final LocalDateTime uploadedAt) {
        if (documentReview == null) {
            documentReview = AuditDocumentReview.createRequired();
        }
        if (documentReview.addUploadedFile(fileId, fileName, uploadedAt)) {
            this.modifiedAt = LocalDateTime.now();
        }
    }

    public void trackAuditReportUploaded() {
        if (!reportUploaded) {
            this.reportUploaded = true;
            this.modifiedAt = LocalDateTime.now();
        }
    }

    /**
     * @return true if an uploaded file was removed
     */
    public boolean trackAuditProofDeleted(final UUID fileId) {
        if (documentReview != null && documentReview.removeUploadedFile(fileId)) {
            this.modifiedAt = LocalDateTime.now();
            return true;
        }
        return false;
    }

    public void trackAuditReportDeleted() {
        if (reportUploaded) {
            this.reportUploaded = false;
            this.modifiedAt = LocalDateTime.now();
        }
    }

    public void markClosed() {
        if (status != AuditStatus.AUDIT_ONGOING) {
            throw new AuditStatusTransitionNotAllowedException(status, AuditStatus.CLOSED);
        }
        AuditStatusTransitionService.transitionTo(this, AuditStatus.CLOSED);
        this.closedAt = LocalDateTime.now();
        documentReview.complete();
    }


    /**
     * Hibernate 7 always materializes the "scheduling" and "documentReview" embeddables, even when
     * every mapped column is null. Normalizes such "empty" instances back to null after loading, to
     * keep the "scheduling == null" / "documentReview == null" domain checks working as documented.
     */
    @PostLoad
    private void normalizeEmptyEmbeddables() {
        if (scheduling != null && scheduling.isEmpty()) {
            scheduling = null;
        }
        if (documentReview != null) {
            documentReview.initializeCollections();
            if (documentReview.isEmpty()) {
                documentReview = null;
            }
        }
    }
}
