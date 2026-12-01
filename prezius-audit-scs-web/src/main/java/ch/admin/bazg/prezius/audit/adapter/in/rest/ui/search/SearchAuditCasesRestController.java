package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.search;

import ch.admin.bazg.prezius.audit.api.ui.api.UiInfoApi;
import ch.admin.bazg.prezius.audit.api.ui.model.AuditCaseProgressTableResponseDto;
import ch.admin.bazg.prezius.audit.api.ui.model.EligibleBusinessPartnerDto;
import ch.admin.bazg.prezius.audit.api.ui.model.GetAuditCasesPageResponseDto;
import ch.admin.bazg.prezius.audit.api.ui.model.InfoBannerResponseDto;
import ch.admin.bazg.prezius.audit.application.ports.common.AuditCaseAuthorizationServiceInput;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.ResolveInfobannerUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.ResolveProgressTableUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.SearchAuditCasesUseCase;
import ch.admin.bazg.prezius.audit.application.ports.in.query.GetEligibleBusinessPartnersQuery;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.audit.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.LegalBasis;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import ch.admin.bazg.prezius.common.authorization.PreziusAuthorizationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
class SearchAuditCasesRestController implements UiInfoApi {

    private static final String RESOURCE_AUDIT_CASE = "auditcase";
    private static final String OPERATION_READ = "read";
    private static final String SORT_PREFIX = "sort=";

    private static final String MANUAL_ORIGIN = "MANUAL";
    private static final String NEW_REGISTRATION_MELTERS_LICENCE = "APPLICATION_NEW_REGISTRATION_MELTERS_LICENCE";
    private static final String NEW_REGISTRATION_ASSAYER_LICENCE = "APPLICATION_NEW_REGISTRATION_ASSAYER_LICENCE";
    private static final String RENEWAL_MELTERS_LICENCE = "APPLICATION_RENEWAL_MELTERS_LICENCE";
    private static final String DELETION_ASSAYERS_MARK = "APPLICATION_DELETION_ASSAYERS_MARK";
    private static final String NEW_REGISTRATION_MELTERS_MARK = "APPLICATION_NEW_REGISTRATION_MELTERS_MARK";
    private static final Set<String> SUPPORTED_FILTER_CATEGORIES = Set.of(
            "businessPartnerId",
            "businessId",
            "status",
            "auditOrigin",
            "legalBasis");

    private final PreziusAuthorizationService preziusAuthorizationService;
    private final StringToQdFilterV2Converter stringToQdFilterV2Converter;
    private final SearchAuditCasesUseCase searchAuditCasesUseCase;
    private final SearchAuditCasesResponseMapper responseMapper;
    private final ResolveInfobannerUseCase resolveInfobannerUseCase;
    private final AuditInfoBannerResponseMapper infoBannerResponseMapper;
    private final GetEligibleBusinessPartnersQuery getEligibleBusinessPartnersQuery;
    private final ResolveProgressTableUseCase resolveProgressTableUseCase;
    private final AuditProgressTableResponseMapper progressTableResponseMapper;

    @Override
    @PreAuthorize("hasRole('auditcase', 'read')")
    public ResponseEntity<AuditCaseProgressTableResponseDto> getAuditCaseProgressTable(final UUID auditCaseId) {
        final ActorScope scope = resolveActorScope(
                preziusAuthorizationService.generateAuthorizationInfo(RESOURCE_AUDIT_CASE, OPERATION_READ));
        if (scope.actorType() != ActorType.BUSINESS_PARTNER) {
            throw new AccessDeniedException("Only business partners may read audit progress");
        }
        final ResolveProgressTableUseCase.Output output = resolveProgressTableUseCase.process(
                new AuditCaseAuthorizationServiceInput(auditCaseId, scope.actorType(), scope.businessPartnerId()));
        return ResponseEntity.ok(progressTableResponseMapper.toDto(output));
    }

    @Override
    @PreAuthorize("hasRole('auditcase', 'read')")
    public ResponseEntity<InfoBannerResponseDto> getAuditCaseInfoBanner(final UUID auditCaseId) {
        final ActorScope scope = resolveActorScope(
                preziusAuthorizationService.generateAuthorizationInfo(RESOURCE_AUDIT_CASE, OPERATION_READ));
        final ResolveInfobannerUseCase.Output output = resolveInfobannerUseCase.process(
                new AuditCaseAuthorizationServiceInput(auditCaseId, scope.actorType(), scope.businessPartnerId()));
        return ResponseEntity.ok(infoBannerResponseMapper.toDto(output));
    }

    @Override
    @PreAuthorize("hasRole('auditcase', 'read')")
    public ResponseEntity<List<EligibleBusinessPartnerDto>> getEligibleBusinessPartners() {
        if (!preziusAuthorizationService.generateAuthorizationInfo(RESOURCE_AUDIT_CASE, OPERATION_READ).canAccessAll()) {
            throw new AccessDeniedException("Only MA EMK users may list eligible business partners");
        }
        return ResponseEntity.ok(getEligibleBusinessPartnersQuery.getEligibleBusinessPartners().stream()
                .map(partner -> new EligibleBusinessPartnerDto(partner.businessPartnerId(), partner.name()))
                .toList());
    }

    @Override
    @PreAuthorize("hasRole('auditcase', 'read')")
    public ResponseEntity<GetAuditCasesPageResponseDto> searchAuditCases(
            final String filter,
            final String sort,
            final Integer pageIndex,
            final Integer pageSize) {
        final AuthorizationInfo authorizationInfo =
                preziusAuthorizationService.generateAuthorizationInfo(RESOURCE_AUDIT_CASE, OPERATION_READ);
        final ActorScope actorScope = resolveActorScope(authorizationInfo);
        final int resolvedPageIndex = pageIndex == null ? 0 : pageIndex;
        final int resolvedPageSize = pageSize == null ? 10 : pageSize;
        if (resolvedPageIndex < 0 || resolvedPageSize <= 0) {
            throw new IllegalArgumentException("pageIndex must be >= 0 and pageSize must be > 0");
        }

        final SearchAuditCasesUseCase.Input input = SearchAuditCasesUseCase.Input.builder()
                .filter(buildFilter(stringToQdFilterV2Converter.convert(filter), sort))
                .pageIndex(resolvedPageIndex)
                .pageSize(resolvedPageSize)
                .authenticatedActorType(actorScope.actorType())
                .allowedBusinessPartnerId(actorScope.businessPartnerId())
                .build();
        return ResponseEntity.ok(responseMapper.toDto(searchAuditCasesUseCase.search(input)));
    }

    private ActorScope resolveActorScope(final AuthorizationInfo authorizationInfo) {
        if (authorizationInfo.canAccessAll()) {
            return new ActorScope(ActorType.EMPLOYEE_EMK, null);
        }
        if (authorizationInfo.allowedBusinessPartners() != null
                && authorizationInfo.allowedBusinessPartners().size() == 1) {
            return new ActorScope(
                    ActorType.BUSINESS_PARTNER,
                    authorizationInfo.allowedBusinessPartners().getFirst());
        }
        throw new AccessDeniedException("Authenticated user has no permission to search audit cases");
    }

    private SearchAuditCasesUseCase.Filter buildFilter(final QdFilterV2 qdFilter, final String sort) {
        final SearchAuditCasesUseCase.Filter.FilterBuilder filterBuilder = SearchAuditCasesUseCase.Filter.builder();
        if (qdFilter != null) {
            qdFilter.getCategories().forEach(category -> mapCategory(filterBuilder, category));
        }
        final SortParameter sortParameter = parseSort(sort);
        if (sortParameter != null) {
            filterBuilder.sortColumn(sortParameter.column());
            filterBuilder.sortAscending(sortParameter.ascending());
        }
        return filterBuilder.build();
    }

    private void mapCategory(
            final SearchAuditCasesUseCase.Filter.FilterBuilder filterBuilder,
            final QdFilterV2.FilterCategory category) {
        if (category == null || category.getCategory() == null || category.getCategory().isBlank()) {
            throw new IllegalArgumentException("Filter category must not be blank");
        }
        final String categoryName = category.getCategory();
        if (!SUPPORTED_FILTER_CATEGORIES.contains(categoryName)) {
            throw new IllegalArgumentException("Unsupported filter category: " + categoryName);
        }
        final List<String> items = category.getItems();
        if (items.isEmpty()) {
            return;
        }
        switch (categoryName) {
            case "businessPartnerId" -> filterBuilder.businessPartnerId(
                    requireFilterValue(categoryName, items.getFirst()));
            case "businessId" -> filterBuilder.businessId(requireFilterValue(categoryName, items.getFirst()));
            case "status" -> filterBuilder.statuses(items.stream()
                    .map(item -> AuditStatus.valueOf(requireFilterValue(categoryName, item)))
                    .toList());
            case "auditOrigin" -> filterBuilder.auditOrigins(items.stream().map(this::parseAuditOrigin).toList());
            case "legalBasis" -> filterBuilder.legalBases(items.stream()
                    .map(item -> LegalBasis.valueOf(requireFilterValue(categoryName, item)))
                    .toList());
            default -> throw new IllegalStateException("Unsupported filter category: " + categoryName);
        }
    }

    private SearchAuditCasesUseCase.AuditOriginFilter parseAuditOrigin(final String value) {
        return switch (requireFilterValue("auditOrigin", value)) {
            case MANUAL_ORIGIN -> SearchAuditCasesUseCase.AuditOriginFilter.manual();
            case NEW_REGISTRATION_MELTERS_LICENCE -> SearchAuditCasesUseCase.AuditOriginFilter.application(
                    ApplicationType.NEW_REGISTRATION.name(),
                    "MELTERS_LICENCE");
            case NEW_REGISTRATION_ASSAYER_LICENCE -> SearchAuditCasesUseCase.AuditOriginFilter.application(
                    ApplicationType.NEW_REGISTRATION.name(),
                    "ASSAYER_LICENCE");
            case RENEWAL_MELTERS_LICENCE -> SearchAuditCasesUseCase.AuditOriginFilter.application(
                    ApplicationType.RENEWAL.name(),
                    "MELTERS_LICENCE");
            case DELETION_ASSAYERS_MARK -> SearchAuditCasesUseCase.AuditOriginFilter.application(
                    ApplicationType.DELETION.name(),
                    "ASSAYERS_MARK");
            case NEW_REGISTRATION_MELTERS_MARK -> SearchAuditCasesUseCase.AuditOriginFilter.application(
                    ApplicationType.NEW_REGISTRATION.name(),
                    "MELTERS_MARK");
            default -> throw new IllegalArgumentException("Invalid auditOrigin: " + value);
        };
    }

    private String requireFilterValue(final String categoryName, final String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Filter value must not be blank for category: " + categoryName);
        }
        return value.trim();
    }

    private SortParameter parseSort(final String sortInput) {
        if (sortInput == null || sortInput.isBlank()) {
            return null;
        }
        if (!sortInput.startsWith(SORT_PREFIX)) {
            throw new IllegalArgumentException("Sort parameter must start with sort=");
        }
        final String[] parts = sortInput.substring(SORT_PREFIX.length()).split(",", -1);
        if (parts.length != 2 || parts[0].isBlank()) {
            throw new IllegalArgumentException("Sort parameter must use sort=column,direction");
        }
        if (!SearchAuditCasesUseCase.ALLOWED_SORT_COLUMNS.contains(parts[0])) {
            throw new IllegalArgumentException("Unsupported audit case sort column: " + parts[0]);
        }
        final boolean ascending = switch (parts[1].toLowerCase()) {
            case "asc" -> true;
            case "desc" -> false;
            default -> throw new IllegalArgumentException("Sort direction must be asc or desc");
        };
        return new SortParameter(parts[0], ascending);
    }

    private record ActorScope(
            ActorType actorType,
            String businessPartnerId
    ) {
    }

    private record SortParameter(
            String column,
            boolean ascending
    ) {
    }

}
