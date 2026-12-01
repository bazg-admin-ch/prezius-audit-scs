package ch.admin.bazg.prezius.audit.application.implementation.createapplicationauditcase;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.CreateApplicationAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.external.GetApplicationRemotePort;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.ApplicationTypeMissingException;
import ch.admin.bazg.prezius.audit.domain.exception.BusinessPartnerNotFoundException;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.LegalBasis;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CreateApplicationAuditCaseHandlerIT extends ITBase {

    private static final String BUSINESS_PARTNER_ID = "1000131412";

    @Autowired
    private CreateApplicationAuditCaseHandler handler;

    @Autowired
    private BusinessPartnerRepository businessPartnerRepository;

    @Autowired
    private AuditCaseRepository auditCaseRepository;

    @MockitoBean
    private GetApplicationRemotePort getApplicationRemotePort;

    private BusinessPartner businessPartner;

    @BeforeEach
    void setUp() {
        businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate(
                builder -> builder.id(BUSINESS_PARTNER_ID)));
    }

    @Test
    void givenPendingApplication_whenProcess_thenStoreApplicationAuditCase() {
        final UUID applicationId = UUID.randomUUID();
        final LocalDate subjectRegistrationExpiresOn = LocalDate.of(2027, 12, 31);
        when(getApplicationRemotePort.getById(applicationId)).thenReturn(new GetApplicationRemotePort.ApplicationData(
                true,
                "application-business-id",
                ApplicationType.NEW_REGISTRATION,
                subjectRegistrationExpiresOn));

        handler.process(input(applicationId));

        final ApplicationAuditCase applicationAuditCase = (ApplicationAuditCase) auditCaseRepository.findAll().getFirst();
        assertThat(applicationAuditCase.getOrigin()).isEqualTo(AuditOrigin.APPLICATION);
        assertThat(applicationAuditCase.getLegalBasis()).isEqualTo(LegalBasis.EMKG);
        assertThat(applicationAuditCase.getStatus()).isEqualTo(AuditStatus.PLANNING);
        assertThat(applicationAuditCase.getBusinessPartner().getId()).isEqualTo(businessPartner.getId());
        assertThat(applicationAuditCase.getApplicationId()).isEqualTo(applicationId);
        assertThat(applicationAuditCase.getApplicationBusinessId()).isEqualTo("application-business-id");
        assertThat(applicationAuditCase.getRegistrationDetailType()).isEqualTo(MarkType.RESPONSIBILITY_MARK);
        assertThat(applicationAuditCase.getApplicationType()).isEqualTo(ApplicationType.NEW_REGISTRATION);
        assertThat(applicationAuditCase.getSubjectRegistrationExpiresOn()).isEqualTo(subjectRegistrationExpiresOn);
        assertThat(applicationAuditCase.getBusinessId()).matches("\\d{6}-PMAC-00-\\d{6}");
    }

    @ParameterizedTest
    @CsvSource({"MELTERS_LICENCE,NEW_REGISTRATION", "ASSAYER_LICENCE,NEW_REGISTRATION", "MELTERS_LICENCE,RENEWAL"})
    void givenAuditRequiredLicenceApplication_whenProcess_thenStoresApplicationEmkgPlanningAudit(
            final LicenceType licenceType, final ApplicationType applicationType) {
        final UUID applicationId = UUID.randomUUID();
        when(getApplicationRemotePort.getById(applicationId)).thenReturn(new GetApplicationRemotePort.ApplicationData(
                true, "licence-application-id", applicationType, LocalDate.of(2027, 12, 31)));

        handler.process(
                new CreateApplicationAuditCaseUseCase.Input(BUSINESS_PARTNER_ID, licenceType, applicationId));

        final ApplicationAuditCase auditCase = (ApplicationAuditCase) auditCaseRepository.findAll().getFirst();
        assertThat(auditCase.getOrigin()).isEqualTo(AuditOrigin.APPLICATION);
        assertThat(auditCase.getLegalBasis()).isEqualTo(LegalBasis.EMKG);
        assertThat(auditCase.getStatus()).isEqualTo(AuditStatus.PLANNING);
        assertThat(auditCase.getRegistrationDetailType()).isEqualTo(licenceType);
        assertThat(auditCase.getApplicationType()).isEqualTo(applicationType);
    }

    @Test
    void givenApplicationWithoutPendingAudit_whenProcess_thenDoNotStoreAuditCase() {
        final UUID applicationId = UUID.randomUUID();
        when(getApplicationRemotePort.getById(applicationId)).thenReturn(new GetApplicationRemotePort.ApplicationData(
                false,
                "application-business-id",
                null,
                null));

        handler.process(input(applicationId));

        assertThat(auditCaseRepository.count()).isZero();
    }

    @Test
    void givenUnknownBusinessPartner_whenProcess_thenThrowBusinessPartnerNotFoundException() {
        final UUID applicationId = UUID.randomUUID();
        final CreateApplicationAuditCaseUseCase.Input input = new CreateApplicationAuditCaseUseCase.Input(
                "unknown-business-partner",
                MarkType.RESPONSIBILITY_MARK,
                applicationId);

        final BusinessPartnerNotFoundException exception = assertThrows(
                BusinessPartnerNotFoundException.class,
                () -> handler.process(input));

        assertThat(exception).hasMessageContaining("unknown-business-partner");
        verifyNoInteractions(getApplicationRemotePort);
    }

    @Test
    void givenApplicationWithoutApplicationType_whenProcess_thenThrowApplicationTypeMissingException() {
        final UUID applicationId = UUID.randomUUID();
        when(getApplicationRemotePort.getById(applicationId)).thenReturn(new GetApplicationRemotePort.ApplicationData(
                true,
                "application-business-id",
                null,
                null));

        final ApplicationTypeMissingException exception = assertThrows(
                ApplicationTypeMissingException.class,
                () -> handler.process(input(applicationId)));

        assertThat(exception).hasMessageContaining("Application type");
        assertThat(auditCaseRepository.count()).isZero();
    }

    private CreateApplicationAuditCaseUseCase.Input input(final UUID applicationId) {
        return new CreateApplicationAuditCaseUseCase.Input(
                BUSINESS_PARTNER_ID,
                MarkType.RESPONSIBILITY_MARK,
                applicationId);
    }
}
