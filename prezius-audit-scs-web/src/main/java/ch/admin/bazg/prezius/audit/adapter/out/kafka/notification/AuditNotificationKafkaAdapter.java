package ch.admin.bazg.prezius.audit.adapter.out.kafka.notification;

import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendAuditDateConfirmationPort;
import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendAuditDateReminderPort;
import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendAuditSchedulingNotificationPort;
import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendDocumentsRequestedNotificationPort;
import ch.admin.bazg.notification.infrastructure.kafka.event.Message;
import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommand;
import ch.admin.bit.jeap.messaging.transactionaloutbox.outbox.TransactionalOutbox;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
class AuditNotificationKafkaAdapter
        implements SendAuditSchedulingNotificationPort, SendAuditDateConfirmationPort, SendAuditDateReminderPort,
        SendDocumentsRequestedNotificationPort {

    private final TransactionalOutbox outbox;
    private final NotificationProperties notificationProperties;
    private final AuditSchedulingNotificationMessages notificationMessages;
    private final AuditSchedulingNotificationAttachments notificationAttachments;

    @Override
    public void send(final Notification notification) {
        final String link = notificationLink(notification.auditCaseId());
        enqueue(notification.businessPartnerId(), link, notificationMessages.buildMessages(notification, link));
    }

    @Override
    public void send(final Confirmation confirmation) {
        final String link = notificationLink(confirmation.auditCaseId());
        enqueue(confirmation.businessPartnerId(), link,
                notificationMessages.buildConfirmationMessages(confirmation, link));
    }

    @Override
    public void send(final Reminder reminder) {
        final String link = notificationLink(reminder.auditCaseId());
        enqueue(reminder.businessPartnerId(), link, notificationMessages.buildReminderMessages(reminder, link));
    }

    @Override
    public void send(final DocumentsRequested documentsRequested) {
        final String link = notificationLink(documentsRequested.auditCaseId());
        enqueue(documentsRequested.businessPartnerId(), link,
                notificationMessages.buildDocumentsRequestedMessages(documentsRequested, link));
    }

    private String notificationLink(final UUID auditCaseId) {
        return UriComponentsBuilder.fromUriString(notificationProperties.auditCaseUrl())
                .pathSegment(auditCaseId.toString())
                .build()
                .toUriString();
    }

    private void enqueue(
            final String businessPartnerId,
            final String notificationLink,
            final List<Message> messages) {
        final NotificationCreateNotificationCommand command = NotificationCreateNotificationCommandBuilder.create()
                .applicationId(notificationProperties.applicationId())
                .businessPartnerProfileGroup(notificationProperties.businessPartnerProfileGroup())
                .businessPartnerId(businessPartnerId)
                .notificationLink(notificationLink)
                .messages(messages)
                .attachments(notificationAttachments.buildAttachments(notificationLink))
                .build();
        outbox.sendMessage(command, NotificationCreateNotificationCommand.TypeRef.DEFAULT_TOPIC);
    }
}
