package ch.admin.bazg.prezius.audit.domain.domainservice;

import ch.admin.bazg.prezius.audit.domain.exception.AuditStatusTransitionNotAllowedException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.AUDIT_ONGOING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.CANCELED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.CLOSED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.PLANNING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.REVIEWING_DOCUMENTS;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class AuditStatusTransitionService {

    private static final Map<AuditStatus, List<AuditStatus>> ALLOWED_TRANSITIONS = Map.of(
            PLANNING, List.of(REVIEWING_DOCUMENTS, CANCELED),
            REVIEWING_DOCUMENTS, List.of(AUDIT_ONGOING, CANCELED),
            AUDIT_ONGOING, List.of(CLOSED, CANCELED)
    );

    public static void transitionTo(final AuditCase auditCase, final AuditStatus targetStatus) {
        ensureTransitionAllowed(auditCase.getStatus(), targetStatus);
        if (auditCase.getStatus() != targetStatus) {
            ensureGuardsFulfilled(auditCase, targetStatus);
        }
        auditCase.changeStatus(targetStatus);
    }

    public static void ensureTransitionAllowed(final AuditStatus currentStatus, final AuditStatus targetStatus) {
        if (currentStatus != null && currentStatus == targetStatus) {
            return;
        }
        final boolean allowed = Optional.ofNullable(ALLOWED_TRANSITIONS.get(currentStatus))
                .map(allowedTargetStatusList -> allowedTargetStatusList.contains(targetStatus))
                .orElse(false);
        if (!allowed) {
            throw new AuditStatusTransitionNotAllowedException(currentStatus, targetStatus);
        }
    }

    private static void ensureGuardsFulfilled(final AuditCase auditCase, final AuditStatus targetStatus) {
        switch (targetStatus) {
            case REVIEWING_DOCUMENTS -> ensureAuditOnIsSetAndNotInThePast(auditCase, REVIEWING_DOCUMENTS);
            case AUDIT_ONGOING -> {
                ensureCanStart(auditCase);
                ensureAuditOnIsSetAndNotInThePast(auditCase, AUDIT_ONGOING);
            }
            case CLOSED -> ensureCanClose(auditCase);
            default -> {
                // no additional guard condition in scope yet
            }
        }
    }

    private static void ensureCanStart(final AuditCase auditCase) {
        if (!auditCase.canStart()) {
            throw new AuditStatusTransitionNotAllowedException(auditCase.getStatus(), AUDIT_ONGOING, "canStart() is false");
        }
    }

    private static void ensureCanClose(final AuditCase auditCase) {
        if (!auditCase.canClose()) {
            throw new AuditStatusTransitionNotAllowedException(auditCase.getStatus(), CLOSED, "canClose() is false");
        }
    }

    private static void ensureAuditOnIsSetAndNotInThePast(final AuditCase auditCase, final AuditStatus auditStatus) {
        final LocalDate auditOn = auditCase.getAuditOn();
        if (auditOn == null || auditOn.isBefore(LocalDate.now())) {
            throw new AuditStatusTransitionNotAllowedException(auditCase.getStatus(), auditStatus, "auditOn must be set and not in the past");
        }
    }
}
