package ch.admin.bazg.prezius.audit.application.implementation.sendauditdatereminder;

import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommand;
import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommandPayload;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.domainservice.AuditBusinessCalendar;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class SendAuditDateReminderHandlerIT extends ITBase {

    private static final LocalDateTime EARLIER_REMINDER = LocalDateTime.of(2026, 1, 5, 9, 0);

    private final SendAuditDateReminderHandler handlerUnderTest;
    private final AuditCaseRepository auditCaseRepository;
    private final BusinessPartnerRepository businessPartnerRepository;

    @MockitoBean
    private final TransactionalOutbox outbox;

    @Test
    void givenDueAuditCase_whenProcessing_thenEnqueuesOneReminderAndStoresSentTimestamp() {
        final ManualAuditCase auditCase = save(today().plusDays(10), "2.5", true, null, AuditStatus.REVIEWING_DOCUMENTS);

        handlerUnderTest.process();

        final NotificationCreateNotificationCommandPayload payload = singleEnqueuedPayload();
        assertThat(payload.getTarget().getBusinessPartnerForeignIDs())
                .containsExactly(auditCase.getBusinessPartner().getId());
        assertThat(payload.getMessages()).hasSize(4)
                .extracting(message -> message.getSubject())
                .containsExactly("Terminerinnerung Audit", "Rappel du rendez-vous d'audit",
                        "Promemoria dell'appuntamento di audit", "Reminder audit appointment");
        assertThat(payload.getMessages().getFirst().getBody())
                .contains(formatted(auditCase.getAuditOn()),
                        formatted(auditCase.getAuditOn().plusDays(2)),
                        auditCase.getId().toString());
        final AuditCase reloaded = reload(auditCase);
        assertThat(reloaded.getAuditDateReminderSentAt()).isNotNull();
        assertThat(reloaded.isAuditDateReminderRequired()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 14})
    void givenAuditDateInsideTheWindow_whenProcessing_thenSendsReminder(final int daysAhead) {
        final ManualAuditCase auditCase = save(today().plusDays(daysAhead), "1.0", true, null,
                AuditStatus.REVIEWING_DOCUMENTS);

        handlerUnderTest.process();

        assertThat(reload(auditCase).getAuditDateReminderSentAt()).isNotNull();
        verify(outbox).sendMessage(any(NotificationCreateNotificationCommand.class),
                eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 15, 40})
    void givenAuditDateOutsideTheWindow_whenProcessing_thenSendsNothing(final int daysAhead) {
        final ManualAuditCase auditCase = save(today().plusDays(daysAhead), "1.0", true, null,
                AuditStatus.REVIEWING_DOCUMENTS);

        handlerUnderTest.process();

        assertThat(reload(auditCase).getAuditDateReminderSentAt()).isNull();
        verifyNothingEnqueued();
    }

    @Test
    void givenReminderNotRequired_whenProcessing_thenSendsNothing() {
        final ManualAuditCase auditCase = save(today().plusDays(5), "1.0", false, null, AuditStatus.REVIEWING_DOCUMENTS);

        handlerUnderTest.process();

        assertThat(reload(auditCase).getAuditDateReminderSentAt()).isNull();
        verifyNothingEnqueued();
    }

    @Test
    void givenReminderAlreadySent_whenProcessing_thenSendsNothingAndKeepsTheOriginalTimestamp() {
        final ManualAuditCase auditCase = save(today().plusDays(5), "1.0", true, EARLIER_REMINDER,
                AuditStatus.REVIEWING_DOCUMENTS);

        handlerUnderTest.process();

        assertThat(reload(auditCase).getAuditDateReminderSentAt()).isEqualTo(EARLIER_REMINDER);
        verifyNothingEnqueued();
    }

    @ParameterizedTest
    @EnumSource(value = AuditStatus.class, names = "REVIEWING_DOCUMENTS", mode = EnumSource.Mode.EXCLUDE)
    void givenStatusOtherThanReviewingDocuments_whenProcessing_thenSendsNothing(final AuditStatus status) {
        final ManualAuditCase auditCase = save(today().plusDays(5), "1.0", true, null, status);

        handlerUnderTest.process();

        assertThat(reload(auditCase).getAuditDateReminderSentAt()).isNull();
        verifyNothingEnqueued();
    }

    @Test
    void givenSuccessfulRun_whenProcessingAgain_thenDoesNotSendADuplicate() {
        final ManualAuditCase auditCase = save(today().plusDays(7), "1.0", true, null, AuditStatus.REVIEWING_DOCUMENTS);

        handlerUnderTest.process();
        final LocalDateTime firstSentAt = reload(auditCase).getAuditDateReminderSentAt();
        handlerUnderTest.process();

        verify(outbox, times(1)).sendMessage(any(NotificationCreateNotificationCommand.class),
                eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
        assertThat(reload(auditCase).getAuditDateReminderSentAt()).isEqualTo(firstSentAt);
    }

    @Test
    void givenSeveralDueAuditCases_whenProcessing_thenSendsOneReminderForEach() {
        final List<ManualAuditCase> auditCases = IntStream.rangeClosed(1, 3)
                .mapToObj(days -> save(today().plusDays(days), "1.0", true, null, AuditStatus.REVIEWING_DOCUMENTS))
                .toList();

        handlerUnderTest.process();

        verify(outbox, times(3)).sendMessage(any(NotificationCreateNotificationCommand.class),
                eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
        assertThat(auditCases).allSatisfy(auditCase ->
                assertThat(reload(auditCase).getAuditDateReminderSentAt()).isNotNull());
    }

    @Test
    void givenOutboxFailureForOneAuditCase_whenProcessing_thenRollsItBackAndStillRemindsTheOthers() {
        final ManualAuditCase failing = save(today().plusDays(2), "1.0", true, null, AuditStatus.REVIEWING_DOCUMENTS);
        final ManualAuditCase succeeding = save(today().plusDays(3), "1.0", true, null,
                AuditStatus.REVIEWING_DOCUMENTS);
        doThrow(new IllegalStateException("Outbox failure")).doNothing().when(outbox)
                .sendMessage(any(NotificationCreateNotificationCommand.class),
                        eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));

        handlerUnderTest.process();

        assertThat(reload(failing).getAuditDateReminderSentAt()).isNull();
        assertThat(reload(succeeding).getAuditDateReminderSentAt()).isNotNull();
        verify(outbox, times(2)).sendMessage(any(NotificationCreateNotificationCommand.class),
                eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
    }

    @Test
    void givenFailedReminder_whenProcessingOnTheNextRun_thenRetriesIt() {
        final ManualAuditCase auditCase = save(today().plusDays(2), "1.0", true, null, AuditStatus.REVIEWING_DOCUMENTS);
        doThrow(new IllegalStateException("Outbox failure")).doNothing().when(outbox)
                .sendMessage(any(NotificationCreateNotificationCommand.class),
                        eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));

        handlerUnderTest.process();
        assertThat(reload(auditCase).getAuditDateReminderSentAt()).isNull();
        handlerUnderTest.process();

        assertThat(reload(auditCase).getAuditDateReminderSentAt()).isNotNull();
    }

    @Test
    void givenAuditCaseWithoutDuration_whenProcessing_thenSkipsItWithoutBlockingTheOthers() {
        final ManualAuditCase withoutDuration = save(today().plusDays(2), null, true, null,
                AuditStatus.REVIEWING_DOCUMENTS);
        final ManualAuditCase complete = save(today().plusDays(4), "1.0", true, null, AuditStatus.REVIEWING_DOCUMENTS);

        handlerUnderTest.process();

        assertThat(reload(withoutDuration).getAuditDateReminderSentAt()).isNull();
        assertThat(reload(complete).getAuditDateReminderSentAt()).isNotNull();
    }

    @Test
    void givenNoAuditCases_whenProcessing_thenSendsNothing() {
        handlerUnderTest.process();

        verifyNothingEnqueued();
    }

    private ManualAuditCase save(
            final LocalDate auditOn,
            final String durationInDays,
            final boolean reminderRequired,
            final LocalDateTime reminderSentAt,
            final AuditStatus status) {
        final BusinessPartner partner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        return auditCaseRepository.save(ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(partner)
                .status(status)
                .auditOn(auditOn)
                .auditDurationInDays(durationInDays == null ? null : new BigDecimal(durationInDays))
                .auditDateReminderRequired(reminderRequired)
                .auditDateReminderSentAt(reminderSentAt)));
    }

    private AuditCase reload(final AuditCase auditCase) {
        return auditCaseRepository.findById(auditCase.getId()).orElseThrow();
    }

    private NotificationCreateNotificationCommandPayload singleEnqueuedPayload() {
        final ArgumentCaptor<NotificationCreateNotificationCommand> captor =
                ArgumentCaptor.forClass(NotificationCreateNotificationCommand.class);
        verify(outbox).sendMessage(captor.capture(), eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
        return captor.getValue().getPayload();
    }

    private void verifyNothingEnqueued() {
        verify(outbox, never()).sendMessage(any(NotificationCreateNotificationCommand.class),
                eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
    }

    private static String formatted(final LocalDate date) {
        return java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy").format(date);
    }

    private static LocalDate today() {
        return AuditBusinessCalendar.today();
    }
}
