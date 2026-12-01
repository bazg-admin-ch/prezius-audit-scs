package ch.admin.bazg.prezius.audit.adapter.out.kafka.auditcaseclosed;

import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditCaseClosedEventPort.EventData;
import ch.admin.bazg.prezius.event.application.AuditCaseClosedReference;
import ch.admin.bazg.prezius.event.application.BusinessPartnerReference;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseClosedEvent;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseClosedEventReferences;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;

class PreziusAuditCaseClosedEventBuilder
        extends AvroDomainEventBuilder<PreziusAuditCaseClosedEventBuilder, PreziusAuditCaseClosedEvent> {

    private static final String SYSTEM_NAME = "PREZIUS";
    private static final String SERVICE_NAME = "prezius-audit-scs";

    private final EventData eventData;

    private PreziusAuditCaseClosedEventBuilder(final EventData eventData) {
        super(PreziusAuditCaseClosedEvent::new);
        this.eventData = eventData;
        idempotenceId(eventData.auditCaseId().toString());
    }

    static PreziusAuditCaseClosedEventBuilder create(final EventData eventData) {
        return new PreziusAuditCaseClosedEventBuilder(eventData);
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
    protected PreziusAuditCaseClosedEventBuilder self() {
        return this;
    }

    @Override
    public PreziusAuditCaseClosedEvent build() {
        final PreziusAuditCaseClosedEvent event = super.build();
        final AuditCaseClosedReference auditCaseReference = AuditCaseClosedReference.newBuilder()
                .setType(eventData.auditOrigin().name())
                .setAuditCaseId(eventData.auditCaseId().toString())
                .setAuditCaseBusinessId(eventData.auditCaseBusinessId())
                .setApplicationId(eventData.applicationId() == null ? null : eventData.applicationId().toString())
                .setApplicationBusinessId(eventData.applicationBusinessId())
                .build();
        final BusinessPartnerReference businessPartnerReference = BusinessPartnerReference.newBuilder()
                .setBusinessPartnerId(eventData.businessPartnerId())
                .build();
        event.setReferences(PreziusAuditCaseClosedEventReferences.newBuilder()
                .setAuditCaseReference(auditCaseReference)
                .setBusinessPartnerReference(businessPartnerReference)
                .build());
        return event;
    }
}
