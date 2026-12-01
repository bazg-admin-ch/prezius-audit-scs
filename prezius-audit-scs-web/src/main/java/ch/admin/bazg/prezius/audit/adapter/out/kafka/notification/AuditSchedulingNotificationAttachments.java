package ch.admin.bazg.prezius.audit.adapter.out.kafka.notification;

import ch.admin.bazg.notification.infrastructure.kafka.event.Attachment;
import ch.admin.bazg.notification.infrastructure.kafka.event.Attachments;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
class AuditSchedulingNotificationAttachments {

    private final MessageSource messageSource;

    List<Attachments> buildAttachments(final String notificationLink) {
        final List<Attachment> localizedAttachments =
                List.of(AuditSchedulingNotificationLanguage.values()).stream()
                        .map(language -> Attachment.newBuilder()
                                .setTitle(messageSource.getMessage(
                                        "audit.scheduling.%s.link-title".formatted(language.getLocale().getLanguage()),
                                        null,
                                        language.getLocale()))
                                .setLink(notificationLink)
                                .setLanguageCode(language.name())
                                .build())
                        .toList();
        return List.of(Attachments.newBuilder()
                .setAttachment(localizedAttachments)
                .build());
    }
}
