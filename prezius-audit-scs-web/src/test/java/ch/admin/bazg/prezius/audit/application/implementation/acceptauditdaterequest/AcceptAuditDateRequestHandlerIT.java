package ch.admin.bazg.prezius.audit.application.implementation.acceptauditdaterequest;

import ch.admin.bazg.prezius.audit.domain.domainservice.AuditBusinessCalendar;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.AcceptAuditDateRequestUseCase;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditDateRequestCannotBeAcceptedException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReview;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReviewGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditScheduling;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommand;
import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommandPayload;
import ch.admin.bazg.prezius.event.application.documentreview.PreziusAuditDocumentReviewStartedEvent;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class AcceptAuditDateRequestHandlerIT extends ITBase {

    private final AcceptAuditDateRequestHandler handler;
    private final AuditCaseRepository auditCaseRepository;
    private final BusinessPartnerRepository businessPartnerRepository;

    @MockitoBean
    private final TransactionalOutbox outbox;

    @Test
    void givenOwningPartnerAndPlanningCase_whenAccepting_thenPersistsAndSendsOnce() {
        final LocalDate date = AuditBusinessCalendar.today().plusDays(15);
        final ManualAuditCase auditCase = saveCase(AuditStatus.PLANNING, SchedulingMode.BINDING_REQUEST, date);
        final String partnerId = auditCase.getBusinessPartner().getId();

        handler.process(new AcceptAuditDateRequestUseCase.Input(auditCase.getId(), List.of(partnerId)));

        final AuditCase reloaded = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(reloaded.getAuditOn()).isEqualTo(date);
        assertThat(reloaded.getStatus()).isEqualTo(AuditStatus.REVIEWING_DOCUMENTS);
        assertThat(reloaded.isAuditDateReminderRequired()).isTrue();
        assertEnqueuedFor(auditCase, date);
        assertDocumentReviewStartedPublishedFor(auditCase);
    }

    @Test
    void givenRescheduledReviewingCase_whenAccepting_thenKeepsReviewingStatusAndDoesNotPublishDocumentReviewStarted() {
        final LocalDate date = AuditBusinessCalendar.today().plusDays(14);
        final ManualAuditCase auditCase = saveCase(AuditStatus.REVIEWING_DOCUMENTS, SchedulingMode.BINDING_REQUEST, date,
                AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_REQUIRED));

        handler.process(new AcceptAuditDateRequestUseCase.Input(
                auditCase.getId(), List.of(auditCase.getBusinessPartner().getId())));

        final AuditCase reloaded = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(reloaded.getAuditOn()).isEqualTo(date);
        assertThat(reloaded.getStatus()).isEqualTo(AuditStatus.REVIEWING_DOCUMENTS);
        assertThat(reloaded.isAuditDateReminderRequired()).isFalse();
        assertThat(reloaded.getAuditDateReminderSentAt()).isNull();
        assertEnqueuedFor(auditCase, date);
        verify(outbox, never()).sendMessage(any(PreziusAuditDocumentReviewStartedEvent.class),
                eq(PreziusAuditDocumentReviewStartedEvent.TypeRef.DEFAULT_TOPIC));
    }

    @Test
    void givenAnotherPartner_whenAccepting_thenRejectsWithoutNotifying() {
        final ManualAuditCase auditCase = saveCase(AuditStatus.PLANNING, SchedulingMode.BINDING_REQUEST,
                LocalDate.now().plusDays(20));
        assertThatThrownBy(() -> handler.process(new AcceptAuditDateRequestUseCase.Input(
                auditCase.getId(), List.of("other-partner"))))
                .isInstanceOf(AuditCaseNotOwnedByBusinessPartnerException.class);
        assertUnchanged(auditCase);
    }

    @Test
    void givenWrongMode_whenAccepting_thenRejectsWithoutNotifying() {
        final ManualAuditCase auditCase = saveCase(AuditStatus.PLANNING, SchedulingMode.DATE_RANGE,
                LocalDate.now().plusDays(20));
        assertThatThrownBy(() -> handler.process(new AcceptAuditDateRequestUseCase.Input(
                auditCase.getId(), List.of(auditCase.getBusinessPartner().getId()))))
                .isInstanceOf(AuditDateRequestCannotBeAcceptedException.class);
        assertUnchanged(auditCase);
    }

    @Test
    void givenAlreadyAccepted_whenAcceptingAgain_thenRejectsWithoutSecondNotification() {
        final ManualAuditCase auditCase = saveCase(AuditStatus.PLANNING, SchedulingMode.BINDING_REQUEST,
                LocalDate.now().plusDays(20));
        final AcceptAuditDateRequestUseCase.Input input = new AcceptAuditDateRequestUseCase.Input(
                auditCase.getId(), List.of(auditCase.getBusinessPartner().getId()));
        handler.process(input);
        assertThatThrownBy(() -> handler.process(input))
                .isInstanceOf(AuditDateRequestCannotBeAcceptedException.class);
        assertEnqueuedFor(auditCase, auditCaseRepository.findById(auditCase.getId()).orElseThrow().getAuditOn());
    }

    @Test
    void givenMissingScope_whenAccepting_thenRejectsInvalidInput() {
        final ManualAuditCase auditCase = saveCase(AuditStatus.PLANNING, SchedulingMode.BINDING_REQUEST,
                LocalDate.now().plusDays(20));
        assertThatThrownBy(() -> handler.process(new AcceptAuditDateRequestUseCase.Input(auditCase.getId(), List.of())))
                .isInstanceOf(ConstraintViolationException.class);
        assertUnchanged(auditCase);
    }

    @Test
    void givenNotificationFailure_whenAccepting_thenRollsBack() {
        final ManualAuditCase auditCase = saveCase(AuditStatus.PLANNING, SchedulingMode.BINDING_REQUEST,
                LocalDate.now().plusDays(20));
        doThrow(new IllegalStateException("Outbox failure")).when(outbox)
                .sendMessage(any(NotificationCreateNotificationCommand.class),
                        eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
        assertThatThrownBy(() -> handler.process(new AcceptAuditDateRequestUseCase.Input(
                auditCase.getId(), List.of(auditCase.getBusinessPartner().getId()))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(auditCaseRepository.findById(auditCase.getId()).orElseThrow().getAuditOn()).isNull();
    }

    private ManualAuditCase saveCase(
            final AuditStatus status, final SchedulingMode mode, final LocalDate date) {
        return saveCase(status, mode, date, null);
    }

    private ManualAuditCase saveCase(
            final AuditStatus status, final SchedulingMode mode, final LocalDate date,
            final AuditDocumentReview documentReview) {
        final BusinessPartner partner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        return auditCaseRepository.save(ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(partner)
                .status(status)
                .documentReview(documentReview)
                .auditDurationInDays(new BigDecimal("2.5"))
                .scheduling(AuditScheduling.builder()
                        .mode(mode).status(SchedulingStatus.AWAITING_BP_RESPONSE)
                        .requestedAuditOn(date).build())));
    }

    private void assertUnchanged(final ManualAuditCase auditCase) {
        assertThat(auditCaseRepository.findById(auditCase.getId()).orElseThrow().getAuditOn()).isNull();
        verify(outbox, never()).sendMessage(any(NotificationCreateNotificationCommand.class),
                eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
        verify(outbox, never()).sendMessage(any(PreziusAuditDocumentReviewStartedEvent.class),
                eq(PreziusAuditDocumentReviewStartedEvent.TypeRef.DEFAULT_TOPIC));
    }

    private void assertEnqueuedFor(final ManualAuditCase auditCase, final LocalDate auditOn) {
        final ArgumentCaptor<NotificationCreateNotificationCommand> commandCaptor =
                ArgumentCaptor.forClass(NotificationCreateNotificationCommand.class);
        verify(outbox).sendMessage(commandCaptor.capture(),
                eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
        final NotificationCreateNotificationCommandPayload payload = commandCaptor.getValue().getPayload();
        assertThat(payload.getTarget().getBusinessPartnerForeignIDs())
                .containsExactly(auditCase.getBusinessPartner().getId());
        assertThat(payload.getMessages())
                .allSatisfy(message -> assertThat(message.getBody())
                        .contains(auditOn.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))));
    }

    private void assertDocumentReviewStartedPublishedFor(final ManualAuditCase auditCase) {
        final ArgumentCaptor<PreziusAuditDocumentReviewStartedEvent> captor =
                ArgumentCaptor.forClass(PreziusAuditDocumentReviewStartedEvent.class);
        verify(outbox).sendMessage(captor.capture(),
                eq(PreziusAuditDocumentReviewStartedEvent.TypeRef.DEFAULT_TOPIC));
        final PreziusAuditDocumentReviewStartedEvent event = captor.getValue();
        assertThat(event.getReferences().getAuditDocumentReviewStartedReference().getType().toString())
                .isEqualTo("MANUAL");
        assertThat(event.getReferences().getAuditDocumentReviewStartedReference().getAuditCaseId().toString())
                .isEqualTo(auditCase.getId().toString());
        assertThat(event.getReferences().getBusinessPartnerReference().getBusinessPartnerId().toString())
                .isEqualTo(auditCase.getBusinessPartner().getId());
    }
}
