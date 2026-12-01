package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.UUID;
import java.util.function.UnaryOperator;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class ApplicationAuditCaseGenerator {

    public static ApplicationAuditCase generate() {
        return generate(null);
    }

    public static ApplicationAuditCase generate(final UnaryOperator<ApplicationAuditCase.ApplicationAuditCaseBuilder> decorator) {
        final ApplicationAuditCase applicationAuditCase = ApplicationAuditCase.createNew(
                UUID.randomUUID(),
                "application-business-id",
                MarkType.MELTERS_MARK,
                ApplicationType.NEW_REGISTRATION,
                null,
                BusinessPartnerGenerator.generate());
        if (decorator != null) {
            return decorator.apply(applicationAuditCase.toBuilder()).build();
        }
        return applicationAuditCase;
    }
}
