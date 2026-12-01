package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.function.UnaryOperator;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class AuditSchedulingGenerator {

    public static AuditScheduling generate() {
        return generate(null);
    }

    public static AuditScheduling generate(final UnaryOperator<AuditScheduling.AuditSchedulingBuilder> decorator) {
        final AuditScheduling.AuditSchedulingBuilder builder = AuditScheduling.builder()
                .mode(SchedulingMode.DATE_RANGE)
                .status(SchedulingStatus.AWAITING_BP_RESPONSE)
                .requestedRangeStartOn(LocalDate.now().plusDays(30))
                .requestedRangeEndOn(LocalDate.now().plusDays(60))
                .messageToBp("Please propose three audit dates within the given range.");
        if (decorator != null) {
            return decorator.apply(builder).build();
        }
        return builder.build();
    }
}
