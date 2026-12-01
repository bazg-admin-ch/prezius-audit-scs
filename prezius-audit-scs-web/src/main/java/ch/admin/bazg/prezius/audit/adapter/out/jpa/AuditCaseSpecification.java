package ch.admin.bazg.prezius.audit.adapter.out.jpa;

import ch.admin.bazg.prezius.audit.application.ports.out.persistence.SearchAuditCasesPort;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReview;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditScheduling;
import ch.admin.bazg.prezius.audit.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOverviewAction;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import ch.admin.bazg.prezius.common.domain.register.RegistrationDetailType;
import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import java.time.LocalDate;
import java.util.List;

final class AuditCaseSpecification {

    private AuditCaseSpecification() {
    }

    static Specification<AuditCase> forInput(final SearchAuditCasesPort.Input input) {
        return (root, query, criteriaBuilder) -> {
            Predicate predicate = criteriaBuilder.conjunction();
            if (input.businessPartnerId() != null && !input.businessPartnerId().isBlank()) {
                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.equal(
                                root.get("businessPartner").get("id"),
                                input.businessPartnerId()));
            }
            if (input.statuses() != null && !input.statuses().isEmpty()) {
                predicate = criteriaBuilder.and(predicate, root.get("status").in(input.statuses()));
            }
            if (input.businessId() != null && !input.businessId().isBlank()) {
                predicate = criteriaBuilder.and(
                        predicate,
                        criteriaBuilder.equal(root.get("businessId"), input.businessId()));
            }
            if (input.legalBases() != null && !input.legalBases().isEmpty()) {
                predicate = criteriaBuilder.and(predicate, root.get("legalBasis").in(input.legalBases()));
            }
            if (input.auditOrigins() != null && !input.auditOrigins().isEmpty()) {
                predicate = criteriaBuilder.and(
                        predicate,
                        input.auditOrigins().stream()
                                .map(origin -> auditOriginPredicate(root, criteriaBuilder, origin))
                                .reduce(criteriaBuilder::or)
                                .orElseGet(criteriaBuilder::disjunction));
            }
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                query.orderBy(buildOrders(root, query, criteriaBuilder, input));
            }
            return predicate;
        };
    }

    private static Predicate auditOriginPredicate(
            final Root<AuditCase> root,
            final CriteriaBuilder criteriaBuilder,
            final SearchAuditCasesPort.AuditOriginFilter filter) {
        Predicate predicate = criteriaBuilder.equal(root.get("origin"), filter.origin());
        if (filter.origin() == AuditOrigin.APPLICATION) {
            final Root<ApplicationAuditCase> applicationRoot = criteriaBuilder.treat(root, ApplicationAuditCase.class);
            predicate = criteriaBuilder.and(
                    predicate,
                    criteriaBuilder.equal(
                            applicationRoot.get("applicationType"),
                            ApplicationType.valueOf(filter.applicationType())),
                    criteriaBuilder.equal(
                            applicationRoot.get("registrationDetailType"),
                            RegistrationDetailType.fromName(filter.registrationDetailType())));
        }
        return predicate;
    }

    private static List<Order> buildOrders(
            final Root<AuditCase> root,
            final CriteriaQuery<?> query,
            final CriteriaBuilder criteriaBuilder,
            final SearchAuditCasesPort.Input input) {
        final String sortColumn = input.sortColumn() == null ? "auditOn" : input.sortColumn();
        final Expression<?> expression = switch (sortColumn) {
            case "businessId" -> root.get("businessId");
            case "status" -> root.get("status");
            case "businessPartnerName" -> root.get("businessPartner").get("name");
            case "lastAuditCase" -> lastAuditOnExpression(root, query, criteriaBuilder);
            case "auditOn" -> root.get("auditOn");
            case "auditOrigin" -> root.get("origin");
            case "legalBasis" -> root.get("legalBasis");
            case "openActions" -> openActionsExpression(root, criteriaBuilder, input.actorType());
            default -> throw new IllegalArgumentException("Unsupported audit case sort column: " + sortColumn);
        };
        final Order nullOrder = criteriaBuilder.asc(
                criteriaBuilder.selectCase()
                        .when(criteriaBuilder.isNull(expression), 1)
                        .otherwise(0));
        final Order valueOrder = input.sortAscending()
                ? criteriaBuilder.asc(expression)
                : criteriaBuilder.desc(expression);
        final Order stableOrder = criteriaBuilder.asc(root.get("businessId"));
        return List.of(nullOrder, valueOrder, stableOrder);
    }

    private static Expression<LocalDate> lastAuditOnExpression(
            final Root<AuditCase> root,
            final CriteriaQuery<?> query,
            final CriteriaBuilder criteriaBuilder) {
        final var subquery = query.subquery(LocalDate.class);
        final Root<AuditCase> completedAudit = subquery.from(AuditCase.class);
        subquery.select(criteriaBuilder.greatest(completedAudit.<LocalDate>get("auditOn")));
        subquery.where(
                criteriaBuilder.equal(
                        completedAudit.get("businessPartner").get("id"),
                        root.get("businessPartner").get("id")),
                criteriaBuilder.equal(completedAudit.get("status"), AuditStatus.CLOSED),
                criteriaBuilder.isNotNull(completedAudit.get("auditOn")),
                criteriaBuilder.notEqual(completedAudit.get("id"), root.get("id")),
                criteriaBuilder.or(
                        criteriaBuilder.isNull(root.get("auditOn")),
                        criteriaBuilder.lessThan(
                                completedAudit.<LocalDate>get("auditOn"),
                                root.<LocalDate>get("auditOn"))));
        return subquery;
    }

    private static Expression<Integer> openActionsExpression(
            final Root<AuditCase> root,
            final CriteriaBuilder criteriaBuilder,
            final ActorType actorType) {
        if (actorType != ActorType.EMPLOYEE_EMK && actorType != ActorType.BUSINESS_PARTNER) {
            throw new IllegalArgumentException("Actor type is required for open action sorting");
        }

        final Predicate actionableCase = criteriaBuilder.and(
                root.get("status").in(AuditStatus.PLANNING, AuditStatus.REVIEWING_DOCUMENTS),
                criteriaBuilder.isNull(root.get("auditOn")));
        final Expression<SchedulingStatus> schedulingStatus = root
                .<AuditScheduling>get("scheduling")
                .<SchedulingStatus>get("status");
        final Predicate documentReviewPhase = root.get("status")
                .in(AuditStatus.REVIEWING_DOCUMENTS, AuditStatus.AUDIT_ONGOING);
        final Expression<DocumentReviewStatus> documentReviewStatus = root
                .<AuditDocumentReview>get("documentReview")
                .<DocumentReviewStatus>get("status");
        final CriteriaBuilder.Case<Integer> actionRank = criteriaBuilder.<Integer>selectCase();
        if (actorType == ActorType.EMPLOYEE_EMK) {
            actionRank.when(
                    criteriaBuilder.and(actionableCase, criteriaBuilder.isNull(schedulingStatus)),
                    AuditOverviewAction.SCHEDULE_AUDIT.sortRank());
            actionRank.when(
                    criteriaBuilder.and(
                            actionableCase,
                            criteriaBuilder.equal(schedulingStatus, SchedulingStatus.AWAITING_EMK_CONFIRMATION)),
                    AuditOverviewAction.CONFIRM_PROPOSED_DATES.sortRank());
            actionRank.when(
                    criteriaBuilder.and(documentReviewPhase,
                            criteriaBuilder.equal(documentReviewStatus, DocumentReviewStatus.DOCUMENTS_SUBMITTED)),
                    AuditOverviewAction.REVIEW_DOCUMENTS.sortRank());
        } else {
            actionRank.when(
                    criteriaBuilder.and(
                            actionableCase,
                            criteriaBuilder.equal(schedulingStatus, SchedulingStatus.AWAITING_BP_RESPONSE)),
                    AuditOverviewAction.RESPOND_TO_DATE_REQUEST.sortRank());
            actionRank.when(
                    criteriaBuilder.and(documentReviewPhase,
                            criteriaBuilder.equal(documentReviewStatus, DocumentReviewStatus.DOCUMENTS_REQUIRED)),
                    AuditOverviewAction.UPLOAD_DOCUMENTS.sortRank());
        }
        return actionRank.otherwise(criteriaBuilder.nullLiteral(Integer.class));
    }
}
