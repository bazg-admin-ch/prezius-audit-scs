package ch.admin.bazg.prezius.audit.application.implementation.updateauditdate;

import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.UpdateAuditDateUseCase;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseCannotBeUpdatedException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class UpdateAuditDateHandlerIT extends ITBase {

    @Autowired
    private UpdateAuditDateHandler handler;

    @Autowired
    private BusinessPartnerRepository businessPartnerRepository;

    @Autowired
    private AuditCaseRepository auditCaseRepository;

    private ManualAuditCase auditCase;

    @BeforeEach
    void setUp() {
        final BusinessPartner businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
        auditCase = auditCaseRepository.save(ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(businessPartner)
                .status(AuditStatus.AUDIT_ONGOING)
                .auditOn(LocalDate.now())
                .auditDurationInDays(new BigDecimal("1.0"))
                .auditDateReminderRequired(true)
                .auditDateReminderSentAt(LocalDateTime.now().minusDays(1))));
    }

    @Test
    void givenValidInput_whenProcess_thenPersistUpdatedAuditDateAndDuration() {
        final LocalDate auditOn = LocalDate.now().plusDays(3);
        final BigDecimal auditDurationInDays = new BigDecimal("3.5");
        final LocalDateTime previousModifiedAt = auditCase.getModifiedAt();

        handler.process(new UpdateAuditDateUseCase.Input(
                auditCase.getId(),
                auditOn,
                auditDurationInDays));

        final ManualAuditCase updatedAuditCase = (ManualAuditCase) auditCaseRepository.findById(auditCase.getId())
                .orElseThrow();
        assertThat(updatedAuditCase.getAuditOn()).isEqualTo(auditOn);
        assertThat(updatedAuditCase.getAuditDurationInDays()).isEqualByComparingTo(auditDurationInDays);
        assertThat(updatedAuditCase.getStatus()).isEqualTo(AuditStatus.AUDIT_ONGOING);
        assertThat(updatedAuditCase.isAuditDateReminderRequired()).isTrue();
        assertThat(updatedAuditCase.getAuditDateReminderSentAt())
                .isCloseTo(auditCase.getAuditDateReminderSentAt(), within(1, ChronoUnit.MICROS));
        assertThat(updatedAuditCase.getModifiedAt()).isAfter(previousModifiedAt);
    }

    @Test
    void givenUnknownAuditCase_whenProcess_thenThrowAuditCaseNotFoundException() {
        final UUID unknownAuditCaseId = UUID.randomUUID();

        assertThatThrownBy(() -> handler.process(new UpdateAuditDateUseCase.Input(
                unknownAuditCaseId,
                LocalDate.now(),
                new BigDecimal("1.0"))))
                .isInstanceOf(AuditCaseNotFoundException.class)
                .hasMessageContaining(unknownAuditCaseId.toString());
    }

    @ParameterizedTest
    @EnumSource(value = AuditStatus.class, names = "AUDIT_ONGOING", mode = EnumSource.Mode.EXCLUDE)
    void givenStatusOtherThanAuditOngoing_whenProcess_thenThrowAuditCaseCannotBeUpdatedException(
            final AuditStatus status) {
        final LocalDate originalAuditOn = LocalDate.now().plusDays(1);
        final BigDecimal originalDuration = new BigDecimal("1.5");
        final ManualAuditCase auditCaseWithInvalidStatus = auditCaseRepository.save(ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(auditCase.getBusinessPartner())
                        .status(status)
                        .auditOn(originalAuditOn)
                        .auditDurationInDays(originalDuration)));

        assertThatThrownBy(() -> handler.process(new UpdateAuditDateUseCase.Input(
                auditCaseWithInvalidStatus.getId(),
                LocalDate.now().plusDays(2),
                new BigDecimal("2.0"))))
                .isInstanceOf(AuditCaseCannotBeUpdatedException.class)
                .hasMessageContaining(status.name());

        final ManualAuditCase unchangedAuditCase = (ManualAuditCase) auditCaseRepository
                .findById(auditCaseWithInvalidStatus.getId())
                .orElseThrow();
        assertThat(unchangedAuditCase.getAuditOn()).isEqualTo(originalAuditOn);
        assertThat(unchangedAuditCase.getAuditDurationInDays()).isEqualByComparingTo(originalDuration);
        assertThat(unchangedAuditCase.getStatus()).isEqualTo(status);
    }

    @ParameterizedTest
    @MethodSource("invalidInputs")
    void givenInvalidInput_whenProcess_thenThrowConstraintViolationException(
            final UUID auditCaseId,
            final LocalDate auditOn,
            final BigDecimal auditDurationInDays) {
        assertThatThrownBy(() -> handler.process(new UpdateAuditDateUseCase.Input(
                auditCaseId,
                auditOn,
                auditDurationInDays)))
                .isInstanceOf(ConstraintViolationException.class);
    }

    private static Stream<Arguments> invalidInputs() {
        return Stream.of(
                Arguments.of(null, LocalDate.now(), new BigDecimal("1.0")),
                Arguments.of(UUID.randomUUID(), null, new BigDecimal("1.0")),
                Arguments.of(UUID.randomUUID(), LocalDate.now().minusDays(1), new BigDecimal("1.0")),
                Arguments.of(UUID.randomUUID(), LocalDate.now(), null),
                Arguments.of(UUID.randomUUID(), LocalDate.now(), new BigDecimal("0.0")),
                Arguments.of(UUID.randomUUID(), LocalDate.now(), new BigDecimal("0.7")),
                Arguments.of(UUID.randomUUID(), LocalDate.now(), new BigDecimal("5.5")));
    }
}
