package ch.admin.bazg.prezius.audit.adapter.out.kafka.notification;

import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendAuditSchedulingNotificationPort;
import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendAuditDateConfirmationPort;
import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendAuditDateReminderPort;
import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendDocumentsRequestedNotificationPort;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.notification.infrastructure.kafka.event.Attachment;
import ch.admin.bazg.notification.infrastructure.kafka.event.Message;
import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommand;
import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommandPayload;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.env.MockEnvironment;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AuditNotificationKafkaAdapterTest {

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    private static final String BUSINESS_PARTNER_ID = "bp-1";
    private static final UUID AUDIT_CASE_ID = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final String LOCAL_AUDIT_CASE_URL = "http://localhost:4265/prezius-audit/views/audit-case";
    private static final String REF_AUDIT_ROOT_URL = "https://ref-prezius.example.com/prezius-audit";

    @Test
    void givenDateRangeNotification_whenSending_thenBuildsAndEnqueuesCommandForTheExistingTopic() throws IOException {
        final NotificationCreateNotificationCommandPayload payload = sendDateRangeNotification(Map.of());

        assertThat(payload.getApplicationID()).isEqualTo(81);
        assertThat(payload.getTarget().getBusinessPartnerForeignIDs()).containsExactly(BUSINESS_PARTNER_ID);
        assertThat(payload.getTarget().getProfileGroupForeignIDs()).containsExactly("ZKH16");
        assertThat(payload.getMessages()).hasSize(4);
        assertThat(payload.getAttachments()).hasSize(1);
        final List<Attachment> attachments = payload.getAttachments().getFirst().getAttachment();
        assertThat(attachments).hasSize(4);
        assertThat(attachments)
                .extracting(Attachment::getLanguageCode)
                .containsExactly("DE", "FR", "IT", "EN");
        assertThat(attachments)
                .extracting(Attachment::getTitle)
                .containsExactly("Audit öffnen", "Ouvrir l'audit", "Aprire l'audit", "Open audit");
        assertNotificationAndAttachmentLinks(payload, LOCAL_AUDIT_CASE_URL);
    }

    @Test
    void givenExternalAuditServiceRoot_whenSending_thenUsesItForNotificationAndAttachmentLinks() throws IOException {
        final NotificationCreateNotificationCommandPayload payload =
                sendDateRangeNotification(Map.of("prezius-urls.audit-service-root-url", REF_AUDIT_ROOT_URL));

        assertNotificationAndAttachmentLinks(payload, "%s/views/audit-case".formatted(REF_AUDIT_ROOT_URL));
    }

    @Test
    void givenConfirmedDate_whenSending_thenReusesTargetAttachmentsAndDeepLink() throws IOException {
        final TransactionalOutbox outbox = mock(TransactionalOutbox.class);
        final ResourceBundleMessageSource messageSource = createMessageSource();
        final AuditNotificationKafkaAdapter adapter = new AuditNotificationKafkaAdapter(
                outbox, loadNotificationProperties(Map.of()),
                new AuditSchedulingNotificationMessages(messageSource),
                new AuditSchedulingNotificationAttachments(messageSource));

        adapter.send(new SendAuditDateConfirmationPort.Confirmation(
                AUDIT_CASE_ID, BUSINESS_PARTNER_ID, LocalDate.of(2026, 11, 5), new BigDecimal("2.5")));

        final ArgumentCaptor<NotificationCreateNotificationCommand> commandCaptor =
                ArgumentCaptor.forClass(NotificationCreateNotificationCommand.class);
        verify(outbox).sendMessage(commandCaptor.capture(), eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
        final NotificationCreateNotificationCommandPayload payload = commandCaptor.getValue().getPayload();
        assertThat(payload.getTarget().getBusinessPartnerForeignIDs()).containsExactly(BUSINESS_PARTNER_ID);
        assertThat(payload.getTarget().getProfileGroupForeignIDs()).containsExactly("ZKH16");
        assertThat(payload.getMessages()).hasSize(4);
        assertThat(payload.getMessages())
                .allSatisfy(message -> assertThat(message.getBody()).contains("05.11.2026", "07.11.2026"));
        assertThat(payload.getAttachments()).hasSize(1);
        assertNotificationAndAttachmentLinks(payload, LOCAL_AUDIT_CASE_URL);
    }

    @Test
    void givenReminder_whenSending_thenEnqueuesReminderWithSameTargetAttachmentsAndDeepLink() throws IOException {
        final TransactionalOutbox outbox = mock(TransactionalOutbox.class);
        final ResourceBundleMessageSource messageSource = createMessageSource();
        final AuditNotificationKafkaAdapter adapter = new AuditNotificationKafkaAdapter(
                outbox, loadNotificationProperties(Map.of()),
                new AuditSchedulingNotificationMessages(messageSource),
                new AuditSchedulingNotificationAttachments(messageSource));

        adapter.send(new SendAuditDateReminderPort.Reminder(
                AUDIT_CASE_ID, BUSINESS_PARTNER_ID, LocalDate.of(2026, 11, 5), new BigDecimal("2.5")));

        final ArgumentCaptor<NotificationCreateNotificationCommand> commandCaptor =
                ArgumentCaptor.forClass(NotificationCreateNotificationCommand.class);
        verify(outbox).sendMessage(commandCaptor.capture(), eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
        final NotificationCreateNotificationCommandPayload payload = commandCaptor.getValue().getPayload();
        assertThat(payload.getApplicationID()).isEqualTo(81);
        assertThat(payload.getTarget().getBusinessPartnerForeignIDs()).containsExactly(BUSINESS_PARTNER_ID);
        assertThat(payload.getTarget().getProfileGroupForeignIDs()).containsExactly("ZKH16");
        assertThat(payload.getMessages()).extracting(Message::getSubject)
                .containsExactly("Terminerinnerung Audit", "Rappel du rendez-vous d'audit",
                        "Promemoria dell'appuntamento di audit", "Reminder audit appointment");
        assertThat(payload.getMessages())
                .allSatisfy(message -> assertThat(message.getBody()).contains("05.11.2026", "07.11.2026"));
        assertThat(payload.getAttachments()).hasSize(1);
        assertNotificationAndAttachmentLinks(payload, LOCAL_AUDIT_CASE_URL);
    }

    @Test
    void givenDocumentsRequested_whenSending_thenEnqueuesLocalizedMessagesWithDeepLinkForBusinessPartner() throws IOException {
        final TransactionalOutbox outbox = mock(TransactionalOutbox.class);
        final ResourceBundleMessageSource messageSource = createMessageSource();
        final AuditNotificationKafkaAdapter adapter = new AuditNotificationKafkaAdapter(
                outbox, loadNotificationProperties(Map.of()),
                new AuditSchedulingNotificationMessages(messageSource),
                new AuditSchedulingNotificationAttachments(messageSource));

        adapter.send(new SendDocumentsRequestedNotificationPort.DocumentsRequested(
                AUDIT_CASE_ID, "AUD-2026-0001", BUSINESS_PARTNER_ID));

        final ArgumentCaptor<NotificationCreateNotificationCommand> commandCaptor =
                ArgumentCaptor.forClass(NotificationCreateNotificationCommand.class);
        verify(outbox).sendMessage(commandCaptor.capture(), eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
        final NotificationCreateNotificationCommandPayload payload = commandCaptor.getValue().getPayload();
        assertThat(payload.getApplicationID()).isEqualTo(81);
        assertThat(payload.getTarget().getBusinessPartnerForeignIDs()).containsExactly(BUSINESS_PARTNER_ID);
        assertThat(payload.getTarget().getProfileGroupForeignIDs()).containsExactly("ZKH16");
        assertThat(payload.getMessages()).extracting(Message::getLanguageCode)
                .containsExactly("DE", "FR", "IT", "EN");
        assertThat(payload.getMessages())
                .allSatisfy(message -> assertThat(message.getBody()).contains("AUD-2026-0001"));
        assertThat(payload.getAttachments()).hasSize(1);
        assertNotificationAndAttachmentLinks(payload, LOCAL_AUDIT_CASE_URL);
    }

    private static NotificationCreateNotificationCommandPayload sendDateRangeNotification(
            final Map<String, Object> propertyOverrides) throws IOException {
        final TransactionalOutbox outbox = mock(TransactionalOutbox.class);
        final ResourceBundleMessageSource messageSource = createMessageSource();
        final AuditNotificationKafkaAdapter adapter = new AuditNotificationKafkaAdapter(
                outbox,
                loadNotificationProperties(propertyOverrides),
                new AuditSchedulingNotificationMessages(messageSource),
                new AuditSchedulingNotificationAttachments(messageSource));
        final SendAuditSchedulingNotificationPort.Notification notification =
                new SendAuditSchedulingNotificationPort.Notification(
                        AUDIT_CASE_ID,
                        BUSINESS_PARTNER_ID,
                        SchedulingMode.DATE_RANGE,
                        LocalDate.of(2026, 10, 1),
                        LocalDate.of(2026, 10, 14),
                        null,
                        "Please propose three dates.");

        adapter.send(notification);

        final ArgumentCaptor<NotificationCreateNotificationCommand> commandCaptor =
                ArgumentCaptor.forClass(NotificationCreateNotificationCommand.class);
        verify(outbox).sendMessage(commandCaptor.capture(), eq(NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC));
        return commandCaptor.getValue().getPayload();
    }

    private static NotificationProperties loadNotificationProperties(final Map<String, Object> overrides)
            throws IOException {
        final MockEnvironment environment = new MockEnvironment();
        new YamlPropertySourceLoader()
                .load("application", new ClassPathResource("application.yml"))
                .forEach(environment.getPropertySources()::addLast);
        new YamlPropertySourceLoader()
                .load("application-test", new ClassPathResource("application-test.yml"))
                .forEach(environment.getPropertySources()::addFirst);
        if (!overrides.isEmpty()) {
            environment.getPropertySources().addFirst(new MapPropertySource("test-overrides", overrides));
        }
        return new NotificationProperties(
                environment.getRequiredProperty("adapter.notification.application-id", Integer.class),
                environment.getRequiredProperty("adapter.notification.business-partner-profile-group"),
                environment.getRequiredProperty("adapter.notification.audit-case-url"));
    }

    private static void assertNotificationAndAttachmentLinks(
            final NotificationCreateNotificationCommandPayload payload,
            final String auditCaseUrl) {
        final String expectedLink = "%s/%s".formatted(auditCaseUrl, AUDIT_CASE_ID);
        assertThat(payload.getMessages())
                .allSatisfy(message -> assertThat(message.getBody()).contains("href=\"%s\"".formatted(expectedLink)));
        assertThat(payload.getAttachments().getFirst().getAttachment())
                .allSatisfy(attachment -> assertThat(attachment.getLink()).isEqualTo(expectedLink));
    }

    private static ResourceBundleMessageSource createMessageSource() {
        final ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("adapter.out.kafka.notification.notifications");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setFallbackToSystemLocale(false);
        return messageSource;
    }
}
