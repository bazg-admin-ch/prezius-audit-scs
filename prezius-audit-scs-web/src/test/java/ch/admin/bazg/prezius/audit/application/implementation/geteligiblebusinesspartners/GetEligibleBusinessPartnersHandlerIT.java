package ch.admin.bazg.prezius.audit.application.implementation.geteligiblebusinesspartners;

import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.application.ports.in.query.GetEligibleBusinessPartnersQuery;
import ch.admin.bazg.prezius.audit.application.ports.out.external.GetEligibleBusinessPartnerIdsRemotePort;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(OutputCaptureExtension.class)
class GetEligibleBusinessPartnersHandlerIT extends ITBase {

    private static final String BP_ID = "1000131412";
    private static final List<LicenceType> TYPES = List.of(LicenceType.MELTERS_LICENCE,
            LicenceType.ASSAYER_LICENCE, LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING);

    @Autowired
    private GetEligibleBusinessPartnersHandler handler;
    @Autowired
    private BusinessPartnerRepository partners;
    @MockitoBean
    private GetEligibleBusinessPartnerIdsRemotePort register;

    @BeforeEach
    void setUp() {
        partners.save(BusinessPartnerGenerator.generate(builder -> builder.id(BP_ID).name("Gold AG")));
    }

    @Test
    void givenEligiblePartners_whenQuery_thenReturnsKnownEligibleNames() {
        when(register.findByRegistrationDetailTypes(TYPES)).thenReturn(List.of(BP_ID));

        assertThat(handler.getEligibleBusinessPartners()).containsExactly(
                new GetEligibleBusinessPartnersQuery.EligibleBusinessPartner(BP_ID, "Gold AG"));
        verify(register).findByRegistrationDetailTypes(TYPES);
    }

    @Test
    void givenDuplicateAndMissingEligiblePartners_whenQuery_thenReturnsOnlyKnownEligibleNamesAndLogsMissingId(
            final CapturedOutput output) {
        partners.save(BusinessPartnerGenerator.generate(builder -> builder.id("1000000001").name("Ineligible AG")));
        when(register.findByRegistrationDetailTypes(TYPES)).thenReturn(List.of(BP_ID, BP_ID, "1000000002"));

        assertThat(handler.getEligibleBusinessPartners()).containsExactly(
                new GetEligibleBusinessPartnersQuery.EligibleBusinessPartner(BP_ID, "Gold AG"));
        assertThat(output).contains("Eligible business partner 1000000002 is missing");
    }

    @Test
    void givenNoEligiblePartners_whenQuery_thenReturnsEmptyList() {
        when(register.findByRegistrationDetailTypes(TYPES)).thenReturn(List.of());

        assertThat(handler.getEligibleBusinessPartners()).isEmpty();
    }

    @Test
    void givenRegisterUnavailable_whenQuery_thenPropagatesFailure() {
        final ResourceAccessException exception = new ResourceAccessException("unavailable");
        when(register.findByRegistrationDetailTypes(TYPES)).thenThrow(exception);

        assertThatThrownBy(handler::getEligibleBusinessPartners).isSameAs(exception);
    }
}
