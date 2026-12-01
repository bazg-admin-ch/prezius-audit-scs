package ch.admin.bazg.prezius.audit.adapter.out.kafka.auditcaseclosed;

import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditCaseClosedEventPort.EventData;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseClosedEvent;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.apache.avro.io.BinaryDecoder;
import org.apache.avro.io.BinaryEncoder;
import org.apache.avro.io.DecoderFactory;
import org.apache.avro.io.EncoderFactory;
import org.apache.avro.specific.SpecificDatumReader;
import org.apache.avro.specific.SpecificDatumWriter;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PreziusAuditCaseClosedEventBuilderTest {

    private static final UUID AUDIT_CASE_ID = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID APPLICATION_ID = UUID.fromString("22222222-2222-4222-8222-222222222222");
    private static final String AUDIT_CASE_BUSINESS_ID = "audit-business-id";
    private static final String APPLICATION_BUSINESS_ID = "application-business-id";
    private static final String BUSINESS_PARTNER_ID = "bp-1";

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void given_application_audit_case_when_building_event_then_contains_every_reference() throws IOException {
        final PreziusAuditCaseClosedEvent event = roundTrip(PreziusAuditCaseClosedEventBuilder.create(new EventData(
                AuditOrigin.APPLICATION,
                AUDIT_CASE_ID,
                AUDIT_CASE_BUSINESS_ID,
                BUSINESS_PARTNER_ID,
                APPLICATION_ID,
                APPLICATION_BUSINESS_ID)).build());

        assertThat(event.getDomainEventVersion()).isNotBlank();
        assertThat(event.getPublisher().getSystem().toString()).isEqualTo("PREZIUS");
        assertThat(event.getPublisher().getService().toString()).isEqualTo("prezius-audit-scs");
        assertThat(event.getType().getName().toString()).isEqualTo("PreziusAuditCaseClosedEvent");
        assertThat(event.getType().getVersion().toString()).isEqualTo("1.0.0");
        assertThat(event.getIdentity().getIdempotenceId().toString()).isEqualTo(AUDIT_CASE_ID.toString());
        assertThat(event.getReferences().getAuditCaseReference().getType().toString()).isEqualTo("APPLICATION");
        assertThat(event.getReferences().getAuditCaseReference().getAuditCaseId().toString())
                .isEqualTo(AUDIT_CASE_ID.toString());
        assertThat(event.getReferences().getAuditCaseReference().getAuditCaseBusinessId().toString())
                .isEqualTo(AUDIT_CASE_BUSINESS_ID);
        assertThat(event.getReferences().getAuditCaseReference().getApplicationId().toString())
                .isEqualTo(APPLICATION_ID.toString());
        assertThat(event.getReferences().getAuditCaseReference().getApplicationBusinessId().toString())
                .isEqualTo(APPLICATION_BUSINESS_ID);
        assertThat(event.getReferences().getBusinessPartnerReference().getType().toString())
                .isEqualTo("BusinessPartner");
        assertThat(event.getReferences().getBusinessPartnerReference().getBusinessPartnerId().toString())
                .isEqualTo(BUSINESS_PARTNER_ID);
    }

    @Test
    void given_manual_audit_case_when_building_and_serializing_event_then_application_references_remain_null()
            throws IOException {
        final PreziusAuditCaseClosedEvent event = roundTrip(PreziusAuditCaseClosedEventBuilder.create(new EventData(
                AuditOrigin.MANUAL,
                AUDIT_CASE_ID,
                AUDIT_CASE_BUSINESS_ID,
                BUSINESS_PARTNER_ID,
                null,
                null)).build());

        assertThat(event.getReferences().getAuditCaseReference().getType().toString()).isEqualTo("MANUAL");
        assertThat(event.getReferences().getAuditCaseReference().getApplicationId()).isNull();
        assertThat(event.getReferences().getAuditCaseReference().getApplicationBusinessId()).isNull();
    }

    private PreziusAuditCaseClosedEvent roundTrip(final PreziusAuditCaseClosedEvent event) throws IOException {
        final ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        final BinaryEncoder encoder = EncoderFactory.get().binaryEncoder(outputStream, null);
        new SpecificDatumWriter<>(event.getSchema()).write(event, encoder);
        encoder.flush();

        final BinaryDecoder decoder = DecoderFactory.get().binaryDecoder(outputStream.toByteArray(), null);
        return new SpecificDatumReader<PreziusAuditCaseClosedEvent>(event.getSchema()).read(null, decoder);
    }
}
