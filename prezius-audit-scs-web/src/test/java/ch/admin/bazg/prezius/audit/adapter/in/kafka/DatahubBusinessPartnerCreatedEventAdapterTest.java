package ch.admin.bazg.prezius.audit.adapter.in.kafka;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.SynchronizeBusinessPartnersUseCase;
import ch.admin.bazg.prezius.audit.common.event.DatahubBusinessPartnerCreatedEventGenerator;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import ch.admin.ezv.datahub.businesspartner.infrastructure.kafka.event.DatahubBusinesspartnerCreatedEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DatahubBusinessPartnerCreatedEventAdapterTest {

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    private static final String BUSINESS_PARTNER_ID = "1000131412";

    @Mock
    private SynchronizeBusinessPartnersUseCase synchronizeBusinessPartnersUseCase;

    @InjectMocks
    private DatahubBusinessPartnerCreatedEventAdapter adapterUnderTest;

    @Test
    void givenCreatedEvent_whenProcess_thenSynchronizeBusinessPartner() {
        final DatahubBusinesspartnerCreatedEvent event = new DatahubBusinessPartnerCreatedEventGenerator().generate(BUSINESS_PARTNER_ID);

        adapterUnderTest.process(event);

        verify(synchronizeBusinessPartnersUseCase).synchronizeOne(BUSINESS_PARTNER_ID);
    }
}
