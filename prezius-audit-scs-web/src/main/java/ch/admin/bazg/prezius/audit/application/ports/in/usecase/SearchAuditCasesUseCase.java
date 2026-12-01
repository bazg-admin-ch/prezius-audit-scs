package ch.admin.bazg.prezius.audit.application.ports.in.usecase;

import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOverviewAction;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.LegalBasis;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import lombok.Builder;
import org.springframework.data.domain.Page;
import org.springframework.validation.annotation.Validated;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import java.util.Collection;
import java.util.List;
import java.util.Set;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

@Validated
public interface SearchAuditCasesUseCase {

    Output search(@Valid @NotNull Input input);

    @Builder
    record Input(
            @NotNull @Valid Filter filter,
            @PositiveOrZero int pageIndex,
            @Positive int pageSize,
            @NotNull ActorType authenticatedActorType,
            String allowedBusinessPartnerId
    ) {
    }

    @Builder
    record Filter(
            String businessPartnerId,
            Collection<AuditStatus> statuses,
            String businessId,
            Collection<AuditOriginFilter> auditOrigins,
            Collection<LegalBasis> legalBases,
            @AllowedSortColumn String sortColumn,
            boolean sortAscending
    ) {
        public Filter {
            statuses = statuses == null ? List.of() : List.copyOf(statuses);
            auditOrigins = auditOrigins == null ? List.of() : List.copyOf(auditOrigins);
            legalBases = legalBases == null ? List.of() : List.copyOf(legalBases);
        }
    }

    record AuditOriginFilter(
            AuditOrigin origin,
            String applicationType,
            String registrationDetailType
    ) {
        public static AuditOriginFilter manual() {
            return new AuditOriginFilter(AuditOrigin.MANUAL, null, null);
        }

        public static AuditOriginFilter application(
                final String applicationType,
                final String registrationDetailType) {
            return new AuditOriginFilter(AuditOrigin.APPLICATION, applicationType, registrationDetailType);
        }
    }

    record Result(
            AuditCase auditCase,
            AuditCase lastAuditCase,
            List<OpenAction> openActions
    ) {
    }

    record OpenAction(
            AuditOverviewAction key,
            ActorType responsibleActor
    ) {
    }

    record Output(Page<Result> auditCases) {
    }

    @Documented
    @Constraint(validatedBy = AllowedSortColumnValidator.class)
    @Target(FIELD)
    @Retention(RUNTIME)
    @interface AllowedSortColumn {
        String message() default "sortColumn is not supported";
        Class<?>[] groups() default {};
        Class<? extends Payload>[] payload() default {};
    }

    Set<String> ALLOWED_SORT_COLUMNS = Set.of(
            "businessId",
            "status",
            "businessPartnerName",
            "lastAuditCase",
            "auditOn",
            "auditOrigin",
            "legalBasis",
            "openActions");

    class AllowedSortColumnValidator implements ConstraintValidator<AllowedSortColumn, String> {

        @Override
        public boolean isValid(final String value, final ConstraintValidatorContext context) {
            return value == null || ALLOWED_SORT_COLUMNS.contains(value);
        }
    }
}
