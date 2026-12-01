package ch.admin.bazg.prezius.audit.application.implementation.searchauditcases;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.SearchAuditCasesUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.SearchAuditCasesPort;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseAccessDeniedException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOverviewAction;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static ch.admin.bazg.prezius.audit.domain.valueobject.ActorType.BUSINESS_PARTNER;
import static ch.admin.bazg.prezius.audit.domain.valueobject.ActorType.EMPLOYEE_EMK;

@Component
@RequiredArgsConstructor
@TransactionalReadReplica
class SearchAuditCasesHandler implements SearchAuditCasesUseCase {

    private final SearchAuditCasesPort searchAuditCasesPort;
    private final DetermineOpenAuditCaseActionsService determineOpenAuditCaseActionsService;

    @Override
    public Output search(final Input input) {
        final ActorType actorType = input.authenticatedActorType();
        if (actorType != EMPLOYEE_EMK && actorType != BUSINESS_PARTNER) {
            throw new AuditCaseAccessDeniedException("Authenticated actor is not allowed to read audit cases");
        }
        if (actorType == BUSINESS_PARTNER
                && (input.allowedBusinessPartnerId() == null || input.allowedBusinessPartnerId().isBlank())) {
            throw new AuditCaseAccessDeniedException("Business partner scope is required to read audit cases");
        }

        final String businessPartnerId = actorType == BUSINESS_PARTNER
                ? input.allowedBusinessPartnerId()
                : input.filter().businessPartnerId();
        final String sortColumn = input.filter().sortColumn() == null
                ? "auditOn"
                : input.filter().sortColumn();
        final boolean sortAscending = input.filter().sortColumn() == null
                ? actorType == EMPLOYEE_EMK
                : input.filter().sortAscending();
        final Page<AuditCase> auditCases = searchAuditCasesPort.search(builder -> builder
                .businessPartnerId(businessPartnerId)
                .statuses(input.filter().statuses())
                .businessId(input.filter().businessId())
                .auditOrigins(input.filter().auditOrigins().stream()
                        .map(origin -> new SearchAuditCasesPort.AuditOriginFilter(
                                origin.origin(),
                                origin.applicationType(),
                                origin.registrationDetailType()))
                        .toList())
                .legalBases(input.filter().legalBases())
                .sortColumn(sortColumn)
                .sortAscending(sortAscending)
                .actorType(actorType)
                .pageIndex(input.pageIndex())
                .pageSize(input.pageSize()));

        final List<AuditCase> pageAuditCases = auditCases.getContent();
        final Map<String, List<AuditCase>> closedAuditCasesByBusinessPartner =
                findClosedAuditCasesByBusinessPartner(pageAuditCases);
        final Page<Result> results = auditCases.map(auditCase -> new Result(
                auditCase,
                findLastAuditCase(auditCase, closedAuditCasesByBusinessPartner),
                determineOpenActions(auditCase, actorType)));
        return new Output(results);
    }

    private Map<String, List<AuditCase>> findClosedAuditCasesByBusinessPartner(final List<AuditCase> auditCases) {
        final List<String> businessPartnerIds = auditCases.stream()
                .map(AuditCase::getBusinessPartner)
                .filter(Objects::nonNull)
                .map(businessPartner -> businessPartner.getId())
                .distinct()
                .toList();
        if (businessPartnerIds.isEmpty()) {
            return Map.of();
        }
        return searchAuditCasesPort.findClosedAuditCasesByBusinessPartnerIds(businessPartnerIds).stream()
                .filter(auditCase -> auditCase.getBusinessPartner() != null)
                .collect(Collectors.groupingBy(auditCase -> auditCase.getBusinessPartner().getId()));
    }

    private AuditCase findLastAuditCase(
            final AuditCase auditCase,
            final Map<String, List<AuditCase>> closedAuditCasesByBusinessPartner) {
        if (auditCase.getBusinessPartner() == null) {
            return null;
        }
        final List<AuditCase> candidates = closedAuditCasesByBusinessPartner
                .getOrDefault(auditCase.getBusinessPartner().getId(), List.of())
                .stream()
                .filter(candidate -> !candidate.getId().equals(auditCase.getId()))
                .filter(candidate -> candidate.getAuditOn() != null)
                .filter(candidate -> auditCase.getAuditOn() == null
                        || candidate.getAuditOn().isBefore(auditCase.getAuditOn()))
                .toList();
        return candidates.stream()
                .max(Comparator.comparing(AuditCase::getAuditOn).thenComparing(AuditCase::getId))
                .orElse(null);
    }

    private List<SearchAuditCasesUseCase.OpenAction> determineOpenActions(
            final AuditCase auditCase,
            final ActorType actorType) {
        return determineOpenAuditCaseActionsService.determine(auditCase, actorType).stream()
                .map(action -> new SearchAuditCasesUseCase.OpenAction(
                        action.key(),
                        action.responsibleActor()))
                .toList();
    }
}
