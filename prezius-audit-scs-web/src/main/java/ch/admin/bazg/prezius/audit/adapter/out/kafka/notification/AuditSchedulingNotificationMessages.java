package ch.admin.bazg.prezius.audit.adapter.out.kafka.notification;

import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendAuditSchedulingNotificationPort;
import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendAuditDateConfirmationPort;
import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendAuditDateReminderPort;
import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendDocumentsRequestedNotificationPort;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.notification.infrastructure.kafka.event.Message;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
@RequiredArgsConstructor
class AuditSchedulingNotificationMessages {

    private static final String MESSAGE_KEY_PREFIX = "audit.scheduling";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final MessageSource messageSource;

    List<Message> buildMessages(
            final SendAuditSchedulingNotificationPort.Notification notification,
            final String notificationLink) {
        return List.of(AuditSchedulingNotificationLanguage.values()).stream()
                .map(language -> buildMessage(notification, notificationLink, language))
                .toList();
    }

    List<Message> buildConfirmationMessages(
            final SendAuditDateConfirmationPort.Confirmation confirmation,
            final String notificationLink) {
        return buildDateMessages(
                "confirmation",
                confirmation.auditOn(),
                confirmation.auditDurationInDays(),
                notificationLink,
                "Audit duration must be set before sending a date confirmation");
    }

    List<Message> buildReminderMessages(
            final SendAuditDateReminderPort.Reminder reminder,
            final String notificationLink) {
        return buildDateMessages(
                "reminder",
                reminder.auditOn(),
                reminder.auditDurationInDays(),
                notificationLink,
                "Audit duration must be set before sending a date reminder");
    }

    private List<Message> buildDateMessages(
            final String messageType,
            final LocalDate auditOn,
            final BigDecimal auditDurationInDays,
            final String notificationLink,
            final String missingDurationMessage) {
        if (auditDurationInDays == null || auditDurationInDays.signum() <= 0) {
            throw new IllegalStateException(missingDurationMessage);
        }
        final int calendarDays = auditDurationInDays.setScale(0, RoundingMode.CEILING).intValueExact();
        final String startDate = DATE_FORMAT.format(auditOn);
        final String endDate = DATE_FORMAT.format(auditOn.plusDays(calendarDays - 1));
        return List.of(AuditSchedulingNotificationLanguage.values()).stream()
                .map(language -> {
                    final String languageKeyPrefix = "%s.%s".formatted(
                            MESSAGE_KEY_PREFIX, language.getLocale().getLanguage());
                    final String keyPrefix = "%s.%s".formatted(languageKeyPrefix, messageType);
                    final String auditDate = calendarDays == 1
                            ? startDate
                            : message("%s.confirmation.range".formatted(languageKeyPrefix), language)
                                    .formatted(startDate, endDate);
                    final String link = "<a href=\"%s\">%s</a>".formatted(
                            HtmlUtils.htmlEscape(notificationLink),
                            HtmlUtils.htmlEscape(notificationLink));
                    return Message.newBuilder()
                            .setSubject(message("%s.subject".formatted(keyPrefix), language))
                            .setBody(message("%s.body".formatted(keyPrefix), language)
                                    .formatted(auditDate, link))
                            .setLanguageCode(language.name())
                            .build();
                })
                .toList();
    }

    List<Message> buildDocumentsRequestedMessages(
            final SendDocumentsRequestedNotificationPort.DocumentsRequested notification,
            final String notificationLink) {
        return List.of(AuditSchedulingNotificationLanguage.values()).stream()
                .map(language -> {
                    final String keyPrefix = "%s.%s.documents-requested".formatted(
                            MESSAGE_KEY_PREFIX, language.getLocale().getLanguage());
                    final String link = "<a href=\"%s\">%s</a>".formatted(
                            HtmlUtils.htmlEscape(notificationLink),
                            HtmlUtils.htmlEscape(notification.auditCaseBusinessId()));
                    return Message.newBuilder()
                            .setSubject(message("%s.subject".formatted(keyPrefix), language))
                            .setBody(message("%s.body".formatted(keyPrefix), language)
                                    .formatted(HtmlUtils.htmlEscape(notification.auditCaseBusinessId()), link))
                            .setLanguageCode(language.name())
                            .build();
                })
                .toList();
    }

    private Message buildMessage(
            final SendAuditSchedulingNotificationPort.Notification notification,
            final String notificationLink,
            final AuditSchedulingNotificationLanguage language) {
        final String modeKey = notification.mode() == SchedulingMode.DATE_RANGE ? "date-range" : "binding-request";
        final String keyPrefix = "%s.%s".formatted(MESSAGE_KEY_PREFIX, language.getLocale().getLanguage());
        final String subject = message("%s.%s.subject".formatted(keyPrefix, modeKey), language);
        final String greeting = message("%s.greeting".formatted(keyPrefix), language);
        final String introduction = message("%s.introduction".formatted(keyPrefix), language);
        final String details = notification.mode() == SchedulingMode.DATE_RANGE
                ? message("%s.date-range.details".formatted(keyPrefix), language)
                        .formatted(
                                DATE_FORMAT.format(notification.requestedRangeStartOn()),
                                DATE_FORMAT.format(notification.requestedRangeEndOn()))
                : message("%s.binding-request.details".formatted(keyPrefix), language)
                        .formatted(DATE_FORMAT.format(notification.requestedDate()));
        final String linkTitle = message("%s.link-title".formatted(keyPrefix), language);
        final String link = "<a href=\"%s\">%s</a>".formatted(
                HtmlUtils.htmlEscape(notificationLink),
                HtmlUtils.htmlEscape(linkTitle));
        final String action = message("%s.%s.action".formatted(keyPrefix, modeKey), language).formatted(link);
        final StringBuilder body = new StringBuilder();
        appendParagraph(body, greeting);
        appendParagraph(body, introduction);
        appendParagraph(body, details);
        appendParagraph(body, action);
        final String additionalInformation =
                message("%s.additional-information".formatted(keyPrefix), language)
                        .formatted(escapeUserMessage(notification.messageToBp()));
        appendParagraph(body, additionalInformation);
        appendParagraph(
                body,
                "%s<br/>%s".formatted(
                        message("%s.signature".formatted(keyPrefix), language),
                        message("%s.signature-office".formatted(keyPrefix), language)));
        return Message.newBuilder()
                .setSubject(subject)
                .setBody(body.toString())
                .setLanguageCode(language.name())
                .build();
    }

    private String message(final String key, final AuditSchedulingNotificationLanguage language) {
        return messageSource.getMessage(key, null, language.getLocale());
    }

    private static void appendParagraph(final StringBuilder body, final String content) {
        body.append("<p>").append(content).append("</p>");
    }

    private static String escapeUserMessage(final String message) {
        return HtmlUtils.htmlEscape(message)
                .replace("\r\n", "<br/>")
                .replace("\n", "<br/>")
                .replace("\r", "<br/>");
    }
}
