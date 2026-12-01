package ch.admin.bazg.prezius.audit.adapter.out.kafka.auditstarted;

import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditStartedEventPort.EventData;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.event.application.auditstarted.AuditStartedReference;
import ch.admin.bazg.prezius.event.application.auditstarted.PreziusAuditStartedEvent;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PreziusAuditStartedEventBuilderTest {

    private static final UUID AUDIT_CASE_ID = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID APPLICATION_ID = UUID.fromString("22222222-2222-4222-8222-222222222222");
    private static final String AUDIT_CASE_BUSINESS_ID = "audit-business-id";
    private static final String APPLICATION_BUSINESS_ID = "application-business-id";
    private static final String BUSINESS_PARTNER_ID = "bp-1";

    @Test
    void givenApplicationAuditCase_whenBuildingEvent_thenContainsEveryReference() {
        final PreziusAuditStartedEvent event =
                PreziusAuditStartedEventBuilder.create(new EventData(
                        AuditOrigin.APPLICATION,
                        AUDIT_CASE_ID,
                        AUDIT_CASE_BUSINESS_ID,
                        BUSINESS_PARTNER_ID,
                        APPLICATION_ID,
                        APPLICATION_BUSINESS_ID)).build();

        final AuditStartedReference reference =
                event.getReferences().getAuditStartedReference();
        assertThat(event.getDomainEventVersion()).isNotBlank();
        assertThat(event.getPublisher().getSystem().toString()).isEqualTo("PREZIUS");
        assertThat(event.getPublisher().getService().toString()).isEqualTo("prezius-audit-scs");
        assertThat(event.getType().getName().toString()).isEqualTo("PreziusAuditStartedEvent");
        assertThat(event.getType().getVersion().toString()).isEqualTo("1.0.0");
        assertThat(event.getIdentity().getIdempotenceId().toString()).isEqualTo(AUDIT_CASE_ID.toString());
        assertThat(reference.getType().toString()).isEqualTo("APPLICATION");
        assertThat(reference.getAuditCaseId().toString()).isEqualTo(AUDIT_CASE_ID.toString());
        assertThat(reference.getAuditCaseBusinessId().toString()).isEqualTo(AUDIT_CASE_BUSINESS_ID);
        assertThat(reference.getApplicationId().toString()).isEqualTo(APPLICATION_ID.toString());
        assertThat(reference.getApplicationBusinessId().toString()).isEqualTo(APPLICATION_BUSINESS_ID);
        assertThat(event.getReferences().getBusinessPartnerReference().getType().toString())
                .isEqualTo("BusinessPartner");
        assertThat(event.getReferences().getBusinessPartnerReference().getBusinessPartnerId().toString())
                .isEqualTo(BUSINESS_PARTNER_ID);
    }

    @Test
    void givenManualAuditCase_whenBuildingEvent_thenApplicationReferencesRemainNull() {
        final PreziusAuditStartedEvent event =
                PreziusAuditStartedEventBuilder.create(new EventData(
                        AuditOrigin.MANUAL,
                        AUDIT_CASE_ID,
                        AUDIT_CASE_BUSINESS_ID,
                        BUSINESS_PARTNER_ID,
                        null,
                        null)).build();

        final AuditStartedReference reference =
                event.getReferences().getAuditStartedReference();
        assertThat(reference.getType().toString()).isEqualTo("MANUAL");
        assertThat(reference.getApplicationId()).isNull();
        assertThat(reference.getApplicationBusinessId()).isNull();
    }
}
