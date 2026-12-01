package ch.admin.bazg.prezius.audit.application.implementation.start;

import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditStartedEventPort;
import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditStartedEventPort.EventData;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCannotBeStartedException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditStatusTransitionNotAllowedException;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReviewGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.util.UUID;

import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.AUDIT_ONGOING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.PLANNING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.REVIEWING_DOCUMENTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class StartAuditCaseHandlerIT extends ITBase {

    private final StartAuditCaseHandler handler;
    private final AuditCaseRepository auditCaseRepository;
    private final BusinessPartnerRepository businessPartnerRepository;

    @MockitoBean
    private final PublishAuditStartedEventPort publishAuditStartedEventPort;

    private String businessPartnerId;

    @BeforeEach
    void setUp() {
        businessPartnerId = businessPartnerRepository.save(
                ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator.generate()).getId();
    }

    @Test
    void givenReviewingCaseWithFutureAuditDate_whenStartingAuditCase_thenTransitionsAndSetsStartedAt() {
        final ManualAuditCase auditCase = auditCaseRepository.save(ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartnerRepository.findById(businessPartnerId).orElseThrow())
                        .status(REVIEWING_DOCUMENTS)
                        .auditOn(LocalDate.now().plusDays(5))
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_SUBMITTED))));

        handler.start(auditCase.getId());

        final ManualAuditCase startedAuditCase = (ManualAuditCase) auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(startedAuditCase.getStatus()).isEqualTo(AUDIT_ONGOING);
        assertThat(startedAuditCase.getStartedAt()).isNotNull();
        assertThat(startedAuditCase.getDocumentReview().getStatus()).isEqualTo(DocumentReviewStatus.COMPLETE);

        final ArgumentCaptor<EventData> eventDataCaptor = ArgumentCaptor.forClass(EventData.class);
        verify(publishAuditStartedEventPort).publish(eventDataCaptor.capture());
        assertThat(eventDataCaptor.getValue()).isEqualTo(new EventData(
                AuditOrigin.MANUAL,
                auditCase.getId(),
                auditCase.getBusinessId(),
                businessPartnerId,
                null,
                null));
    }

    @Test
    void givenReviewingApplicationCase_whenStartingAuditCase_thenPublishesEventWithApplicationReferences() {
        final ApplicationAuditCase auditCase = auditCaseRepository.save(ApplicationAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartnerRepository.findById(businessPartnerId).orElseThrow())
                        .status(REVIEWING_DOCUMENTS)
                        .auditOn(LocalDate.now().plusDays(5))
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_SUBMITTED))));

        handler.start(auditCase.getId());

        final ArgumentCaptor<EventData> eventDataCaptor = ArgumentCaptor.forClass(EventData.class);
        verify(publishAuditStartedEventPort).publish(eventDataCaptor.capture());
        assertThat(eventDataCaptor.getValue()).isEqualTo(new EventData(
                AuditOrigin.APPLICATION,
                auditCase.getId(),
                auditCase.getBusinessId(),
                businessPartnerId,
                auditCase.getApplicationId(),
                auditCase.getApplicationBusinessId()));
    }

    @Test
    void givenReviewingCaseWithoutAuditDate_whenStartingAuditCase_thenThrowsAuditCannotBeStartedException() {
        final ManualAuditCase auditCase = store(REVIEWING_DOCUMENTS, null);

        assertThatThrownBy(() -> handler.start(auditCase.getId()))
                .isInstanceOf(AuditCannotBeStartedException.class);

        final AuditStatus status = auditCaseRepository.findById(auditCase.getId()).orElseThrow().getStatus();
        assertThat(status).isEqualTo(REVIEWING_DOCUMENTS);
        verify(publishAuditStartedEventPort, never()).publish(any());
    }

    @Test
    void givenUnknownAuditCaseId_whenStartingAuditCase_thenThrowsAuditCaseNotFoundException() {
        assertThatThrownBy(() -> handler.start(UUID.randomUUID()))
                .isInstanceOf(AuditCaseNotFoundException.class);
    }

    @Test
    void givenPlanningCaseWithFutureAuditDate_whenStartingAuditCase_thenThrowsTransitionNotAllowedException() {
        final ManualAuditCase auditCase = store(PLANNING, LocalDate.now().plusDays(5));

        assertThatThrownBy(() -> handler.start(auditCase.getId()))
                .isInstanceOf(AuditStatusTransitionNotAllowedException.class);
    }

    private ManualAuditCase store(final AuditStatus status, final LocalDate auditOn) {
        return auditCaseRepository.save(ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartnerRepository.findById(businessPartnerId).orElseThrow())
                        .status(status)
                        .auditOn(auditOn)
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_SUBMITTED))));
    }
}
