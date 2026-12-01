package ch.admin.bazg.prezius.audit.application.implementation.synchronize;

import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.application.ports.out.external.GetBusinessPartnersRemotePort;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class SynchronizeBusinessPartnersHandlerIT extends ITBase {

    private static final String NEW_ID = "1000182752";
    private static final String NEW_NAME = "New business partner";
    private static final String NEW_STREET = "New street";
    private static final String NEW_STREET_NUMBER = "2";
    private static final String NEW_ZIP = "3000";
    private static final String NEW_CITY = "Bern";
    private static final String NEW_COUNTRY = "CH";
    private static final String NEW_PHONE_NUMBER = "+41 58 462 00 00";
    private static final String NEW_EMAIL = "new@example.com";
    private static final String NEW_CORRESPONDENCE_LANGUAGE = "de";

    private final SynchronizeBusinessPartnersHandler handlerUnderTest;
    private final BusinessPartnerRepository businessPartnerRepository;

    @MockitoBean
    private final GetBusinessPartnersRemotePort getBusinessPartnersRemotePort;

    @Test
    void givenExistingBusinessPartner_whenSynchronizeOne_thenUpdateData() {
        final BusinessPartner existingBusinessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        final BusinessPartner remoteBusinessPartner = createRemoteBusinessPartner(existingBusinessPartner.getId());
        when(getBusinessPartnersRemotePort.getById(existingBusinessPartner.getId())).thenReturn(Optional.of(remoteBusinessPartner));

        handlerUnderTest.synchronizeOne(existingBusinessPartner.getId());

        assertStoredBusinessPartner(remoteBusinessPartner);
    }

    @Test
    void givenNewBusinessPartner_whenSynchronizeOne_thenCreateData() {
        final BusinessPartner remoteBusinessPartner = createRemoteBusinessPartner(NEW_ID);
        when(getBusinessPartnersRemotePort.getById(NEW_ID)).thenReturn(Optional.of(remoteBusinessPartner));

        handlerUnderTest.synchronizeOne(NEW_ID);

        assertStoredBusinessPartner(remoteBusinessPartner);
    }

    @Test
    void givenUnavailableBusinessPartner_whenSynchronizeOne_thenDoNotStoreData() {
        when(getBusinessPartnersRemotePort.getById(NEW_ID)).thenReturn(Optional.empty());

        handlerUnderTest.synchronizeOne(NEW_ID);

        verify(getBusinessPartnersRemotePort).getById(NEW_ID);
        assertThat(businessPartnerRepository.findById(NEW_ID)).isEmpty();
    }

    @Test
    void givenAvailableBusinessPartners_whenSynchronizeAll_thenStoreAllData() {
        final BusinessPartner remoteBusinessPartner = createRemoteBusinessPartner(NEW_ID);
        when(getBusinessPartnersRemotePort.getAll()).thenReturn(List.of(remoteBusinessPartner));

        handlerUnderTest.synchronizeAll();

        assertStoredBusinessPartner(remoteBusinessPartner);
    }

    @Test
    void givenExistingLocalBusinessPartner_whenSynchronizeAllDoesNotReturnIt_thenKeepLocalData() {
        final BusinessPartner existingBusinessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        when(getBusinessPartnersRemotePort.getAll()).thenReturn(List.of(createRemoteBusinessPartner(NEW_ID)));

        handlerUnderTest.synchronizeAll();

        assertThat(businessPartnerRepository.findById(existingBusinessPartner.getId())).isPresent();
    }

    private BusinessPartner createRemoteBusinessPartner(final String id) {
        return BusinessPartner.createNew(
                id,
                NEW_NAME,
                NEW_STREET,
                NEW_STREET_NUMBER,
                NEW_ZIP,
                NEW_CITY,
                NEW_COUNTRY,
                NEW_PHONE_NUMBER,
                NEW_EMAIL,
                NEW_CORRESPONDENCE_LANGUAGE);
    }

    private void assertStoredBusinessPartner(final BusinessPartner expectedBusinessPartner) {
        assertThat(businessPartnerRepository.findById(expectedBusinessPartner.getId()))
                .get()
                .usingRecursiveComparison()
                .isEqualTo(expectedBusinessPartner);
    }
}
