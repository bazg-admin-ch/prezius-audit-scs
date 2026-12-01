package ch.admin.bazg.prezius.audit.application.implementation.close;

import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.CloseAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReviewGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseClosedEvent;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import ch.admin.bit.jeap.messaging.transactionaloutbox.jpa.SpringDataJpaDeferredMessageRepository;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.DeferredMessage;
import io.confluent.kafka.serializers.KafkaAvroDeserializer;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.common.serialization.Deserializer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;

import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.AUDIT_ONGOING;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@EmbeddedKafka(partitions = 1, topics = AuditCaseClosedOutboxIT.CLOSED_TOPIC)
@TestPropertySource(properties = {
        "jeap.messaging.kafka.embedded=false",
        "jeap.messaging.kafka.cluster.default.bootstrapServers=${spring.embedded.kafka.brokers}",
        "jeap.messaging.transactional-outbox.scheduled-relay-enabled=false"
})
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class AuditCaseClosedOutboxIT extends ITBase {

    static final String CLOSED_TOPIC = "prezius-auditcase-closed";
    private static final String SCHEMA_REGISTRY_URL = "mock://my-registry";

    private final CloseAuditCaseUseCase closeAuditCaseUseCase;
    private final AuditCaseRepository auditCaseRepository;
    private final BusinessPartnerRepository businessPartnerRepository;
    private final SpringDataJpaDeferredMessageRepository deferredMessageRepository;
    private final PlatformTransactionManager transactionManager;

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    @Test
    void given_ongoing_application_audit_when_closing_then_persists_serialized_event_and_references_in_outbox()
            throws Exception {
        final BusinessPartner businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        final AuditCase auditCase = auditCaseRepository.save(ApplicationAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner).status(AUDIT_ONGOING)
                        .reportUploaded(true)
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.COMPLETE))));

        closeAuditCaseUseCase.close(auditCase.getId());

        final List<DeferredMessage> messages = findClosedEvents();
        assertThat(messages).hasSize(1);
        final DeferredMessage message = messages.getFirst();
        assertThat(message.getTopic()).isEqualTo(CLOSED_TOPIC);
        assertThat(message.getMessageTypeName()).isEqualTo("PreziusAuditCaseClosedEvent");
        assertThat(message.getMessageIdempotenceId()).isEqualTo(auditCase.getId().toString());

        final PreziusAuditCaseClosedEvent event = deserialize(message.getMessage());
        assertThat(event.getReferences().getAuditCaseReference().getType().toString()).isEqualTo("APPLICATION");
        assertThat(event.getReferences().getAuditCaseReference().getAuditCaseId().toString())
                .isEqualTo(auditCase.getId().toString());
        assertThat(event.getReferences().getAuditCaseReference().getAuditCaseBusinessId().toString())
                .isEqualTo(auditCase.getBusinessId());
        assertThat(event.getReferences().getAuditCaseReference().getApplicationId().toString())
                .isEqualTo(((ApplicationAuditCase) auditCase).getApplicationId().toString());
        assertThat(event.getReferences().getAuditCaseReference().getApplicationBusinessId().toString())
                .isEqualTo(((ApplicationAuditCase) auditCase).getApplicationBusinessId());
        assertThat(event.getReferences().getBusinessPartnerReference().getBusinessPartnerId().toString())
                .isEqualTo(businessPartner.getId());
    }

    @Test
    void given_outer_transaction_rolls_back_when_closing_then_rolls_back_audit_and_outbox_message() {
        final BusinessPartner businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        final AuditCase auditCase = auditCaseRepository.save(ApplicationAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner).status(AUDIT_ONGOING)
                        .reportUploaded(true)
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.COMPLETE))));
        final TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);

        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(transactionStatus -> {
            closeAuditCaseUseCase.close(auditCase.getId());
            throw new IllegalStateException("rollback close transaction");
        })).isInstanceOf(IllegalStateException.class);

        final AuditCase unchangedAuditCase = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(unchangedAuditCase.getStatus()).isEqualTo(AUDIT_ONGOING);
        assertThat(unchangedAuditCase.getClosedAt()).isNull();
        assertThat(findClosedEvents()).isEmpty();
    }

    private List<DeferredMessage> findClosedEvents() {
        return deferredMessageRepository.findAll().stream()
                .filter(message -> CLOSED_TOPIC.equals(message.getTopic()))
                .toList();
    }

    private PreziusAuditCaseClosedEvent deserialize(final byte[] payload) throws Exception {
        final Deserializer<Object> deserializer = new KafkaAvroDeserializer();
        deserializer.configure(Map.of(
                "schema.registry.url", SCHEMA_REGISTRY_URL,
                "specific.avro.reader", true), false);
        try {
            return (PreziusAuditCaseClosedEvent) deserializer.deserialize(CLOSED_TOPIC, payload);
        } finally {
            deserializer.close();
        }
    }
}
