package ch.admin.bazg.prezius.audit.adapter.out.kafka;

import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.event.application.AuditCaseCanceledReference;
import ch.admin.bazg.prezius.event.application.BusinessPartnerReference;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseCanceledEvent;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseCanceledEventReferences;
import ch.admin.bit.jeap.domainevent.avro.AvroDomainEventBuilder;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;

class PreziusAuditCaseCanceledEventBuilder extends AvroDomainEventBuilder<
        PreziusAuditCaseCanceledEventBuilder, PreziusAuditCaseCanceledEvent> {

    private AuditCase auditCase;

    private PreziusAuditCaseCanceledEventBuilder() {
        super(PreziusAuditCaseCanceledEvent::new);
    }

    public static PreziusAuditCaseCanceledEventBuilder create() {
        return new PreziusAuditCaseCanceledEventBuilder();
    }

    public PreziusAuditCaseCanceledEventBuilder auditCase(final AuditCase auditCase) {
        this.auditCase = auditCase;
        return this;
    }

    @Override
    protected String getServiceName() {
        return AuditCaseCanceledKafkaProducerContractConfig.SERVICE_NAME;
    }

    @Override
    protected String getSystemName() {
        return AuditCaseCanceledKafkaProducerContractConfig.SYSTEM_NAME;
    }

    @Override
    protected String getEventVersion() {
        return PreziusAuditCaseCanceledEvent.TypeRef.MESSAGE_TYPE_VERSION;
    }

    @Override
    protected PreziusAuditCaseCanceledEventBuilder self() {
        return this;
    }

    @Override
    public PreziusAuditCaseCanceledEvent build() {
        if (auditCase == null) {
            throw AvroMessageBuilderException.propertyNull("PreziusAuditCaseCanceledEvent.auditCase");
        }
        if (auditCase.getBusinessPartner() == null) {
            throw AvroMessageBuilderException.propertyNull("PreziusAuditCaseCanceledEvent.businessPartner");
        }

        final AuditCaseCanceledReference.Builder auditCaseReferenceBuilder = AuditCaseCanceledReference.newBuilder()
                .setType(auditCase.getOrigin().name())
                .setAuditCaseId(auditCase.getId().toString())
                .setAuditCaseBusinessId(auditCase.getBusinessId());
        if (auditCase instanceof ApplicationAuditCase applicationAuditCase) {
            auditCaseReferenceBuilder
                    .setApplicationId(applicationAuditCase.getApplicationId().toString())
                    .setApplicationBusinessId(applicationAuditCase.getApplicationBusinessId());
        }
        final AuditCaseCanceledReference auditCaseReference = auditCaseReferenceBuilder.build();
        final BusinessPartnerReference businessPartnerReference = BusinessPartnerReference.newBuilder()
                .setBusinessPartnerId(auditCase.getBusinessPartner().getId())
                .build();
        final PreziusAuditCaseCanceledEventReferences references = PreziusAuditCaseCanceledEventReferences.newBuilder()
                .setAuditCaseReference(auditCaseReference)
                .setBusinessPartnerReference(businessPartnerReference)
                .build();

        setReferences(references);
        return super.build();
    }
}
