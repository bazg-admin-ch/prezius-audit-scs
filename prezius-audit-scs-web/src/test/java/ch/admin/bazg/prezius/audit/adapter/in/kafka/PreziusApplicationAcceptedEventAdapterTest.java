package ch.admin.bazg.prezius.audit.adapter.in.kafka;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.CreateApplicationAuditCaseUseCase;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.event.application.accepted.v1.ApplicationAcceptedReference;
import ch.admin.bazg.prezius.event.application.accepted.v1.BusinessPartnerReference;
import ch.admin.bazg.prezius.event.application.accepted.v1.PreziusApplicationAcceptedEvent;
import ch.admin.bazg.prezius.event.application.accepted.v1.PreziusApplicationAcceptedEventReferences;
import ch.admin.bazg.prezius.event.application.accepted.v1.RegistrationDetailType;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PreziusApplicationAcceptedEventAdapterTest {

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Mock
    private CreateApplicationAuditCaseUseCase createApplicationAuditCaseUseCase;

    @InjectMocks
    private PreziusApplicationAcceptedEventAdapter adapterUnderTest;

    @Test
    void givenAcceptedEvent_whenProcess_thenCallCreateApplicationAuditCaseUseCase() {
        final UUID applicationId = UUID.randomUUID();
        final String businessPartnerId = "1000131412";
        final PreziusApplicationAcceptedEvent event = newEvent(applicationId, businessPartnerId);

        adapterUnderTest.process(event);

        verify(createApplicationAuditCaseUseCase).process(new CreateApplicationAuditCaseUseCase.Input(
                businessPartnerId,
                MarkType.RESPONSIBILITY_MARK,
                applicationId));
    }

    private PreziusApplicationAcceptedEvent newEvent(final UUID applicationId, final String businessPartnerId) {
        return newEvent(applicationId, businessPartnerId, RegistrationDetailType.RESPONSIBILITY_MARK);
    }

    @ParameterizedTest
    @EnumSource(value = LicenceType.class, names = {"MELTERS_LICENCE", "ASSAYER_LICENCE"})
    void givenAcceptedLicenceApplication_whenProcess_thenPassesLicenceTypeToUseCase(final LicenceType type) {
        final UUID applicationId = UUID.randomUUID();
        adapterUnderTest.process(newEvent(applicationId, "1000131412", RegistrationDetailType.valueOf(type.name())));
        verify(createApplicationAuditCaseUseCase).process(
                new CreateApplicationAuditCaseUseCase.Input("1000131412", type, applicationId));
    }

    private PreziusApplicationAcceptedEvent newEvent(final UUID applicationId, final String businessPartnerId,
                                                    final RegistrationDetailType type) {
        final PreziusApplicationAcceptedEvent event = mock();
        final ApplicationAcceptedReference applicationReference = mock();
        final BusinessPartnerReference businessPartnerReference = mock();
        final PreziusApplicationAcceptedEventReferences references = mock();
        when(applicationReference.getApplicationId()).thenReturn(applicationId.toString());
        when(applicationReference.getRegistrationDetailType()).thenReturn(type);
        when(businessPartnerReference.getBusinessPartnerId()).thenReturn(businessPartnerId);
        when(references.getApplicationReference()).thenReturn(applicationReference);
        when(references.getBusinessPartnerReference()).thenReturn(businessPartnerReference);
        when(event.getReferences()).thenReturn(references);
        return event;
    }
}
