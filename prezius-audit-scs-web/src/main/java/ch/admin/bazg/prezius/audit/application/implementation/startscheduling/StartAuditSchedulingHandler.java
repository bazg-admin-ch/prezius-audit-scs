package ch.admin.bazg.prezius.audit.application.implementation.startscheduling;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.StartAuditSchedulingUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.notification.SendAuditSchedulingNotificationPort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetAuditCasePort;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditScheduling;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
class StartAuditSchedulingHandler implements StartAuditSchedulingUseCase {

    private final GetAuditCasePort getAuditCasePort;
    private final SendAuditSchedulingNotificationPort sendAuditSchedulingNotificationPort;

    @Override
    public void process(final Input input) {
        final AuditCase auditCase = getAuditCasePort.getById(input.auditCaseId())
                .orElseThrow(() -> new AuditCaseNotFoundException(input.auditCaseId()));
        final AuditScheduling scheduling = AuditScheduling.builder()
                .mode(input.mode())
                .status(SchedulingStatus.AWAITING_BP_RESPONSE)
                .requestedRangeStartOn(input.requestedRangeStartOn())
                .requestedRangeEndOn(input.requestedRangeEndOn())
                .requestedAuditOn(input.requestedDate())
                .messageToBp(input.messageToBp())
                .build();

        auditCase.startScheduling(scheduling, input.auditDurationInDays());
        sendAuditSchedulingNotificationPort.send(new SendAuditSchedulingNotificationPort.Notification(
                auditCase.getId(),
                auditCase.getBusinessPartner().getId(),
                input.mode(),
                input.requestedRangeStartOn(),
                input.requestedRangeEndOn(),
                input.requestedDate(),
                input.messageToBp()));
    }
}
