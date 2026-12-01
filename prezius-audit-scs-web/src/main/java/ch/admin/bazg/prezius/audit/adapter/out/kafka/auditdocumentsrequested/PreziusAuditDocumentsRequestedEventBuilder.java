package ch.admin.bazg.prezius.audit.adapter.out.kafka.auditdocumentsrequested;

import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditDocumentsRequestedEventPort.EventData;
import ch.admin.bazg.prezius.event.registration.auditdocumentsrequested.AuditDocumentsRequestedReference;
import ch.admin.bazg.prezius.event.registration.auditdocumentsrequested.BusinessPartnerReference;
import ch.admin.bazg.prezius.event.registration.auditdocumentsrequested.PreziusAuditDocumentsRequestedEvent;
import ch.admin.bazg.prezius.event.registration.auditdocumentsrequested.PreziusAuditDocumentsRequestedEventReferences;
import ch.admin.bazg.prezius.event.registration.auditdocumentsrequested.PreziusAuditDocumentsRequestedPayload;
import ch.admin.bazg.prezius.event.registration.auditdocumentsrequested.RejectedDocument;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;

import java.util.List;
import java.util.UUID;

class PreziusAuditDocumentsRequestedEventBuilder
        extends AvroDomainEventBuilder<PreziusAuditDocumentsRequestedEventBuilder, PreziusAuditDocumentsRequestedEvent> {

    static final String DOCUMENT_TYPE_AUDIT_PROOF = "AUDIT_PROOF";

    private static final String SYSTEM_NAME = "PREZIUS";
    private static final String SERVICE_NAME = "prezius-audit-scs";

    private final EventData eventData;

    private PreziusAuditDocumentsRequestedEventBuilder(final EventData eventData) {
        super(PreziusAuditDocumentsRequestedEvent::new);
        this.eventData = eventData;
        idempotenceId(UUID.randomUUID().toString());
    }

    static PreziusAuditDocumentsRequestedEventBuilder create(final EventData eventData) {
        return new PreziusAuditDocumentsRequestedEventBuilder(eventData);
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
    protected PreziusAuditDocumentsRequestedEventBuilder self() {
        return this;
    }

    @Override
    public PreziusAuditDocumentsRequestedEvent build() {
        final PreziusAuditDocumentsRequestedEvent event = super.build();
        final AuditDocumentsRequestedReference auditCaseReference = AuditDocumentsRequestedReference.newBuilder()
                .setType(eventData.auditOrigin().name())
                .setAuditCaseId(eventData.auditCaseId().toString())
                .setAuditCaseBusinessId(eventData.auditCaseBusinessId())
                .build();
        final BusinessPartnerReference businessPartnerReference = BusinessPartnerReference.newBuilder()
                .setBusinessPartnerId(eventData.businessPartnerId())
                .build();
        event.setReferences(PreziusAuditDocumentsRequestedEventReferences.newBuilder()
                .setAuditCaseReference(auditCaseReference)
                .setBusinessPartnerReference(businessPartnerReference)
                .build());
        final RejectedDocument rejectedDocument = RejectedDocument.newBuilder()
                .setDocumentType(DOCUMENT_TYPE_AUDIT_PROOF)
                .setFileNames(List.copyOf(eventData.flaggedFileNames()))
                .build();
        event.setPayload(PreziusAuditDocumentsRequestedPayload.newBuilder()
                .setRejectedDocuments(List.of(rejectedDocument))
                .build());
        return event;
    }
}
