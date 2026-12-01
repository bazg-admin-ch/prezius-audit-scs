package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.valueobject.LegalBasis;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.function.UnaryOperator;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class ManualAuditCaseGenerator {

    public static ManualAuditCase generate() {
        return generate(null);
    }

    public static ManualAuditCase generate(final UnaryOperator<ManualAuditCase.ManualAuditCaseBuilder> decorator) {
        final ManualAuditCase manualAuditCase = ManualAuditCase.createNew(LegalBasis.EMKG, BusinessPartnerGenerator.generate());
        if (decorator != null) {
            return decorator.apply(manualAuditCase.toBuilder()).build();
        }
        return manualAuditCase;
    }
}
