package ch.admin.bazg.prezius.audit.application.implementation.confirmauditdate;

import ch.admin.bazg.prezius.audit.domain.domainservice.AuditBusinessCalendar;
import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommand;
import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommandPayload;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.ConfirmAuditDateUseCase;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditDateCannotBeConfirmedException;
import ch.admin.bazg.prezius.audit.domain.exception.ConfirmedAuditDateIsNotProposedException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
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
import ch.admin.bazg.prezius.event.application.documentreview.PreziusAuditDocumentReviewStartedEvent;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class ConfirmAuditDateHandlerIT extends ITBase {

    private final ConfirmAuditDateHandler handler;
    private final AuditCaseRepository auditCaseRepository;
    private final BusinessPartnerRepository businessPartnerRepository;

    @MockitoBean
    private final TransactionalOutbox outbox;

    @Test
    void givenDateRangeProposals_whenConfirming_thenPersistsSelectedDateAndEnqueuesOneConfirmation() {
        final LocalDate date = AuditBusinessCalendar.today().plusDays(15);
        final ManualAuditCase auditCase = saveCase(SchedulingMode.DATE_RANGE,
                SchedulingStatus.AWAITING_EMK_CONFIRMATION, List.of(date.plusDays(1), date, date.plusDays(2)));

        handler.process(new ConfirmAuditDateUseCase.Input(auditCase.getId(), date));

        assertConfirmed(auditCase, date, true);
        assertEnqueuedFor(auditCase, date);
        assertDocumentReviewStartedPublishedFor(auditCase);
    }

    @Test
    void givenExistingDocumentReview_whenReconfirming_thenDoesNotPublishDocumentReviewStarted() {
        final LocalDate date = LocalDate.now().plusDays(15);
        final BusinessPartner partner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        final ManualAuditCase auditCase = auditCaseRepository.save(ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(partner)
                .status(AuditStatus.REVIEWING_DOCUMENTS)
                .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_REQUIRED))
                .auditDurationInDays(new BigDecimal("2.5"))
                .scheduling(AuditScheduling.builder()
                        .mode(SchedulingMode.DATE_RANGE)
                        .status(SchedulingStatus.AWAITING_EMK_CONFIRMATION)
                        .proposedAuditDates(List.of(date)).build())));

        handler.process(new ConfirmAuditDateUseCase.Input(auditCase.getId(), date));

        assertThat(auditCaseRepository.findById(auditCase.getId()).orElseThrow().getAuditOn()).isEqualTo(date);
        assertEnqueuedFor(auditCase, date);
        verify(outbox, never()).sendMessage(any(PreziusAuditDocumentReviewStartedEvent.class),
                eq(PreziusAuditDocumentReviewStartedEvent.TypeRef.DEFAULT_TOPIC));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    void givenBindingAlternatives_whenConfirming_thenPersistsSelectedDateAndEnqueuesOneConfirmation(
            final int proposalCount) {
        final LocalDate date = LocalDate.now().plusDays(12);
        final List<LocalDate> proposals = IntStream.range(0, proposalCount)
                .mapToObj(date::plusDays).toList();
        final ManualAuditCase auditCase = saveCase(SchedulingMode.BINDING_REQUEST,
                SchedulingStatus.AWAITING_EMK_CONFIRMATION, proposals);

        handler.process(new ConfirmAuditDateUseCase.Input(auditCase.getId(), proposals.getLast()));

        assertConfirmed(auditCase, proposals.getLast(), false);
        assertEnqueuedFor(auditCase, proposals.getLast());
    }

    @Test
    void givenWrongSchedulingStatus_whenConfirming_thenPreservesCaseAndSendsNothing() {
        final LocalDate date = LocalDate.now().plusDays(20);
        final ManualAuditCase auditCase = saveCase(SchedulingMode.DATE_RANGE,
                SchedulingStatus.AWAITING_BP_RESPONSE, List.of(date));

        assertThatThrownBy(() -> handler.process(new ConfirmAuditDateUseCase.Input(auditCase.getId(), date)))
                .isInstanceOf(AuditDateCannotBeConfirmedException.class);
        assertUnchanged(auditCase);
    }

    @Test
    void givenDateNotProposed_whenConfirming_thenPreservesCaseAndSendsNothing() {
        final LocalDate date = LocalDate.now().plusDays(20);
        final ManualAuditCase auditCase = saveCase(SchedulingMode.BINDING_REQUEST,
                SchedulingStatus.AWAITING_EMK_CONFIRMATION, List.of(date));

        assertThatThrownBy(() -> handler.process(new ConfirmAuditDateUseCase.Input(auditCase.getId(), date.plusDays(1))))
                .isInstanceOf(ConfirmedAuditDateIsNotProposedException.class);
        assertUnchanged(auditCase);
    }

    @Test
    void givenPastProposal_whenConfirming_thenPreservesCaseAndSendsNothing() {
        final LocalDate yesterday = LocalDate.now().minusDays(1);
        final ManualAuditCase auditCase = saveCase(SchedulingMode.BINDING_REQUEST,
                SchedulingStatus.AWAITING_EMK_CONFIRMATION, List.of(yesterday));

        assertThatThrownBy(() -> handler.process(new ConfirmAuditDateUseCase.Input(auditCase.getId(), yesterday)))
                .isInstanceOf(AuditDateCannotBeConfirmedException.class);
        assertUnchanged(auditCase);
    }

    @Test
    void givenUnknownAuditCase_whenConfirming_thenRejectsWithoutSending() {
        assertThatThrownBy(() -> handler.process(new ConfirmAuditDateUseCase.Input(
                UUID.randomUUID(), LocalDate.now().plusDays(1))))
                .isInstanceOf(AuditCaseNotFoundException.class);
        verify(outbox, never()).sendMessage(any(NotificationCreateNotificationCommand.class),
                eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
    }

    @Test
    void givenAlreadyConfirmed_whenConfirmingAgain_thenRejectsWithoutSecondNotification() {
        final LocalDate date = LocalDate.now().plusDays(20);
        final ManualAuditCase auditCase = saveCase(SchedulingMode.DATE_RANGE,
                SchedulingStatus.AWAITING_EMK_CONFIRMATION, List.of(date));
        final ConfirmAuditDateUseCase.Input input = new ConfirmAuditDateUseCase.Input(auditCase.getId(), date);

        handler.process(input);

        assertThatThrownBy(() -> handler.process(input))
                .isInstanceOf(AuditDateCannotBeConfirmedException.class);
        assertEnqueuedFor(auditCase, date);
    }

    @Test
    void givenOutboxFailure_whenConfirming_thenRollsBackCaseUpdate() {
        final LocalDate date = LocalDate.now().plusDays(20);
        final ManualAuditCase auditCase = saveCase(SchedulingMode.DATE_RANGE,
                SchedulingStatus.AWAITING_EMK_CONFIRMATION, List.of(date));
        doThrow(new IllegalStateException("Outbox failure")).when(outbox)
                .sendMessage(any(NotificationCreateNotificationCommand.class),
                        eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));

        assertThatThrownBy(() -> handler.process(new ConfirmAuditDateUseCase.Input(auditCase.getId(), date)))
                .isInstanceOf(IllegalStateException.class);

        assertCaseUnchanged(auditCase);
        verify(outbox).sendMessage(any(NotificationCreateNotificationCommand.class),
                eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
    }

    private ManualAuditCase saveCase(
            final SchedulingMode mode, final SchedulingStatus status, final List<LocalDate> proposals) {
        final BusinessPartner partner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        return auditCaseRepository.save(ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(partner)
                .auditDurationInDays(new BigDecimal("2.5"))
                .scheduling(AuditScheduling.builder()
                        .mode(mode).status(status).proposedAuditDates(proposals).build())));
    }

    private void assertConfirmed(final ManualAuditCase auditCase, final LocalDate date, final boolean reminderRequired) {
        final AuditCase reloaded = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(reloaded.getAuditOn()).isEqualTo(date);
        assertThat(reloaded.getStatus()).isEqualTo(AuditStatus.REVIEWING_DOCUMENTS);
        assertThat(reloaded.isAuditDateReminderRequired()).isEqualTo(reminderRequired);
        assertThat(reloaded.getAuditDateReminderSentAt()).isNull();
    }

    private void assertUnchanged(final ManualAuditCase auditCase) {
        assertCaseUnchanged(auditCase);
        verify(outbox, never()).sendMessage(any(NotificationCreateNotificationCommand.class),
                eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
        verify(outbox, never()).sendMessage(any(PreziusAuditDocumentReviewStartedEvent.class),
                eq(PreziusAuditDocumentReviewStartedEvent.TypeRef.DEFAULT_TOPIC));
    }

    private void assertCaseUnchanged(final ManualAuditCase auditCase) {
        final AuditCase reloaded = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(reloaded.getAuditOn()).isNull();
        assertThat(reloaded.getStatus()).isEqualTo(AuditStatus.PLANNING);
        assertThat(reloaded.isAuditDateReminderRequired()).isFalse();
    }

    private void assertEnqueuedFor(final ManualAuditCase auditCase, final LocalDate date) {
        final ArgumentCaptor<NotificationCreateNotificationCommand> captor =
                ArgumentCaptor.forClass(NotificationCreateNotificationCommand.class);
        verify(outbox).sendMessage(captor.capture(),
                eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
        final NotificationCreateNotificationCommandPayload payload = captor.getValue().getPayload();
        assertThat(payload.getTarget().getBusinessPartnerForeignIDs())
                .containsExactly(auditCase.getBusinessPartner().getId());
        assertThat(payload.getMessages()).hasSize(4)
                .allSatisfy(message -> assertThat(message.getBody())
                        .contains(date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))));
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
