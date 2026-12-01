package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.domainservice.BusinessIdGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.LegalBasis;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Getter
@DiscriminatorValue("APPLICATION")
public class ApplicationAuditCase extends AuditCase {

    @Column(nullable = false)
    private UUID applicationId;

    @Column(name = "application_business_id")
    private String applicationBusinessId;

    private RegistrationDetailType registrationDetailType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApplicationType applicationType;

    private LocalDate subjectRegistrationExpiresOn;

    protected ApplicationAuditCase() {
        this.origin = AuditOrigin.APPLICATION;
        this.legalBasis = LegalBasis.EMKG;
    }

    @Builder(toBuilder = true)
    public ApplicationAuditCase(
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
            final LocalDateTime auditDateReminderSentAt,
            final UUID applicationId,
            final String applicationBusinessId,
            final RegistrationDetailType registrationDetailType,
            final ApplicationType applicationType,
            final LocalDate subjectRegistrationExpiresOn) {
        super(AuditOrigin.APPLICATION, LegalBasis.EMKG, businessId, status, businessPartner, auditOn, auditDurationInDays,
                scheduling, documentReview, reportUploaded, cancelReason, canceledAt, startedAt, closedAt, createdAt, modifiedAt, auditDateReminderRequired, auditDateReminderSentAt);
        this.applicationId = applicationId;
        this.applicationBusinessId = applicationBusinessId;
        this.registrationDetailType = registrationDetailType;
        this.applicationType = applicationType;
        this.subjectRegistrationExpiresOn = subjectRegistrationExpiresOn;
    }

    public static ApplicationAuditCase createNew(
            final UUID applicationId,
            final String applicationBusinessId,
            final RegistrationDetailType registrationDetailType,
            final ApplicationType applicationType,
            final LocalDate subjectRegistrationExpiresOn,
            final BusinessPartner businessPartner) {
        final LocalDateTime now = LocalDateTime.now();
        return ApplicationAuditCase.builder()
                .businessId(BusinessIdGenerator.generateBusinessId())
                .status(AuditStatus.PLANNING)
                .businessPartner(businessPartner)
                .createdAt(now)
                .modifiedAt(now)
                .applicationId(applicationId)
                .applicationBusinessId(applicationBusinessId)
                .registrationDetailType(registrationDetailType)
                .applicationType(applicationType)
                .subjectRegistrationExpiresOn(subjectRegistrationExpiresOn)
                .build();
    }
}
