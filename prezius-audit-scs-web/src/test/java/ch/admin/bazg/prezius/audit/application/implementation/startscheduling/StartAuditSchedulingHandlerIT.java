package ch.admin.bazg.prezius.audit.application.implementation.startscheduling;

import ch.admin.bazg.prezius.audit.domain.domainservice.AuditBusinessCalendar;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.StartAuditSchedulingUseCase;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditSchedulingCannotBeStartedException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditScheduling;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommand;
import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommandPayload;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class StartAuditSchedulingHandlerIT extends ITBase {

    private final StartAuditSchedulingHandler startAuditSchedulingHandler;
    private final AuditCaseRepository auditCaseRepository;
    private final BusinessPartnerRepository businessPartnerRepository;

    @MockitoBean
    private final TransactionalOutbox outbox;

    private String businessPartnerId;

    @BeforeEach
    void setUp() {
        final BusinessPartner businessPartner =
                businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        businessPartnerId = businessPartner.getId();
    }

    @Test
    void givenPlanningCase_whenStartingDateRangeScheduling_thenPersistsSchedulingAndNotifiesBusinessPartner() {
        final LocalDate auditOn = LocalDate.now().plusDays(30);
        final ManualAuditCase auditCase = saveCase(builder -> builder
                .status(AuditStatus.PLANNING)
                .auditOn(auditOn));
        final StartAuditSchedulingUseCase.Input input = dateRangeInput(auditCase.getId());

        startAuditSchedulingHandler.process(input);

        final AuditCase updatedAuditCase = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(updatedAuditCase.getStatus()).isEqualTo(AuditStatus.PLANNING);
        assertThat(updatedAuditCase.getAuditOn()).isEqualTo(auditOn);
        assertThat(updatedAuditCase.getAuditDurationInDays()).isEqualByComparingTo("2.5");
        assertThat(updatedAuditCase.getScheduling().getMode()).isEqualTo(SchedulingMode.DATE_RANGE);
        assertThat(updatedAuditCase.getScheduling().getStatus()).isEqualTo(SchedulingStatus.AWAITING_BP_RESPONSE);
        assertThat(updatedAuditCase.getScheduling().getRequestedRangeStartOn()).isEqualTo(input.requestedRangeStartOn());
        assertThat(updatedAuditCase.getScheduling().getRequestedRangeEndOn()).isEqualTo(input.requestedRangeEndOn());
        assertThat(updatedAuditCase.getScheduling().getRequestedAuditOn()).isNull();
        assertThat(updatedAuditCase.getScheduling().getMessageToBp()).isEqualTo(input.messageToBp());

        assertEnqueuedFor(auditCase);
    }

    @Test
    void givenReviewingCaseWithExistingScheduling_whenRestartingBindingRequest_thenReplacesOldProposalsAndResetsReminderState() {
        final LocalDateTime reminderSentAt = LocalDateTime.now().minusDays(1);
        final AuditScheduling existingScheduling = AuditScheduling.builder()
                .mode(SchedulingMode.DATE_RANGE)
                .status(SchedulingStatus.AWAITING_BP_RESPONSE)
                .proposedAuditDates(new ArrayList<>(List.of(AuditBusinessCalendar.today().plusDays(15))))
                .requestedRangeStartOn(LocalDate.now().plusDays(10))
                .requestedRangeEndOn(LocalDate.now().plusDays(23))
                .messageToBp("Old request")
                .build();
        final ManualAuditCase auditCase = saveCase(builder -> builder
                .status(AuditStatus.REVIEWING_DOCUMENTS)
                .auditOn(LocalDate.now().plusDays(20))
                .auditDurationInDays(new BigDecimal("1.5"))
                .scheduling(existingScheduling)
                .auditDateReminderRequired(true)
                .auditDateReminderSentAt(reminderSentAt));
        final StartAuditSchedulingUseCase.Input input = bindingRequestInput(auditCase.getId());

        startAuditSchedulingHandler.process(input);

        final AuditCase updatedAuditCase = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(updatedAuditCase.getStatus()).isEqualTo(AuditStatus.REVIEWING_DOCUMENTS);
        assertThat(updatedAuditCase.getAuditOn()).isNull();
        assertThat(updatedAuditCase.getAuditDurationInDays()).isEqualByComparingTo("2.5");
        assertThat(updatedAuditCase.getScheduling().getMode()).isEqualTo(SchedulingMode.BINDING_REQUEST);
        assertThat(updatedAuditCase.getScheduling().getStatus()).isEqualTo(SchedulingStatus.AWAITING_BP_RESPONSE);
        assertThat(updatedAuditCase.getScheduling().getRequestedRangeStartOn()).isNull();
        assertThat(updatedAuditCase.getScheduling().getRequestedRangeEndOn()).isNull();
        assertThat(updatedAuditCase.getScheduling().getRequestedAuditOn()).isEqualTo(input.requestedDate());
        assertThat(updatedAuditCase.getScheduling().getProposedAuditDates()).isEmpty();
        assertThat(updatedAuditCase.isAuditDateReminderRequired()).isFalse();
        assertThat(updatedAuditCase.getAuditDateReminderSentAt()).isNull();

        assertEnqueuedFor(auditCase);
    }

    @Test
    void givenRestartedPlanningCase_whenConfirmingNewAuditDate_thenStartsANewReminderCycle() {
        final LocalDateTime reminderSentAt = LocalDateTime.now().minusDays(1);
        final ManualAuditCase auditCase = saveCase(builder -> builder
                .status(AuditStatus.PLANNING)
                .auditOn(LocalDate.now().plusDays(30))
                .auditDateReminderRequired(true)
                .auditDateReminderSentAt(reminderSentAt));

        startAuditSchedulingHandler.process(bindingRequestInput(auditCase.getId()));

        final AuditCase scheduledAuditCase = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(scheduledAuditCase.isAuditDateReminderRequired()).isFalse();
        assertThat(scheduledAuditCase.getAuditDateReminderSentAt()).isNull();

        final LocalDate confirmedAuditOn = LocalDate.now().plusDays(20);
        scheduledAuditCase.confirmAuditDate(confirmedAuditOn);
        auditCaseRepository.saveAndFlush(scheduledAuditCase);

        final AuditCase confirmedAuditCase = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(confirmedAuditCase.getAuditOn()).isEqualTo(confirmedAuditOn);
        assertThat(confirmedAuditCase.isAuditDateReminderRequired()).isTrue();
        assertThat(confirmedAuditCase.getAuditDateReminderSentAt()).isNull();
    }

    @Test
    void givenUnknownAuditCaseId_whenStartingScheduling_thenThrowsNotFoundWithoutNotifying() {
        final UUID auditCaseId = UUID.randomUUID();

        assertThatThrownBy(() -> startAuditSchedulingHandler.process(dateRangeInput(auditCaseId)))
                .isInstanceOf(AuditCaseNotFoundException.class);

        assertNotEnqueued();
    }

    @Test
    void givenCaseInAnotherStatus_whenStartingScheduling_thenThrowsConflictWithoutChangingState() {
        final ManualAuditCase auditCase = saveCase(builder -> builder
                .status(AuditStatus.AUDIT_ONGOING)
                .auditOn(LocalDate.now().plusDays(30)));

        assertThatThrownBy(() -> startAuditSchedulingHandler.process(dateRangeInput(auditCase.getId())))
                .isInstanceOf(AuditSchedulingCannotBeStartedException.class);

        final AuditCase unchangedAuditCase = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(unchangedAuditCase.getStatus()).isEqualTo(AuditStatus.AUDIT_ONGOING);
        assertThat(unchangedAuditCase.getScheduling()).isNull();
        assertNotEnqueued();
    }

    @Test
    void givenDateRangeWithMissingEndDate_whenStartingScheduling_thenRejectsInputWithoutPersistingOrNotifying() {
        final ManualAuditCase auditCase = saveCase(UnaryOperator.identity());
        final StartAuditSchedulingUseCase.Input validInput = dateRangeInput(auditCase.getId());
        final StartAuditSchedulingUseCase.Input invalidInput = new StartAuditSchedulingUseCase.Input(
                validInput.auditCaseId(),
                SchedulingMode.DATE_RANGE,
                validInput.requestedRangeStartOn(),
                null,
                null,
                validInput.messageToBp(),
                validInput.auditDurationInDays());

        assertThatThrownBy(() -> startAuditSchedulingHandler.process(invalidInput))
                .isInstanceOf(ConstraintViolationException.class);

        assertThat(auditCaseRepository.findById(auditCase.getId()).orElseThrow().getScheduling()).isNull();
        assertNotEnqueued();
    }

    @Test
    void givenDurationOutsideHalfDaySteps_whenStartingScheduling_thenRejectsInputWithoutPersistingOrNotifying() {
        final ManualAuditCase auditCase = saveCase(UnaryOperator.identity());
        final StartAuditSchedulingUseCase.Input validInput = bindingRequestInput(auditCase.getId());
        final StartAuditSchedulingUseCase.Input invalidInput = new StartAuditSchedulingUseCase.Input(
                validInput.auditCaseId(),
                validInput.mode(),
                validInput.requestedRangeStartOn(),
                validInput.requestedRangeEndOn(),
                validInput.requestedDate(),
                validInput.messageToBp(),
                new BigDecimal("0.6"));

        assertThatThrownBy(() -> startAuditSchedulingHandler.process(invalidInput))
                .isInstanceOf(ConstraintViolationException.class);

        final AuditCase unchangedAuditCase = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(unchangedAuditCase.getScheduling()).isNull();
        assertThat(unchangedAuditCase.getAuditDurationInDays()).isNull();
        assertNotEnqueued();
    }

    @Test
    void givenNotificationEnqueueFailure_whenStartingScheduling_thenRollsBackTheAuditCaseChange() {
        final ManualAuditCase auditCase = saveCase(UnaryOperator.identity());
        doThrow(new IllegalStateException("Outbox enqueue failed"))
                .when(outbox)
                .sendMessage(any(NotificationCreateNotificationCommand.class),
                        eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));

        assertThatThrownBy(() -> startAuditSchedulingHandler.process(dateRangeInput(auditCase.getId())))
                .isInstanceOf(IllegalStateException.class);

        final AuditCase unchangedAuditCase = auditCaseRepository.findById(auditCase.getId()).orElseThrow();
        assertThat(unchangedAuditCase.getScheduling()).isNull();
        assertThat(unchangedAuditCase.getAuditDurationInDays()).isNull();
    }

    private void assertEnqueuedFor(final ManualAuditCase auditCase) {
        final ArgumentCaptor<NotificationCreateNotificationCommand> commandCaptor =
                ArgumentCaptor.forClass(NotificationCreateNotificationCommand.class);
        verify(outbox).sendMessage(commandCaptor.capture(),
                eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
        final NotificationCreateNotificationCommandPayload payload = commandCaptor.getValue().getPayload();
        assertThat(payload.getTarget().getBusinessPartnerForeignIDs()).containsExactly(businessPartnerId);
        assertThat(payload.getMessages())
                .allSatisfy(message -> assertThat(message.getBody()).contains(auditCase.getId().toString()));
    }

    private void assertNotEnqueued() {
        verify(outbox, never()).sendMessage(any(NotificationCreateNotificationCommand.class),
                eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
    }

    private ManualAuditCase saveCase(
            final UnaryOperator<ManualAuditCase.ManualAuditCaseBuilder> decorator) {
        final BusinessPartner businessPartner = businessPartnerRepository.findById(businessPartnerId).orElseThrow();
        return auditCaseRepository.save(ManualAuditCaseGenerator.generate(
                builder -> decorator.apply(builder.businessPartner(businessPartner))));
    }

    private static StartAuditSchedulingUseCase.Input dateRangeInput(final UUID auditCaseId) {
        final LocalDate rangeStart = LocalDate.now().plusDays(10);
        return new StartAuditSchedulingUseCase.Input(
                auditCaseId,
                SchedulingMode.DATE_RANGE,
                rangeStart,
                rangeStart.plusDays(13),
                null,
                "Please propose three dates.",
                new BigDecimal("2.5"));
    }

    private static StartAuditSchedulingUseCase.Input bindingRequestInput(final UUID auditCaseId) {
        return new StartAuditSchedulingUseCase.Input(
                auditCaseId,
                SchedulingMode.BINDING_REQUEST,
                null,
                null,
                LocalDate.now().plusDays(10),
                "Please confirm the requested date.",
                new BigDecimal("2.5"));
    }
}
