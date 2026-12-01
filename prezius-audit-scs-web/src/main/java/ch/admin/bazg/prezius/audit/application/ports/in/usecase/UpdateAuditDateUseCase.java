package ch.admin.bazg.prezius.audit.application.ports.in.usecase;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Validated
public interface UpdateAuditDateUseCase {

    void process(@Valid @NotNull Input input);

    record Input(
            @NotNull UUID auditCaseId,
            @NotNull @FutureOrPresent LocalDate auditOn,
            @NotNull @DecimalMin("0.5") @DecimalMax("5.0") BigDecimal auditDurationInDays) {

        private static final BigDecimal HALF_DAY = new BigDecimal("0.5");

        @AssertTrue(message = "auditDurationInDays must be in 0.5-day increments")
        public boolean isAuditDurationInHalfDayIncrements() {
            return auditDurationInDays == null
                    || auditDurationInDays.remainder(HALF_DAY).compareTo(BigDecimal.ZERO) == 0;
        }
    }
}
