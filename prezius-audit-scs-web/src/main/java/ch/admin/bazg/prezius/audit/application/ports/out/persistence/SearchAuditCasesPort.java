package ch.admin.bazg.prezius.audit.application.ports.out.persistence;

import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.LegalBasis;
import lombok.Builder;
import org.springframework.data.domain.Page;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;

public interface SearchAuditCasesPort {

    Page<AuditCase> search(Function<Input.InputBuilder, Input.InputBuilder> searchInput);

    List<AuditCase> findClosedAuditCasesByBusinessPartnerIds(Collection<String> businessPartnerIds);

    @Builder
    record Input(
            String businessPartnerId,
            Collection<AuditOriginFilter> auditOrigins,
            Collection<AuditStatus> statuses,
            Collection<LegalBasis> legalBases,
            String businessId,
            String sortColumn,
            boolean sortAscending,
            ActorType actorType,
            int pageIndex,
            int pageSize
    ) {
        public Input {
            auditOrigins = auditOrigins == null ? List.of() : List.copyOf(auditOrigins);
            statuses = statuses == null ? List.of() : List.copyOf(statuses);
            legalBases = legalBases == null ? List.of() : List.copyOf(legalBases);
        }
    }

    record AuditOriginFilter(
            AuditOrigin origin,
            String applicationType,
            String registrationDetailType
    ) {
    }
}
