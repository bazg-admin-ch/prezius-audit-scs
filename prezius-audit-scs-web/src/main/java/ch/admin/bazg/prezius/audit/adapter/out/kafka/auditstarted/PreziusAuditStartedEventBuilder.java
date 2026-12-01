package ch.admin.bazg.prezius.audit.adapter.out.kafka.auditstarted;

import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditStartedEventPort.EventData;
import ch.admin.bazg.prezius.event.application.auditstarted.AuditStartedReference;
import ch.admin.bazg.prezius.event.application.auditstarted.BusinessPartnerReference;
import ch.admin.bazg.prezius.event.application.auditstarted.PreziusAuditStartedEvent;
import ch.admin.bazg.prezius.event.application.auditstarted.PreziusAuditStartedEventReferences;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;

class PreziusAuditStartedEventBuilder
        extends AvroDomainEventBuilder<PreziusAuditStartedEventBuilder, PreziusAuditStartedEvent> {

    private static final String SYSTEM_NAME = "PREZIUS";
    private static final String SERVICE_NAME = "prezius-audit-scs";

    private final EventData eventData;

    private PreziusAuditStartedEventBuilder(final EventData eventData) {
        super(PreziusAuditStartedEvent::new);
        this.eventData = eventData;
        idempotenceId(eventData.auditCaseId().toString());
    }

    static PreziusAuditStartedEventBuilder create(final EventData eventData) {
        return new PreziusAuditStartedEventBuilder(eventData);
    }

    @Override
    protected String getServiceName() {
        return SERVICE_NAME;
    }

    @Override
    protected String getSystemName() {
        return SYSTEM_NAME;
    }

    @Override
    protected PreziusAuditStartedEventBuilder self() {
        return this;
    }

    @Override
    public PreziusAuditStartedEvent build() {
        final PreziusAuditStartedEvent event = super.build();
        final AuditStartedReference auditReference = AuditStartedReference.newBuilder()
                .setType(eventData.auditOrigin().name())
                .setAuditCaseId(eventData.auditCaseId().toString())
                .setAuditCaseBusinessId(eventData.auditCaseBusinessId())
                .setApplicationId(eventData.applicationId() == null ? null : eventData.applicationId().toString())
                .setApplicationBusinessId(eventData.applicationBusinessId())
                .build();
        final BusinessPartnerReference businessPartnerReference = BusinessPartnerReference.newBuilder()
                .setBusinessPartnerId(eventData.businessPartnerId())
                .build();
        event.setReferences(PreziusAuditStartedEventReferences.newBuilder()
                .setAuditStartedReference(auditReference)
                .setBusinessPartnerReference(businessPartnerReference)
                .build());
        return event;
    }
}
