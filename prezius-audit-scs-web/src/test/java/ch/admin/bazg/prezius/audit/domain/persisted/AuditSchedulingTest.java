package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class AuditSchedulingTest {

    @Test
    void calculateAllowedProposalEndOn_whenModeIsDateRange_thenReturnsNull() {
        final AuditScheduling scheduling = AuditSchedulingGenerator.generate(builder -> builder
                .mode(SchedulingMode.DATE_RANGE));

        final LocalDate allowedProposalEndOn = scheduling.calculateAllowedProposalEndOn(null);

        assertThat(allowedProposalEndOn).isNull();
    }

    @Test
    void calculateAllowedProposalEndOn_whenBindingRequestAndNoSubjectRegistrationExpiry_thenReturnsRequestedAuditOnPlus60Days() {
        final LocalDate requestedAuditOn = LocalDate.now().plusDays(10);
        final AuditScheduling scheduling = AuditSchedulingGenerator.generate(builder -> builder
                .mode(SchedulingMode.BINDING_REQUEST)
                .requestedAuditOn(requestedAuditOn));

        final LocalDate allowedProposalEndOn = scheduling.calculateAllowedProposalEndOn(null);

        assertThat(allowedProposalEndOn).isEqualTo(requestedAuditOn.plusDays(60));
    }

    @Test
    void calculateAllowedProposalEndOn_whenBindingRequestAndSubjectRegistrationExpiresBeforeRequestedAuditOnPlus60Days_thenReturnsSubjectRegistrationExpiresOnMinus30Days() {
        final LocalDate requestedAuditOn = LocalDate.now().plusDays(10);
        final LocalDate subjectRegistrationExpiresOn = requestedAuditOn.plusDays(20);
        final AuditScheduling scheduling = AuditSchedulingGenerator.generate(builder -> builder
                .mode(SchedulingMode.BINDING_REQUEST)
                .requestedAuditOn(requestedAuditOn));

        final LocalDate allowedProposalEndOn = scheduling.calculateAllowedProposalEndOn(subjectRegistrationExpiresOn);

        assertThat(allowedProposalEndOn).isEqualTo(subjectRegistrationExpiresOn.minusDays(30));
    }

    @Test
    void calculateAllowedProposalEndOn_whenBindingRequestAndSubjectRegistrationExpiresAfterRequestedAuditOnPlus60Days_thenReturnsRequestedAuditOnPlus60Days() {
        final LocalDate requestedAuditOn = LocalDate.now().plusDays(10);
        final LocalDate subjectRegistrationExpiresOn = requestedAuditOn.plusDays(200);
        final AuditScheduling scheduling = AuditSchedulingGenerator.generate(builder -> builder
                .mode(SchedulingMode.BINDING_REQUEST)
                .requestedAuditOn(requestedAuditOn));

        final LocalDate allowedProposalEndOn = scheduling.calculateAllowedProposalEndOn(subjectRegistrationExpiresOn);

        assertThat(allowedProposalEndOn).isEqualTo(requestedAuditOn.plusDays(60));
    }

    @Test
    void calculateAllowedProposalEndOn_whenRequestedAuditOn_thenReturnNull() {
        final LocalDate requestedAuditOn = LocalDate.now().plusDays(10);
        final LocalDate subjectRegistrationExpiresOn = requestedAuditOn.plusDays(200);
        final AuditScheduling scheduling = AuditSchedulingGenerator.generate(builder -> builder
                .mode(SchedulingMode.BINDING_REQUEST)
                .requestedAuditOn(null));

        final LocalDate allowedProposalEndOn = scheduling.calculateAllowedProposalEndOn(subjectRegistrationExpiresOn);

        assertThat(allowedProposalEndOn).isNull();
    }
}
