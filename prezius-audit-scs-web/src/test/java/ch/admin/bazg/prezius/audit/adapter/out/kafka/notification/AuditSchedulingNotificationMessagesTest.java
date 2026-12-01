package ch.admin.bazg.prezius.audit.adapter.out.kafka.notification;

import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendAuditSchedulingNotificationPort;
import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendAuditDateConfirmationPort;
import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendAuditDateReminderPort;
import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendDocumentsRequestedNotificationPort;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.notification.infrastructure.kafka.event.Message;
import ch.admin.bit.jeap.messaging.avro.security.AvroClassSecurity;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.context.MessageSource;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuditSchedulingNotificationMessagesTest {

    @BeforeAll
    static void installAvroClassWhitelist() {
        AvroClassSecurity.installDefaultIfMissing();
    }

    private static final String NOTIFICATION_LINK =
            "https://audit.example/views/audit-case/11111111-1111-4111-8111-111111111111?source=mail&view=detail";
    private static final String USER_MESSAGE = "<script>alert('audit')</script> & check\r\nSecond line";

    private final AuditSchedulingNotificationMessages notificationMessages =
            new AuditSchedulingNotificationMessages(createMessageSource());

    @Test
    void givenConfirmedMultiDayAudit_whenBuildingMessages_thenIncludesFullPeriodInExactLocalizedTexts() {
        final SendAuditDateConfirmationPort.Confirmation confirmation = new SendAuditDateConfirmationPort.Confirmation(
                UUID.randomUUID(), "bp-1", LocalDate.of(2026, 11, 5), new BigDecimal("2.5"));
        final Map<String, Message> messages = toLanguageMap(
                notificationMessages.buildConfirmationMessages(confirmation, NOTIFICATION_LINK));

        assertExactConfirmationBodies(messages, Map.of(
                "DE", "05.11.2026 bis 07.11.2026",
                "FR", "05.11.2026 à 07.11.2026",
                "IT", "05.11.2026 fino a 07.11.2026",
                "EN", "05.11.2026 to 07.11.2026"));
    }

    @Test
    void givenSingleDayAudit_whenBuildingMessages_thenMatchesExactLocalizedTexts() {
        for (final String duration : List.of("0.5", "1.0")) {
            final SendAuditDateConfirmationPort.Confirmation confirmation = new SendAuditDateConfirmationPort.Confirmation(
                    UUID.randomUUID(), "bp-1", LocalDate.of(2026, 11, 5), new BigDecimal(duration));

            final Map<String, Message> messages = toLanguageMap(
                    notificationMessages.buildConfirmationMessages(confirmation, NOTIFICATION_LINK));

            assertExactConfirmationBodies(messages, Map.of(
                    "DE", "05.11.2026", "FR", "05.11.2026", "IT", "05.11.2026", "EN", "05.11.2026"));
        }
    }

    @Test
    void givenDocumentsRequested_whenBuildingMessages_thenMatchesExactLocalizedTextsInAllLanguages() {
        final SendDocumentsRequestedNotificationPort.DocumentsRequested notification =
                new SendDocumentsRequestedNotificationPort.DocumentsRequested(UUID.randomUUID(), "AUD-<1>&2", "bp-1");
        final String link = "<a href=\"https://audit.example/views/audit-case/11111111-1111-4111-8111-111111111111?source=mail&amp;view=detail\">AUD-&lt;1&gt;&amp;2</a>";

        final Map<String, Message> messages = toLanguageMap(
                notificationMessages.buildDocumentsRequestedMessages(notification, NOTIFICATION_LINK));

        assertThat(messages).containsOnlyKeys("DE", "FR", "IT", "EN");
        assertThat(messages.get("DE").getSubject()).isEqualTo("[Aktion] Dokumente benötigt");
        assertThat(messages.get("DE").getBody()).isEqualTo(
                "<p>Guten Tag</p><p>Für die Bearbeitung ihres Audits AUD-&lt;1&gt;&amp;2 werden Dokumente benötigt. Bitte entnehmen Sie die notwendigen Informationen: %s</p><p>Bundesamt für Zoll und Grenzsicherheit BAZG<br/>Zentralamt für Edelmetallkontrolle</p>".formatted(link));
        assertThat(messages.get("FR").getSubject()).isEqualTo("[Action] Documents à fournir");
        assertThat(messages.get("FR").getBody()).isEqualTo(
                "<p>Bonjour,</p><p>Des documents sont nécessaires pour le traitement de votre audit AUD-&lt;1&gt;&amp;2. Veuillez consulter les informations nécessaires : %s</p><p>Office fédéral de la douane et de la sécurité des frontières OFDF<br/>Bureau central du contrôle des métaux précieux</p>".formatted(link));
        assertThat(messages.get("IT").getSubject()).isEqualTo("[Azione] Documenti da presentare");
        assertThat(messages.get("IT").getBody()).isEqualTo(
                "<p>Buongiorno,</p><p>Per l'elaborazione del vostro audit AUD-&lt;1&gt;&amp;2 sono necessari dei documenti. Vi preghiamo di consultare le informazioni necessarie: %s</p><p>Ufficio federale della dogana e della sicurezza dei confini UDSC<br/>Ufficio centrale di controllo dei metalli preziosi</p>".formatted(link));
        assertThat(messages.get("EN").getSubject()).isEqualTo("[Action] Documents required");
        assertThat(messages.get("EN").getBody()).isEqualTo(
                "<p>Good day,</p><p>Documents are required to process your audit AUD-&lt;1&gt;&amp;2. Please refer to the necessary information: %s</p><p>Federal Office for Customs and Border Security FOCBS<br/>Central office for precious metals control</p>".formatted(link));
    }

    private static void assertExactConfirmationBodies(
            final Map<String, Message> messages, final Map<String, String> datesByLanguage) {
        final String escapedLink = "<a href=\"https://audit.example/views/audit-case/11111111-1111-4111-8111-111111111111?source=mail&amp;view=detail\">"
                + NOTIFICATION_LINK.replace("&", "&amp;") + "</a>";

        assertThat(messages).containsOnlyKeys("DE", "FR", "IT", "EN");
        assertThat(messages.get("DE").getSubject()).isEqualTo("Terminbestätigung Audit");
        assertThat(messages.get("DE").getBody()).isEqualTo(
                "<p>Guten Tag</p><p>gerne bestätigen wir Ihnen den folgenden Termin für das geplante Audit: " + datesByLanguage.get("DE")
                        + "</p><p>Im nächsten Schritt benötigen wir die notwendigen Nachweise, bitte prüfen Sie dazu die notwendigen Angaben in ihrem Geschäftsfall: "
                        + escapedLink + "</p><p>Bundesamt für Zoll und Grenzsicherheit BAZG<br/>Zentralamt für Edelmetallkontrolle</p>");
        assertThat(messages.get("FR").getSubject()).isEqualTo("Confirmation du rendez-vous d'audit");
        assertThat(messages.get("FR").getBody()).isEqualTo(
                "<p>Bonjour,</p><p>Nous avons le plaisir de vous confirmer la date suivante pour l'audit prévu : " + datesByLanguage.get("FR")
                        + "</p><p>Dans la prochaine étape, nous aurons besoin des justificatifs nécessaires. Veuillez consulter les informations requises dans votre dossier : "
                        + escapedLink + "</p><p>Office fédéral de la douane et de la sécurité des frontières OFDF"
                        + "<br/>Bureau central du contrôle des métaux précieux</p>");
        assertThat(messages.get("IT").getSubject()).isEqualTo("Conferma dell'appuntamento di audit");
        assertThat(messages.get("IT").getBody()).isEqualTo(
                "<p>Buongiorno,</p><p>Siamo lieti di confermarvi la seguente data per l'audit previsto: " + datesByLanguage.get("IT")
                        + "</p><p>Nella prossima fase avremo bisogno dei documenti giustificativi necessari. Vi preghiamo di verificare le informazioni richieste nel vostro caso aziendale: "
                        + escapedLink + "</p><p>Ufficio federale della dogana e della sicurezza dei confini UDSC"
                        + "<br/>Ufficio centrale di controllo dei metalli preziosi</p>");
        assertThat(messages.get("EN").getSubject()).isEqualTo("Confirmation audit appointment");
        assertThat(messages.get("EN").getBody()).isEqualTo(
                "<p>Good day,</p><p>We are pleased to confirm the following date for the planned audit: " + datesByLanguage.get("EN")
                        + "</p><p>In the next step, we will require the necessary supporting documents. Please review the required information in your business case: "
                        + escapedLink + "</p><p>Federal Office for Customs and Border Security FOCBS"
                        + "<br/>Central office for precious metals control</p>");
    }

    @Test
    void givenMultiDayAudit_whenBuildingReminder_thenIncludesFullPeriodInExactLocalizedTexts() {
        final SendAuditDateReminderPort.Reminder reminder = new SendAuditDateReminderPort.Reminder(
                UUID.randomUUID(), "bp-1", LocalDate.of(2026, 11, 5), new BigDecimal("2.5"));

        final Map<String, Message> messages = toLanguageMap(
                notificationMessages.buildReminderMessages(reminder, NOTIFICATION_LINK));

        assertExactReminderBodies(messages, Map.of(
                "DE", "05.11.2026 bis 07.11.2026",
                "FR", "05.11.2026 à 07.11.2026",
                "IT", "05.11.2026 fino a 07.11.2026",
                "EN", "05.11.2026 to 07.11.2026"));
    }

    @Test
    void givenSingleDayAudit_whenBuildingReminder_thenIncludesOnlyTheAuditDate() {
        for (final String duration : List.of("0.5", "1.0")) {
            final SendAuditDateReminderPort.Reminder reminder = new SendAuditDateReminderPort.Reminder(
                    UUID.randomUUID(), "bp-1", LocalDate.of(2026, 11, 5), new BigDecimal(duration));

            final Map<String, Message> messages = toLanguageMap(
                    notificationMessages.buildReminderMessages(reminder, NOTIFICATION_LINK));

            assertExactReminderBodies(messages, Map.of(
                    "DE", "05.11.2026", "FR", "05.11.2026", "IT", "05.11.2026", "EN", "05.11.2026"));
        }
    }

    @Test
    void givenMissingAuditDuration_whenBuildingReminder_thenRejectsTheIncompletePeriod() {
        final SendAuditDateReminderPort.Reminder reminder = new SendAuditDateReminderPort.Reminder(
                UUID.randomUUID(), "bp-1", LocalDate.of(2026, 11, 5), null);

        assertThatThrownBy(() -> notificationMessages.buildReminderMessages(reminder, NOTIFICATION_LINK))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit duration must be set before sending a date reminder");
    }

    private static void assertExactReminderBodies(
            final Map<String, Message> messages, final Map<String, String> datesByLanguage) {
        final String escapedLink = "<a href=\"https://audit.example/views/audit-case/11111111-1111-4111-8111-111111111111?source=mail&amp;view=detail\">"
                + NOTIFICATION_LINK.replace("&", "&amp;") + "</a>";

        assertThat(messages).containsOnlyKeys("DE", "FR", "IT", "EN");
        assertThat(messages.get("DE").getSubject()).isEqualTo("Terminerinnerung Audit");
        assertThat(messages.get("DE").getBody()).isEqualTo(
                "<p>Guten Tag</p><p>gerne erinnern wir Sie an den folgenden Termin für das geplante Audit: " + datesByLanguage.get("DE")
                        + "</p><p>Weitere Informationen finden Sie ebenfalls hier: " + escapedLink
                        + "</p><p>Bundesamt für Zoll und Grenzsicherheit BAZG<br/>Zentralamt für Edelmetallkontrolle</p>");
        assertThat(messages.get("FR").getSubject()).isEqualTo("Rappel du rendez-vous d'audit");
        assertThat(messages.get("FR").getBody()).isEqualTo(
                "<p>Bonjour,</p><p>Nous vous rappelons volontiers la date suivante pour l'audit prévu : " + datesByLanguage.get("FR")
                        + "</p><p>Vous trouverez également de plus amples informations ici : " + escapedLink
                        + "</p><p>Office fédéral de la douane et de la sécurité des frontières OFDF"
                        + "<br/>Bureau central du contrôle des métaux précieux</p>");
        assertThat(messages.get("IT").getSubject()).isEqualTo("Promemoria dell'appuntamento di audit");
        assertThat(messages.get("IT").getBody()).isEqualTo(
                "<p>Buongiorno,</p><p>Vi ricordiamo volentieri la seguente data per l'audit previsto: " + datesByLanguage.get("IT")
                        + "</p><p>Ulteriori informazioni sono disponibili anche qui: " + escapedLink
                        + "</p><p>Ufficio federale della dogana e della sicurezza dei confini UDSC"
                        + "<br/>Ufficio centrale di controllo dei metalli preziosi</p>");
        assertThat(messages.get("EN").getSubject()).isEqualTo("Reminder audit appointment");
        assertThat(messages.get("EN").getBody()).isEqualTo(
                "<p>Good day,</p><p>We would like to remind you of the following date for the planned audit: " + datesByLanguage.get("EN")
                        + "</p><p>You can also find further information here: " + escapedLink
                        + "</p><p>Federal Office for Customs and Border Security FOCBS"
                        + "<br/>Central office for precious metals control</p>");
    }

    @Test
    void givenMissingAuditDuration_whenBuildingConfirmation_thenRejectsTheIncompletePeriod() {
        final SendAuditDateConfirmationPort.Confirmation confirmation = new SendAuditDateConfirmationPort.Confirmation(
                UUID.randomUUID(), "bp-1", LocalDate.of(2026, 11, 5), null);

        assertThatThrownBy(() -> notificationMessages.buildConfirmationMessages(confirmation, NOTIFICATION_LINK))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Audit duration must be set before sending a date confirmation");
    }

    @Test
    void givenOneAndHalfDayAuditAcrossYearBoundary_whenBuildingMessages_thenIncludesNextCalendarDay() {
        final SendAuditDateConfirmationPort.Confirmation confirmation = new SendAuditDateConfirmationPort.Confirmation(
                UUID.randomUUID(), "bp-1", LocalDate.of(2026, 12, 31), new BigDecimal("1.5"));

        final List<Message> messages = notificationMessages.buildConfirmationMessages(confirmation, NOTIFICATION_LINK);

        assertThat(messages).allSatisfy(message -> assertThat(message.getBody())
                .contains("31.12.2026", "01.01.2027"));
    }

    @Test
    void givenDateRangeMode_whenBuildingMessages_thenCreatesLocalizedEscapedDateRangeNotifications() {
        final SendAuditSchedulingNotificationPort.Notification notification =
                new SendAuditSchedulingNotificationPort.Notification(
                        UUID.randomUUID(),
                        "bp-1",
                        SchedulingMode.DATE_RANGE,
                        LocalDate.of(2026, 10, 1),
                        LocalDate.of(2026, 10, 14),
                        null,
                        USER_MESSAGE);

        final Map<String, Message> messagesByLanguage =
                toLanguageMap(notificationMessages.buildMessages(notification, NOTIFICATION_LINK));

        assertThat(messagesByLanguage).containsOnlyKeys("DE", "FR", "IT", "EN");
        assertThat(messagesByLanguage.get("DE").getSubject()).isEqualTo("[Aktion] Audit Terminvorschläge senden");
        assertThat(messagesByLanguage.get("FR").getSubject())
                .isEqualTo("[Action] Envoyer les propositions de rendez-vous d'audit");
        assertThat(messagesByLanguage.get("IT").getSubject())
                .isEqualTo("[Azione] Inviare le proposte di appuntamento per l'audit");
        assertThat(messagesByLanguage.get("EN").getSubject()).isEqualTo("[Action] Send audit appointment proposals");

        final Map<String, String> expectedDateRangeActions = Map.of(
                "DE", "Wir bitten Sie uns innerhalb von 14 Tagen drei Terminvorschläge zukommen zu lassen",
                "FR", "Nous vous prions de nous faire parvenir trois propositions de rendez-vous dans un délai de 14 jours",
                "IT", "Vi preghiamo di farci pervenire tre proposte di appuntamento entro 14 giorni",
                "EN", "We kindly ask you to send us three proposed appointment dates within 14 days");
        final Map<String, String> expectedAdditionalInformation = Map.of(
                "DE", "Weitere Informationen:",
                "FR", "Informations complémentaires :",
                "IT", "Ulteriori informazioni:",
                "EN", "Further information:");
        for (final Message message : messagesByLanguage.values()) {
            assertThat(message.getBody()).contains("01.10.2026", "14.10.2026", "14");
            assertThat(message.getBody()).contains(expectedDateRangeActions.get(message.getLanguageCode()));
            assertThat(message.getBody())
                    .contains("href=\"https://audit.example/views/audit-case/11111111-1111-4111-8111-111111111111?source=mail&amp;view=detail\"");
            assertThat(message.getBody()).contains(
                    expectedAdditionalInformation.get(message.getLanguageCode()),
                    "&lt;script&gt;alert(&#39;audit&#39;)&lt;/script&gt; &amp; check<br/>Second line");
        }
    }

    @Test
    void givenBindingRequestMode_whenBuildingMessages_thenIncludesBindingDateAndBusinessPartnerMessageInAllLanguages() {
        final SendAuditSchedulingNotificationPort.Notification notification =
                new SendAuditSchedulingNotificationPort.Notification(
                        UUID.randomUUID(),
                        "bp-1",
                        SchedulingMode.BINDING_REQUEST,
                        null,
                        null,
                        LocalDate.of(2026, 11, 5),
                        USER_MESSAGE);

        final Map<String, Message> messagesByLanguage =
                toLanguageMap(notificationMessages.buildMessages(notification, NOTIFICATION_LINK));

        assertThat(messagesByLanguage).containsOnlyKeys("DE", "FR", "IT", "EN");
        assertThat(messagesByLanguage.get("DE").getSubject()).isEqualTo("[Aktion] Audit Termin bestätigen");
        assertThat(messagesByLanguage.get("FR").getSubject())
                .isEqualTo("[Action] Confirmer le rendez-vous d'audit");
        assertThat(messagesByLanguage.get("IT").getSubject())
                .isEqualTo("[Azione] Confermare l'appuntamento di audit");
        assertThat(messagesByLanguage.get("EN").getSubject()).isEqualTo("[Action] Confirm audit appointment");

        final Map<String, String> expectedBindingRequestActions = Map.of(
                "DE", "Wir bitten Sie, diesen Termin zu bestätigen",
                "FR", "Nous vous prions de bien vouloir confirmer ce rendez-vous",
                "IT", "Vi preghiamo di confermare questo appuntamento",
                "EN", "We kindly ask you to confirm this appointment");
        final Map<String, String> expectedAdditionalInformation = Map.of(
                "DE", "Weitere Informationen:",
                "FR", "Informations complémentaires :",
                "IT", "Ulteriori informazioni:",
                "EN", "Further information:");
        for (final Message message : messagesByLanguage.values()) {
            assertThat(message.getBody()).contains("05.11.2026", "&lt;script&gt;alert(&#39;audit&#39;)&lt;/script&gt;");
            assertThat(message.getBody()).contains(
                    expectedBindingRequestActions.get(message.getLanguageCode()),
                    expectedAdditionalInformation.get(message.getLanguageCode()),
                    "&lt;script&gt;alert(&#39;audit&#39;)&lt;/script&gt; &amp; check<br/>Second line");
        }
    }

    private static MessageSource createMessageSource() {
        final ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("adapter.out.kafka.notification.notifications");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setFallbackToSystemLocale(false);
        return messageSource;
    }

    private static Map<String, Message> toLanguageMap(final List<Message> messages) {
        return messages.stream().collect(Collectors.toMap(Message::getLanguageCode, Function.identity()));
    }
}
