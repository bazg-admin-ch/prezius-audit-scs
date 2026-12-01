package ch.admin.bazg.prezius.audit.application.implementation.searchauditcases;

import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReview;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditScheduling;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOverviewAction;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
class DetermineOpenAuditCaseActionsService {

    List<OpenAction> determine(final AuditCase auditCase, final ActorType actorType) {
        final List<OpenAction> actions = new ArrayList<>(determineSchedulingActions(auditCase, actorType));
        actions.addAll(determineDocumentActions(auditCase, actorType));
        return actions;
    }

    private List<OpenAction> determineDocumentActions(final AuditCase auditCase, final ActorType actorType) {
        final AuditDocumentReview documentReview = auditCase.getDocumentReview();
        if (documentReview == null
                || (auditCase.getStatus() != AuditStatus.REVIEWING_DOCUMENTS
                && auditCase.getStatus() != AuditStatus.AUDIT_ONGOING)) {
            return List.of();
        }
        if (actorType == ActorType.BUSINESS_PARTNER
                && documentReview.getStatus() == DocumentReviewStatus.DOCUMENTS_REQUIRED) {
            return List.of(new OpenAction(AuditOverviewAction.UPLOAD_DOCUMENTS, ActorType.BUSINESS_PARTNER));
        }
        if (actorType == ActorType.EMPLOYEE_EMK
                && documentReview.getStatus() == DocumentReviewStatus.DOCUMENTS_SUBMITTED) {
            return List.of(new OpenAction(AuditOverviewAction.REVIEW_DOCUMENTS, ActorType.EMPLOYEE_EMK));
        }
        return List.of();
    }

    private List<OpenAction> determineSchedulingActions(final AuditCase auditCase, final ActorType actorType) {
        if (auditCase.getStatus() != AuditStatus.PLANNING
                && auditCase.getStatus() != AuditStatus.REVIEWING_DOCUMENTS) {
            return List.of();
        }
        if (auditCase.getAuditOn() != null) {
            return List.of();
        }

        final AuditScheduling scheduling = auditCase.getScheduling();
        if (actorType == ActorType.EMPLOYEE_EMK) {
            if (scheduling == null) {
                return List.of(new OpenAction(AuditOverviewAction.SCHEDULE_AUDIT, ActorType.EMPLOYEE_EMK));
            }
            if (scheduling.getStatus() == SchedulingStatus.AWAITING_EMK_CONFIRMATION) {
                return List.of(new OpenAction(AuditOverviewAction.CONFIRM_PROPOSED_DATES, ActorType.EMPLOYEE_EMK));
            }
        }
        if (actorType == ActorType.BUSINESS_PARTNER
                && scheduling != null
                && scheduling.getStatus() == SchedulingStatus.AWAITING_BP_RESPONSE) {
            return List.of(new OpenAction(AuditOverviewAction.RESPOND_TO_DATE_REQUEST, ActorType.BUSINESS_PARTNER));
        }
        return List.of();
    }

    record OpenAction(
            AuditOverviewAction key,
            ActorType responsibleActor
    ) {
    }
}
