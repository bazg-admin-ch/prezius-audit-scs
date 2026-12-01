package ch.admin.bazg.prezius.audit.application.ports.in.usecase;

import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Validated
public interface StartAuditSchedulingUseCase {

    void process(@Valid @NotNull Input input);

    record Input(
            @NotNull UUID auditCaseId,
            @NotNull SchedulingMode mode,
            @FutureOrPresent LocalDate requestedRangeStartOn,
            @FutureOrPresent LocalDate requestedRangeEndOn,
            @FutureOrPresent LocalDate requestedDate,
            @NotBlank @Size(max = 1000) String messageToBp,
            @NotNull @DecimalMin("0.5") @DecimalMax("5.0") BigDecimal auditDurationInDays) {

        private static final BigDecimal HALF_DAY = new BigDecimal("0.5");

        @AssertTrue(message = "Date fields must match the scheduling mode")
        public boolean isDateFieldsMatchingMode() {
            if (mode == null) {
                return true;
            }
            return switch (mode) {
                case DATE_RANGE -> requestedRangeStartOn != null
                        && requestedRangeEndOn != null
                        && requestedDate == null;
                case BINDING_REQUEST -> requestedDate != null
                        && requestedRangeStartOn == null
                        && requestedRangeEndOn == null;
            };
        }

        @AssertTrue(message = "DATE_RANGE must span at least 14 calendar days")
        public boolean isDateRangeAtLeastFourteenDays() {
            return mode != SchedulingMode.DATE_RANGE
                    || requestedRangeStartOn == null
                    || requestedRangeEndOn == null
                    || ChronoUnit.DAYS.between(requestedRangeStartOn, requestedRangeEndOn) >= 13;
        }

        @AssertTrue(message = "auditDurationInDays must be in 0.5-day increments")
        public boolean isAuditDurationInHalfDayIncrements() {
            return auditDurationInDays == null
                    || auditDurationInDays.remainder(HALF_DAY).compareTo(BigDecimal.ZERO) == 0;
        }
    }
}
