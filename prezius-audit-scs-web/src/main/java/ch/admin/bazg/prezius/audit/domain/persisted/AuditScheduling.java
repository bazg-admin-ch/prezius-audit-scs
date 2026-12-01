package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PROTECTED)
@Builder(toBuilder = true)
@Embeddable
public class AuditScheduling {

    private static final int BINDING_REQUEST_PROPOSAL_WINDOW_DAYS = 60;
    private static final int RENEWAL_EXPIRY_SAFETY_MARGIN_DAYS = 30;

    @Enumerated(EnumType.STRING)
    private SchedulingMode mode;

    @Enumerated(EnumType.STRING)
    private SchedulingStatus status;

    @ElementCollection
    @CollectionTable(name = "audit_case_scheduling_proposed_dates", joinColumns = @JoinColumn(name = "audit_case_id"))
    @Column(name = "proposed_audit_date")
    @OrderBy("DESC")
    @Builder.Default
    private List<LocalDate> proposedAuditDates = new ArrayList<>();

    private LocalDate requestedRangeStartOn;
    private LocalDate requestedRangeEndOn;
    private LocalDate requestedAuditOn;
    private String messageToBp;

    void setProposedAuditDates(final List<LocalDate> proposedDates) {
        if (proposedAuditDates == null) {
            proposedAuditDates = new ArrayList<>();
        }
        proposedAuditDates.clear();
        proposedAuditDates.addAll(proposedDates);
        status = SchedulingStatus.AWAITING_EMK_CONFIRMATION;
    }

    /**
     * Returns the latest date until which the BP may propose audit dates.
     * If BINDING_REQUEST, calculated as the earliest of:
     * - requestedAuditOn + 60 days
     * - subjectRegistrationExpiresOn - 30 days (only if the caller passes a non-null value, i.e.
     * origin is APPLICATION and the expiry is present)
     * Else returns null.
     */
    public LocalDate calculateAllowedProposalEndOn(final LocalDate subjectRegistrationExpiresOn) {
        if (mode != SchedulingMode.BINDING_REQUEST || requestedAuditOn == null) {
            return null;
        }
        final LocalDate requestedAuditOnBasedEndOn = requestedAuditOn.plusDays(BINDING_REQUEST_PROPOSAL_WINDOW_DAYS);
        if (subjectRegistrationExpiresOn == null) {
            return requestedAuditOnBasedEndOn;
        }
        final LocalDate expiryBasedEndOn = subjectRegistrationExpiresOn.minusDays(RENEWAL_EXPIRY_SAFETY_MARGIN_DAYS);
        return expiryBasedEndOn.isBefore(requestedAuditOnBasedEndOn) ? expiryBasedEndOn : requestedAuditOnBasedEndOn;
    }

    /**
     * Hibernate 7 always materializes an embeddable, even when every mapped column is null.
     * Used by AuditCase's @PostLoad callback to normalize such an "empty" instance back to null,
     * so that domain checks like {@code scheduling == null} keep working after a reload.
     */
    boolean isEmpty() {
        return mode == null
                && status == null
                && (proposedAuditDates == null || proposedAuditDates.isEmpty())
                && requestedRangeStartOn == null
                && requestedRangeEndOn == null
                && requestedAuditOn == null
                && messageToBp == null;
    }
}
