package ch.admin.bazg.prezius.audit.application.implementation.uiinfo;

import ch.admin.bazg.prezius.audit.application.ports.common.AuditCaseAuthorizationServiceInput;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.DetermineAvailableAuditCaseActionsUseCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditScheduling;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.CANCEL_AUDIT;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.CLOSE_AUDIT;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.CONFIRM_AUDIT_DATE;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.DELETE_MANUAL_AUDIT_CASE;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.PROPOSE_AUDIT_DATES;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.REQUEST_DOCUMENTS;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.REVIEW_AUDIT_REQUEST;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.SCHEDULE_AUDIT;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.START_AUDIT;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.SUBMIT_AUDIT_DOCUMENTS;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.UPDATE_AUDIT_DATE;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.VIEW_DOCUMENTS;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.AUDIT_ONGOING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.CANCELED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.CLOSED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.PLANNING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.REVIEWING_DOCUMENTS;

@Component
@RequiredArgsConstructor
@TransactionalReadReplica
class DetermineAvailableAuditCaseActionsHandler implements DetermineAvailableAuditCaseActionsUseCase {

    private static final Set<AuditActionKey> ACTIONS_OMITTED_WHEN_UNAVAILABLE = Set.of(
            CONFIRM_AUDIT_DATE,
            DELETE_MANUAL_AUDIT_CASE,
            REVIEW_AUDIT_REQUEST,
            PROPOSE_AUDIT_DATES);

    private final AuditCaseAuthorizationService auditCaseAuthorizationService;

    @Override
    public Output process(final AuditCaseAuthorizationServiceInput input) {
        final AuditCase auditCase = auditCaseAuthorizationService.getAuditCase(input);
        final List<ActionItem> actions = input.authenticatedActorType() == ActorType.EMPLOYEE_EMK
                ? employeeActions(auditCase)
                : businessPartnerActions(auditCase);
        return new Output(withoutUnavailableOmittableActions(actions));
    }

    private List<ActionItem> withoutUnavailableOmittableActions(final List<ActionItem> actions) {
        return actions.stream()
                .filter(action -> action.enabled() || !ACTIONS_OMITTED_WHEN_UNAVAILABLE.contains(action.key()))
                .toList();
    }

    private List<ActionItem> employeeActions(final AuditCase auditCase) {
        return switch (auditCase.getStatus()) {
            case PLANNING -> List.of(
                    action(SCHEDULE_AUDIT, true, false),
                    action(CONFIRM_AUDIT_DATE, auditCase.canConfirmAuditDate(), true),
                    action(DELETE_MANUAL_AUDIT_CASE, auditCase.canDelete(), false),
                    action(CANCEL_AUDIT, auditCase.canCancel(), false));
            case REVIEWING_DOCUMENTS -> List.of(
                    action(SCHEDULE_AUDIT, true, false),
                    action(CONFIRM_AUDIT_DATE, auditCase.canConfirmAuditDate(), true),
                    action(START_AUDIT, auditCase.canStart(), false),
                    action(CANCEL_AUDIT, auditCase.canCancel(), false),
                    action(VIEW_DOCUMENTS, true, false),
                    action(REQUEST_DOCUMENTS, auditCase.canRequestNewDocuments(), false));
            case AUDIT_ONGOING -> List.of(
                    action(UPDATE_AUDIT_DATE, true, false),
                    action(CLOSE_AUDIT, auditCase.canClose(), false),
                    action(CANCEL_AUDIT, auditCase.canCancel(), false),
                    action(VIEW_DOCUMENTS, true, false),
                    action(REQUEST_DOCUMENTS, auditCase.canRequestNewDocuments(), false));
            case CLOSED, CANCELED -> List.of(action(VIEW_DOCUMENTS, true, false));
        };
    }

    private List<ActionItem> businessPartnerActions(final AuditCase auditCase) {
        return switch (auditCase.getStatus()) {
            case PLANNING -> List.of(businessPartnerSchedulingAction(auditCase));
            case REVIEWING_DOCUMENTS -> {
                final ActionItem schedulingAction = businessPartnerSchedulingAction(auditCase);
                // Both are primary actions, the scheduling action has the higher priority
                yield schedulingAction.enabled()
                        ? List.of(schedulingAction, action(VIEW_DOCUMENTS, true, false))
                        : List.of(schedulingAction, submitDocumentsAction(auditCase), action(VIEW_DOCUMENTS, true, false));
            }
            case AUDIT_ONGOING -> List.of(submitDocumentsAction(auditCase), action(VIEW_DOCUMENTS, true, false));
            case CLOSED, CANCELED -> List.of(action(VIEW_DOCUMENTS, true, false));
        };
    }

    private ActionItem submitDocumentsAction(final AuditCase auditCase) {
        return action(SUBMIT_AUDIT_DOCUMENTS, auditCase.canSubmitAuditDocuments(), true);
    }

    private ActionItem businessPartnerSchedulingAction(final AuditCase auditCase) {
        final AuditScheduling scheduling = auditCase.getScheduling();
        if (scheduling == null) {
            return action(REVIEW_AUDIT_REQUEST, false, true);
        }
        return switch (scheduling.getMode()) {
            case BINDING_REQUEST -> action(REVIEW_AUDIT_REQUEST, auditCase.canAcceptAuditDates(), true);
            case DATE_RANGE -> action(PROPOSE_AUDIT_DATES, auditCase.canProposeAuditDates(), true);
        };
    }

    private ActionItem action(final AuditActionKey key, final boolean enabled, final boolean primary) {
        return new ActionItem(key, enabled, primary);
    }
}
