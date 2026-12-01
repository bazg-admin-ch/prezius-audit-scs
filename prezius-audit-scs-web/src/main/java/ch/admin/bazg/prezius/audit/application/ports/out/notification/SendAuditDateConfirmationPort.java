package ch.admin.bazg.prezius.audit.application.ports.out.notification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public interface SendAuditDateConfirmationPort {

    void send(Confirmation confirmation);

    record Confirmation(UUID auditCaseId, String businessPartnerId, LocalDate auditOn, BigDecimal auditDurationInDays) {
    }
}
