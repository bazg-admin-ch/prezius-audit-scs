package ch.admin.bazg.prezius.audit.adapter.out.kafka.notification;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Locale;

@Getter
@RequiredArgsConstructor
enum AuditSchedulingNotificationLanguage {
    DE(Locale.GERMAN),
    FR(Locale.FRENCH),
    IT(Locale.ITALIAN),
    EN(Locale.ENGLISH);

    private final Locale locale;
}
