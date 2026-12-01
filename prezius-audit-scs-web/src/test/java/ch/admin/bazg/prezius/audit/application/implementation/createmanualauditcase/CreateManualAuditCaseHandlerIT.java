package ch.admin.bazg.prezius.audit.application.implementation.createmanualauditcase;

import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.application.ports.in.query.GetEligibleBusinessPartnersQuery;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.CreateManualAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.external.GetEligibleBusinessPartnerIdsRemotePort;
import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditCaseClosedEventPort;
import ch.admin.bazg.prezius.audit.application.ports.out.message.PublishAuditCaseCanceledEventPort;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.BusinessPartnerNotEligibleForAuditException;
import ch.admin.bazg.prezius.audit.domain.exception.BusinessPartnerNotFoundException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.LegalBasis;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CreateManualAuditCaseHandlerIT extends ITBase {

    private static final String BP_ID = "1000131412";
    private static final List<LicenceType> TYPES = List.of(LicenceType.MELTERS_LICENCE,
            LicenceType.ASSAYER_LICENCE, LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING);

    @Autowired
    private CreateManualAuditCaseHandler handler;
    @Autowired
    private GetEligibleBusinessPartnersQuery query;
    @Autowired
    private BusinessPartnerRepository partners;
    @Autowired
    private AuditCaseRepository cases;
    @MockitoBean
    private GetEligibleBusinessPartnerIdsRemotePort register;
    @MockitoBean
    private PublishAuditCaseClosedEventPort closedEvents;
    @MockitoBean
    private PublishAuditCaseCanceledEventPort canceledEvents;

    @BeforeEach
    void setUp() {
        partners.save(BusinessPartnerGenerator.generate(builder -> builder.id(BP_ID).name("Gold AG")));
    }

    @AfterEach
    void assertNoLifecycleSideEffects() {
        verifyNoInteractions(closedEvents, canceledEvents);
    }

    @ParameterizedTest
    @EnumSource(LegalBasis.class)
    void givenEligibleBusinessPartnerAndLegalBasis_whenCreate_thenStoresManualPlanningAuditCase(final LegalBasis basis) {
        when(register.findByRegistrationDetailTypes(TYPES)).thenReturn(List.of(BP_ID));

        final UUID id = handler.create(new CreateManualAuditCaseUseCase.Input(BP_ID, basis));

        final AuditCase stored = cases.findById(id).orElseThrow();
        assertThat(stored).isInstanceOf(ManualAuditCase.class);
        assertThat(stored.getOrigin()).isEqualTo(AuditOrigin.MANUAL);
        assertThat(stored.getStatus()).isEqualTo(AuditStatus.PLANNING);
        assertThat(stored.getLegalBasis()).isEqualTo(basis);
        assertThat(stored.getBusinessPartner().getId()).isEqualTo(BP_ID);
        assertThat(stored.getBusinessId()).matches("\\d{6}-PMAC-00-\\d{6}");
        assertThat(stored.getCreatedAt()).isNotNull();
        assertThat(stored.getModifiedAt()).isEqualTo(stored.getCreatedAt());
        assertThat(stored.getScheduling()).isNull();
        assertThat(stored.getAuditOn()).isNull();
        assertThat(stored.getCancelReason()).isNull();
        assertThat(stored.isAuditDateReminderRequired()).isFalse();
        verify(register).findByRegistrationDetailTypes(TYPES);
    }

    @Test
    void givenUnknownLocalBusinessPartner_whenCreate_thenThrowsNotFoundWithoutCallingRegisterOrPersistingCase() {
        assertThatThrownBy(() -> handler.create(new CreateManualAuditCaseUseCase.Input("1000000000", LegalBasis.EMKG)))
                .isInstanceOf(BusinessPartnerNotFoundException.class);
        assertThat(cases.count()).isZero();
        verifyNoInteractions(register);
    }

    @Test
    void givenIneligibleLocalBusinessPartner_whenCreate_thenRejectsWithoutPersistingAuditCase() {
        when(register.findByRegistrationDetailTypes(TYPES)).thenReturn(List.of());
        assertThatThrownBy(() -> handler.create(new CreateManualAuditCaseUseCase.Input(BP_ID, LegalBasis.EMKG)))
                .isInstanceOf(BusinessPartnerNotEligibleForAuditException.class).hasMessageContaining(BP_ID);
        assertThat(cases.count()).isZero();
    }

    @Test
    void givenEligibilityRevokedAfterDropdownLoad_whenCreate_thenRejectsWithoutPersistingCase() {
        when(register.findByRegistrationDetailTypes(TYPES)).thenReturn(List.of(BP_ID), List.of());
        assertThat(query.getEligibleBusinessPartners()).hasSize(1);
        assertThatThrownBy(() -> handler.create(new CreateManualAuditCaseUseCase.Input(BP_ID, LegalBasis.GWG)))
                .isInstanceOf(BusinessPartnerNotEligibleForAuditException.class);
        assertThat(cases.count()).isZero();
    }

    @Test
    void givenRegisterUnavailable_whenCreate_thenPropagatesFailureWithoutPersisting() {
        final ResourceAccessException exception = new ResourceAccessException("unavailable");
        when(register.findByRegistrationDetailTypes(anyList())).thenThrow(exception);
        assertThatThrownBy(() -> handler.create(new CreateManualAuditCaseUseCase.Input(BP_ID, LegalBasis.EMKG)))
                .isSameAs(exception);
        assertThat(cases.count()).isZero();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void givenInvalidPartnerId_whenCreate_thenRejectsInputWithoutCallingRegister(final String id) {
        assertThatThrownBy(() -> handler.create(new CreateManualAuditCaseUseCase.Input(id, LegalBasis.EMKG)))
                .isInstanceOf(ConstraintViolationException.class);
        verifyNoInteractions(register);
        assertThat(cases.count()).isZero();
    }

    @Test
    void givenMissingLegalBasis_whenCreate_thenRejectsInput() {
        assertThatThrownBy(() -> handler.create(new CreateManualAuditCaseUseCase.Input(BP_ID, null)))
                .isInstanceOf(ConstraintViolationException.class);
        verifyNoInteractions(register);
        assertThat(cases.count()).isZero();
    }
}
