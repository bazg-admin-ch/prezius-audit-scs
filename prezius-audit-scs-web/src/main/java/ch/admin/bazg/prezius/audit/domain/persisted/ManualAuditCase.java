package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.domainservice.BusinessIdGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.LegalBasis;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Getter
@DiscriminatorValue("MANUAL")
public class ManualAuditCase extends AuditCase {

    protected ManualAuditCase() {
        this.origin = AuditOrigin.MANUAL;
    }

    @Builder(toBuilder = true)
    public ManualAuditCase(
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
        super(AuditOrigin.MANUAL, legalBasis, businessId, status, businessPartner, auditOn, auditDurationInDays,
                scheduling, documentReview, reportUploaded, cancelReason, canceledAt, startedAt, closedAt, createdAt, modifiedAt, auditDateReminderRequired, auditDateReminderSentAt);
    }

    public static ManualAuditCase createNew(final LegalBasis legalBasis, final BusinessPartner businessPartner) {
        final LocalDateTime now = LocalDateTime.now();
        return ManualAuditCase.builder()
                .legalBasis(legalBasis)
                .businessId(BusinessIdGenerator.generateBusinessId())
                .status(AuditStatus.PLANNING)
                .businessPartner(businessPartner)
                .createdAt(now)
                .modifiedAt(now)
                .build();
    }
}
