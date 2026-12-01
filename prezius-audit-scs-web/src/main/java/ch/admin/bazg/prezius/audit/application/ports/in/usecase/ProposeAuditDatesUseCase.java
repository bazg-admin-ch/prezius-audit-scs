package ch.admin.bazg.prezius.audit.application.ports.in.usecase;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

@Validated
public interface ProposeAuditDatesUseCase {

    void process(@Valid @NotNull Input input);

    record Input(
            @NotNull UUID auditCaseId,
            @NotNull @Size(min = 1, max = 1) List<@NotNull String> allowedBusinessPartnerIds,
            @NotNull @Size(min = 1, max = 3) List<@NotNull @FutureOrPresent LocalDate> proposedAuditDates) {

        @AssertTrue(message = "Proposed dates must be distinct")
        public boolean isProposedAuditDatesDistinct() {
            return proposedAuditDates == null || new HashSet<>(proposedAuditDates).size() == proposedAuditDates.size();
        }
    }
}
