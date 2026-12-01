package ch.admin.bazg.prezius.audit.adapter.out.kafka;

import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.event.application.AuditCaseCanceledReference;
import ch.admin.bazg.prezius.event.application.PreziusAuditCaseCanceledEvent;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PreziusAuditCaseCanceledEventBuilderTest {

    @Test
    void givenNoAuditCase_whenBuild_thenThrowsException() {
        assertThatThrownBy(() -> PreziusAuditCaseCanceledEventBuilder.create()
                .idempotenceId("audit-case-id")
                .build())
                .isInstanceOf(AvroMessageBuilderException.class)
                .hasMessageContaining("PreziusAuditCaseCanceledEvent.auditCase");
    }

    @Test
    void givenApplicationAuditCase_whenBuild_thenMapsReferencesAndIdentity() {
        final ApplicationAuditCase auditCase = ApplicationAuditCaseGenerator.generate();
        final String idempotenceId = auditCase.getId().toString();

        final PreziusAuditCaseCanceledEvent event = PreziusAuditCaseCanceledEventBuilder.create()
                .idempotenceId(idempotenceId)
                .auditCase(auditCase)
                .build();

        assertThat(event.getIdentity().getIdempotenceId()).isEqualTo(idempotenceId);
        assertThat(event.getReferences().getAuditCaseReference().getType()).isEqualTo("APPLICATION");
        assertThat(event.getReferences().getAuditCaseReference().getAuditCaseId())
                .isEqualTo(auditCase.getId().toString());
        assertThat(event.getReferences().getAuditCaseReference().getAuditCaseBusinessId())
                .isEqualTo(auditCase.getBusinessId());
        assertThat(event.getReferences().getAuditCaseReference().getApplicationId())
                .isEqualTo(auditCase.getApplicationId().toString());
        assertThat(event.getReferences().getAuditCaseReference().getApplicationBusinessId())
                .isEqualTo(auditCase.getApplicationBusinessId());
        assertThat(event.getReferences().getBusinessPartnerReference().getBusinessPartnerId())
                .isEqualTo(auditCase.getBusinessPartner().getId());
    }

    @Test
    void givenManualAuditCase_whenBuild_thenMapsManualReferenceWithoutApplication() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate();

        final PreziusAuditCaseCanceledEvent event = PreziusAuditCaseCanceledEventBuilder.create()
                .idempotenceId(auditCase.getId().toString())
                .auditCase(auditCase)
                .build();

        final AuditCaseCanceledReference reference = event.getReferences().getAuditCaseReference();
        assertThat(reference.getType()).isEqualTo("MANUAL");
        assertThat(reference.getAuditCaseId()).isEqualTo(auditCase.getId().toString());
        assertThat(reference.getAuditCaseBusinessId()).isEqualTo(auditCase.getBusinessId());
        assertThat(reference.getApplicationId()).isNull();
        assertThat(reference.getApplicationBusinessId()).isNull();
        assertThat(event.getReferences().getBusinessPartnerReference().getBusinessPartnerId())
                .isEqualTo(auditCase.getBusinessPartner().getId());
    }
}
