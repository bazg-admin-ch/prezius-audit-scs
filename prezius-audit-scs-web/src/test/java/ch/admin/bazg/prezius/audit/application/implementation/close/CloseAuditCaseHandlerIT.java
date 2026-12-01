package ch.admin.bazg.prezius.audit.application.implementation.close;

import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditCaseClosedEventPort;
import ch.admin.bazg.prezius.audit.application.ports.out.event.PublishAuditCaseClosedEventPort.EventData;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditStatusTransitionNotAllowedException;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReviewGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.AUDIT_ONGOING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.CANCELED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.CLOSED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.PLANNING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.REVIEWING_DOCUMENTS;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class CloseAuditCaseHandlerIT extends ITBase {

    private final CloseAuditCaseHandler handler;
    private final AuditCaseRepository auditCaseRepository;
    private final BusinessPartnerRepository businessPartnerRepository;

    @MockitoBean
    private final PublishAuditCaseClosedEventPort publishAuditCaseClosedEventPort;

    private BusinessPartner businessPartner;

    @BeforeEach
    void setUp() {
        businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
    }

    @Test
    void given_ongoing_application_audit_when_closing_then_closes_and_publishes_all_references() {
        final ApplicationAuditCase auditCase = auditCaseRepository.save(ApplicationAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner).status(AUDIT_ONGOING)
                        .reportUploaded(true)
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_SUBMITTED))));

        handler.close(auditCase.getId());

        final AuditCase closedAuditCase = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(closedAuditCase.getStatus()).isEqualTo(CLOSED);
        assertThat(closedAuditCase.getClosedAt()).isNotNull();
        assertThat(closedAuditCase.getDocumentReview().getStatus()).isEqualTo(DocumentReviewStatus.COMPLETE);
        assertThat(closedAuditCase.getModifiedAt()).isNotNull();

        final ArgumentCaptor<EventData> eventDataCaptor = ArgumentCaptor.forClass(EventData.class);
        verify(publishAuditCaseClosedEventPort).publish(eventDataCaptor.capture());
        assertThat(eventDataCaptor.getValue()).isEqualTo(new EventData(
                AuditOrigin.APPLICATION,
                auditCase.getId(),
                auditCase.getBusinessId(),
                businessPartner.getId(),
                auditCase.getApplicationId(),
                auditCase.getApplicationBusinessId()));
    }

    @Test
    void given_ongoing_manual_audit_when_closing_then_closes_and_publishes_null_application_references() {
        final AuditCase auditCase = auditCaseRepository.save(ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner).status(AUDIT_ONGOING)
                        .reportUploaded(true)
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_SUBMITTED))));

        handler.close(auditCase.getId());

        final AuditCase closedAuditCase = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(closedAuditCase.getStatus()).isEqualTo(CLOSED);
        assertThat(closedAuditCase.getClosedAt()).isNotNull();
        assertThat(closedAuditCase.getDocumentReview().getStatus()).isEqualTo(DocumentReviewStatus.COMPLETE);

        final ArgumentCaptor<EventData> eventDataCaptor = ArgumentCaptor.forClass(EventData.class);
        verify(publishAuditCaseClosedEventPort).publish(eventDataCaptor.capture());
        assertThat(eventDataCaptor.getValue()).isEqualTo(new EventData(
                AuditOrigin.MANUAL,
                auditCase.getId(),
                auditCase.getBusinessId(),
                businessPartner.getId(),
                null,
                null));
    }

    @ParameterizedTest
    @MethodSource("invalidCloseAuditCases")
    void given_audit_case_not_ongoing_when_closing_then_rejects_without_publishing(
            final AuditStatus status,
            final boolean applicationOrigin) {
        final AuditCase auditCase = saveAuditCase(status, applicationOrigin);
        final LocalDateTime previousModifiedAt = auditCaseRepository.findById(auditCase.getId())
                .orElseThrow()
                .getModifiedAt();

        assertThatThrownBy(() -> handler.close(auditCase.getId()))
                .isInstanceOf(AuditStatusTransitionNotAllowedException.class);

        final AuditCase unchangedAuditCase = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(unchangedAuditCase.getStatus()).isEqualTo(status);
        assertThat(unchangedAuditCase.getClosedAt()).isNull();
        assertThat(unchangedAuditCase.getModifiedAt()).isEqualTo(previousModifiedAt);
        verify(publishAuditCaseClosedEventPort, never()).publish(any());
    }

    @Test
    void given_unknown_audit_case_id_when_closing_then_throws_not_found_without_publishing() {
        final UUID auditCaseId = UUID.randomUUID();

        assertThatThrownBy(() -> handler.close(auditCaseId))
                .isInstanceOf(AuditCaseNotFoundException.class);

        verify(publishAuditCaseClosedEventPort, never()).publish(any());
    }

    @Test
    void given_closed_audit_case_when_closing_again_then_returns_conflict_without_changing_close_time_or_republishing() {
        final AuditCase auditCase = auditCaseRepository.save(ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner).status(AUDIT_ONGOING)
                        .reportUploaded(true)
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.COMPLETE))));

        handler.close(auditCase.getId());
        final LocalDateTime firstClosedAt = auditCaseRepository.findById(auditCase.getId())
                .orElseThrow()
                .getClosedAt();

        assertThatThrownBy(() -> handler.close(auditCase.getId()))
                .isInstanceOf(AuditStatusTransitionNotAllowedException.class);

        final AuditCase closedAuditCase = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(closedAuditCase.getClosedAt()).isEqualTo(firstClosedAt);
        verify(publishAuditCaseClosedEventPort).publish(any());
    }

    @Test
    void given_event_port_fails_when_closing_then_rolls_back_audit_changes() {
        final AuditCase auditCase = auditCaseRepository.save(ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner).status(AUDIT_ONGOING)
                        .reportUploaded(true)
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.COMPLETE))));
        doThrow(new IllegalStateException("event publication failed"))
                .when(publishAuditCaseClosedEventPort).publish(any());

        assertThatThrownBy(() -> handler.close(auditCase.getId()))
                .isInstanceOf(IllegalStateException.class);

        final AuditCase unchangedAuditCase = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(unchangedAuditCase.getStatus()).isEqualTo(AUDIT_ONGOING);
        assertThat(unchangedAuditCase.getClosedAt()).isNull();
    }

    private static Stream<Arguments> invalidCloseAuditCases() {
        return Stream.of(PLANNING, REVIEWING_DOCUMENTS, CLOSED, CANCELED)
                .flatMap(status -> Stream.of(false, true).map(applicationOrigin ->
                        Arguments.of(status, applicationOrigin)));
    }

    private AuditCase saveAuditCase(final AuditStatus status, final boolean applicationOrigin) {
        if (applicationOrigin) {
            return auditCaseRepository.save(ApplicationAuditCaseGenerator.generate(
                    builder -> builder.businessPartner(businessPartner).status(status)));
        }
        return auditCaseRepository.save(ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner).status(status)));
    }
}
