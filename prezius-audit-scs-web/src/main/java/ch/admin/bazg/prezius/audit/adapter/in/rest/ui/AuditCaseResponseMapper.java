package ch.admin.bazg.prezius.audit.adapter.in.rest.ui;

import ch.admin.bazg.prezius.audit.api.ui.model.AuditCaseDetailDto;
import ch.admin.bazg.prezius.audit.api.ui.model.AuditDocumentReviewDto;
import ch.admin.bazg.prezius.audit.api.ui.model.AuditSchedulingDto;
import ch.admin.bazg.prezius.audit.api.ui.model.BusinessPartnerDto;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReview;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditScheduling;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.UploadedFile;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
interface AuditCaseResponseMapper {

    @Mapping(target = "auditOrigin", source = "origin")
    @Mapping(target = "auditDuration", source = "auditDurationInDays")
    @Mapping(target = "applicationId", ignore = true)
    @Mapping(target = "applicationBusinessId", ignore = true)
    @Mapping(target = "applicationType", ignore = true)
    @Mapping(target = "registrationDetailType", ignore = true)
    AuditCaseDetailDto toDto(AuditCase auditCase);

    BusinessPartnerDto toDto(BusinessPartner businessPartner);

    @Mapping(target = "allowedProposalEndOn", ignore = true)
    AuditSchedulingDto toDto(AuditScheduling scheduling);

    @Mapping(target = "uploadedFileNames", source = "uploadedFiles")
    AuditDocumentReviewDto toDto(AuditDocumentReview documentReview);

    default String toFileName(final UploadedFile uploadedFile) {
        return uploadedFile.getFileName();
    }

    @AfterMapping
    default void mapDerivedFields(
            final AuditCase auditCase,
            @MappingTarget final AuditCaseDetailDto response) {
        final java.time.LocalDate subjectRegistrationExpiresOn =
                auditCase instanceof ApplicationAuditCase applicationAuditCase
                        ? applicationAuditCase.getSubjectRegistrationExpiresOn()
                        : null;
        if (response.getScheduling() != null) {
            response.getScheduling().setAllowedProposalEndOn(
                    auditCase.getScheduling().calculateAllowedProposalEndOn(subjectRegistrationExpiresOn));
        }
        if (auditCase instanceof ApplicationAuditCase applicationAuditCase) {
            response.setApplicationId(applicationAuditCase.getApplicationId());
            response.setApplicationBusinessId(applicationAuditCase.getApplicationBusinessId());
            response.setApplicationType(applicationAuditCase.getApplicationType() == null
                    ? null
                    : applicationAuditCase.getApplicationType().name());
            response.setRegistrationDetailType(applicationAuditCase.getRegistrationDetailType() == null
                    ? null
                    : applicationAuditCase.getRegistrationDetailType().getName());
        }
    }
}
