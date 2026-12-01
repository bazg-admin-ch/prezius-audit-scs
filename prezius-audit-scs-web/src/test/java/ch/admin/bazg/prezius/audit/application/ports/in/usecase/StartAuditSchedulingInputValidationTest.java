package ch.admin.bazg.prezius.audit.application.ports.in.usecase;

import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class StartAuditSchedulingInputValidationTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void givenFourteenCalendarDayRangeAndBoundaryDurations_whenValidating_thenAcceptsInput() {
        final LocalDate rangeStart = LocalDate.now();
        final StartAuditSchedulingUseCase.Input minimumDurationInput = new StartAuditSchedulingUseCase.Input(
                UUID.randomUUID(),
                SchedulingMode.DATE_RANGE,
                rangeStart,
                rangeStart.plusDays(13),
                null,
                "Please propose dates.",
                new BigDecimal("0.5"));
        final StartAuditSchedulingUseCase.Input maximumDurationInput = new StartAuditSchedulingUseCase.Input(
                UUID.randomUUID(),
                SchedulingMode.BINDING_REQUEST,
                null,
                null,
                LocalDate.now(),
                "Please confirm the date.",
                new BigDecimal("5.0"));

        assertThat(VALIDATOR.validate(minimumDurationInput)).isEmpty();
        assertThat(VALIDATOR.validate(maximumDurationInput)).isEmpty();
    }

    @ParameterizedTest
    @MethodSource("invalidInputs")
    void givenInvalidInput_whenValidating_thenReportsTheExpectedViolation(
            final StartAuditSchedulingUseCase.Input input,
            final String expectedProperty) {
        final Set<String> violatedProperties = VALIDATOR.validate(input).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());

        assertThat(violatedProperties).contains(expectedProperty);
    }

    private static Stream<Arguments> invalidInputs() {
        final LocalDate today = LocalDate.now();
        final UUID auditCaseId = UUID.randomUUID();
        return Stream.of(
                Arguments.of(input(
                        auditCaseId,
                        SchedulingMode.DATE_RANGE,
                        today,
                        today.plusDays(13),
                        today,
                        "Please propose dates.",
                        new BigDecimal("1.0")),
                        "dateFieldsMatchingMode"),
                Arguments.of(input(
                        auditCaseId,
                        SchedulingMode.BINDING_REQUEST,
                        null,
                        null,
                        null,
                        "Please confirm the date.",
                        new BigDecimal("1.0")),
                        "dateFieldsMatchingMode"),
                Arguments.of(input(
                        auditCaseId,
                        SchedulingMode.BINDING_REQUEST,
                        null,
                        null,
                        today.minusDays(1),
                        "Please confirm the date.",
                        new BigDecimal("1.0")),
                        "requestedDate"),
                Arguments.of(input(
                        auditCaseId,
                        SchedulingMode.DATE_RANGE,
                        today.minusDays(1),
                        today.plusDays(12),
                        null,
                        "Please propose dates.",
                        new BigDecimal("1.0")),
                        "requestedRangeStartOn"),
                Arguments.of(input(
                        auditCaseId,
                        SchedulingMode.DATE_RANGE,
                        today,
                        today.plusDays(12),
                        null,
                        "Please propose dates.",
                        new BigDecimal("1.0")),
                        "dateRangeAtLeastFourteenDays"),
                Arguments.of(input(
                        auditCaseId,
                        SchedulingMode.DATE_RANGE,
                        today,
                        today.plusDays(13),
                        null,
                        "Please propose dates.",
                        new BigDecimal("0.4")),
                        "auditDurationInDays"),
                Arguments.of(input(
                        auditCaseId,
                        SchedulingMode.DATE_RANGE,
                        today,
                        today.plusDays(13),
                        null,
                        "Please propose dates.",
                        new BigDecimal("5.5")),
                        "auditDurationInDays"),
                Arguments.of(input(
                        auditCaseId,
                        SchedulingMode.DATE_RANGE,
                        today,
                        today.plusDays(13),
                        null,
                        "Please propose dates.",
                        new BigDecimal("1.1")),
                        "auditDurationInHalfDayIncrements"),
                Arguments.of(input(
                        auditCaseId,
                        SchedulingMode.BINDING_REQUEST,
                        null,
                        null,
                        today,
                        "   ",
                        new BigDecimal("1.0")),
                        "messageToBp"),
                Arguments.of(input(
                        auditCaseId,
                        SchedulingMode.BINDING_REQUEST,
                        null,
                        null,
                        today,
                        "x".repeat(1001),
                        new BigDecimal("1.0")),
                        "messageToBp"));
    }

    private static StartAuditSchedulingUseCase.Input input(
            final UUID auditCaseId,
            final SchedulingMode mode,
            final LocalDate rangeStart,
            final LocalDate rangeEnd,
            final LocalDate requestedDate,
            final String messageToBp,
            final BigDecimal duration) {
        return new StartAuditSchedulingUseCase.Input(
                auditCaseId,
                mode,
                rangeStart,
                rangeEnd,
                requestedDate,
                messageToBp,
                duration);
    }
}
