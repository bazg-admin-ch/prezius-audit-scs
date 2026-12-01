package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.audit.domain.valueobject.LegalBasis;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ApplicationAuditCaseTest {

    @Test
    void createNew_whenCalled_thenOriginIsApplicationAndLegalBasisIsEmkg() {
        final ApplicationAuditCase applicationAuditCase = ApplicationAuditCaseGenerator.generate();

        assertThat(applicationAuditCase.getOrigin()).isEqualTo(AuditOrigin.APPLICATION);
        assertThat(applicationAuditCase.getLegalBasis()).isEqualTo(LegalBasis.EMKG);
    }

    @Test
    void createNew_whenCalledForRenewal_thenApplicationIdApplicationBusinessIdApplicationTypeRegistrationDetailTypeAndSubjectRegistrationExpiresOnAreSet() {
        final UUID applicationId = UUID.randomUUID();
        final String applicationBusinessId = "application-business-id";
        final LocalDate subjectRegistrationExpiresOn = LocalDate.now().plusYears(1);

        final ApplicationAuditCase applicationAuditCase = ApplicationAuditCase.createNew(
                applicationId,
                applicationBusinessId,
                MarkType.MELTERS_MARK,
                ApplicationType.RENEWAL,
                subjectRegistrationExpiresOn,
                BusinessPartnerGenerator.generate());

        assertThat(applicationAuditCase.getApplicationId()).isEqualTo(applicationId);
        assertThat(applicationAuditCase.getApplicationBusinessId()).isEqualTo(applicationBusinessId);
        assertThat(applicationAuditCase.getApplicationType()).isEqualTo(ApplicationType.RENEWAL);
        assertThat(applicationAuditCase.getRegistrationDetailType()).isEqualTo(MarkType.MELTERS_MARK);
        assertThat(applicationAuditCase.getSubjectRegistrationExpiresOn()).isEqualTo(subjectRegistrationExpiresOn);
    }

    @Test
    void canDelete_whenOriginIsApplication_thenAlwaysReturnsFalse() {
        final ApplicationAuditCase applicationAuditCase = ApplicationAuditCaseGenerator.generate();

        assertThat(applicationAuditCase.canDelete()).isFalse();
    }
}
