package ch.admin.bazg.prezius.audit.adapter.out.kafka.notification;

import ch.admin.bazg.notification.infrastructure.kafka.event.Attachments;
import ch.admin.bazg.notification.infrastructure.kafka.event.Message;
import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommand;
import ch.admin.bazg.notification.infrastructure.kafka.event.NotificationCreateNotificationCommandPayload;
import ch.admin.bazg.notification.infrastructure.kafka.event.Target;
import ch.admin.bit.jeap.command.avro.AvroCommandBuilder;
import ch.admin.bit.jeap.messaging.avro.AvroMessageBuilderException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

class NotificationCreateNotificationCommandBuilder
        extends AvroCommandBuilder<
                NotificationCreateNotificationCommandBuilder,
                NotificationCreateNotificationCommand> {

    private static final String SYSTEM_NAME = "PREZIUS";
    private static final String SERVICE_NAME = "prezius-audit-scs";
    private static final String NOTIFICATION_TYPE = "f33d3ebd-2c86-4850-9e72-55f6f15049b8";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private Integer applicationId;
    private String businessPartnerProfileGroup;
    private String businessPartnerId;
    private String notificationLink;
    private List<Message> messages;
    private List<Attachments> attachments;

    private NotificationCreateNotificationCommandBuilder() {
        super(NotificationCreateNotificationCommand::new);
    }

    static NotificationCreateNotificationCommandBuilder create() {
        return new NotificationCreateNotificationCommandBuilder();
    }

    @Override
    protected String getServiceName() {
        return SERVICE_NAME;
    }

    @Override
    protected String getSystemName() {
        return SYSTEM_NAME;
    }

    @Override
    protected NotificationCreateNotificationCommandBuilder self() {
        return this;
    }

    NotificationCreateNotificationCommandBuilder applicationId(final Integer applicationId) {
        this.applicationId = applicationId;
        return this;
    }

    NotificationCreateNotificationCommandBuilder businessPartnerProfileGroup(final String businessPartnerProfileGroup) {
        this.businessPartnerProfileGroup = businessPartnerProfileGroup;
        return this;
    }

    NotificationCreateNotificationCommandBuilder businessPartnerId(final String businessPartnerId) {
        this.businessPartnerId = businessPartnerId;
        return this;
    }

    NotificationCreateNotificationCommandBuilder notificationLink(final String notificationLink) {
        this.notificationLink = notificationLink;
        return this;
    }

    NotificationCreateNotificationCommandBuilder messages(final List<Message> messages) {
        this.messages = messages;
        return this;
    }

    NotificationCreateNotificationCommandBuilder attachments(final List<Attachments> attachments) {
        this.attachments = attachments;
        return this;
    }

    @Override
    public NotificationCreateNotificationCommand build() {
        validateRequiredFields();
        idempotenceId(UUID.randomUUID().toString());

        final NotificationCreateNotificationCommandPayload payload =
                NotificationCreateNotificationCommandPayload.newBuilder()
                        .setNotificationTypeUUID(NOTIFICATION_TYPE)
                        .setApplicationID(applicationId)
                        .setValidTo(LocalDate.now().plusYears(1).format(DATE_FORMAT))
                        .setValidFrom(LocalDate.now().format(DATE_FORMAT))
                        .setMessages(messages)
                        .setTarget(buildTarget())
                        .setAttachments(attachments)
                        .build();
        setPayload(payload);
        return super.build();
    }

    private void validateRequiredFields() {
        if (applicationId == null) {
            throw AvroMessageBuilderException.propertyNull("NotificationCreateNotificationCommandBuilder.applicationId");
        }
        if (businessPartnerProfileGroup == null || businessPartnerProfileGroup.isBlank()) {
            throw AvroMessageBuilderException.propertyNull(
                    "NotificationCreateNotificationCommandBuilder.businessPartnerProfileGroup");
        }
        if (businessPartnerId == null || businessPartnerId.isBlank()) {
            throw AvroMessageBuilderException.propertyNull("NotificationCreateNotificationCommandBuilder.businessPartnerId");
        }
        if (notificationLink == null || notificationLink.isBlank()) {
            throw AvroMessageBuilderException.propertyNull("NotificationCreateNotificationCommandBuilder.notificationLink");
        }
        if (messages == null || messages.size() != AuditSchedulingNotificationLanguage.values().length) {
            throw AvroMessageBuilderException.propertyNull("NotificationCreateNotificationCommandBuilder.messages");
        }
        if (attachments == null || attachments.isEmpty()) {
            throw AvroMessageBuilderException.propertyNull("NotificationCreateNotificationCommandBuilder.attachments");
        }
    }

    private Target buildTarget() {
        return Target.newBuilder()
                .setBusinessPartnerForeignIDs(List.of(businessPartnerId))
                .setProfileGroupForeignIDs(List.of(businessPartnerProfileGroup))
                .build();
    }
}
