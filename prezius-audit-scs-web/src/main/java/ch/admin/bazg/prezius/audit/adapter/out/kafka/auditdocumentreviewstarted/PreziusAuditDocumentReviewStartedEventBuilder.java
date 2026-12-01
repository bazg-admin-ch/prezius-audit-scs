package ch.admin.bazg.prezius.audit.adapter.out.kafka.auditdocumentreviewstarted;

import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditDocumentReviewStartedEventPort.EventData;
import ch.admin.bazg.prezius.event.application.documentreview.AuditDocumentReviewStartedReference;
import ch.admin.bazg.prezius.event.application.documentreview.BusinessPartnerReference;
import ch.admin.bazg.prezius.event.application.documentreview.PreziusAuditDocumentReviewStartedEvent;
import ch.admin.bazg.prezius.event.application.documentreview.PreziusAuditDocumentReviewStartedEventReferences;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;

class PreziusAuditDocumentReviewStartedEventBuilder
        extends AvroDomainEventBuilder<PreziusAuditDocumentReviewStartedEventBuilder, PreziusAuditDocumentReviewStartedEvent> {

    private static final String SYSTEM_NAME = "PREZIUS";
    private static final String SERVICE_NAME = "prezius-audit-scs";

    private final EventData eventData;

    private PreziusAuditDocumentReviewStartedEventBuilder(final EventData eventData) {
        super(PreziusAuditDocumentReviewStartedEvent::new);
        this.eventData = eventData;
        idempotenceId(eventData.auditCaseId().toString());
    }

    static PreziusAuditDocumentReviewStartedEventBuilder create(final EventData eventData) {
        return new PreziusAuditDocumentReviewStartedEventBuilder(eventData);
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
    protected PreziusAuditDocumentReviewStartedEventBuilder self() {
        return this;
    }

    @Override
    public PreziusAuditDocumentReviewStartedEvent build() {
        final PreziusAuditDocumentReviewStartedEvent event = super.build();
        final AuditDocumentReviewStartedReference auditReference = AuditDocumentReviewStartedReference.newBuilder()
                .setType(eventData.auditOrigin().name())
                .setAuditCaseId(eventData.auditCaseId().toString())
                .setAuditCaseBusinessId(eventData.auditCaseBusinessId())
                .setApplicationId(eventData.applicationId() == null ? null : eventData.applicationId().toString())
                .setApplicationBusinessId(eventData.applicationBusinessId())
                .build();
        final BusinessPartnerReference businessPartnerReference = BusinessPartnerReference.newBuilder()
                .setBusinessPartnerId(eventData.businessPartnerId())
                .build();
        event.setReferences(PreziusAuditDocumentReviewStartedEventReferences.newBuilder()
                .setAuditDocumentReviewStartedReference(auditReference)
                .setBusinessPartnerReference(businessPartnerReference)
                .build());
        return event;
    }
}
