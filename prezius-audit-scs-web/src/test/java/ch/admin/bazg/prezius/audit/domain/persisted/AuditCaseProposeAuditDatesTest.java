package ch.admin.bazg.prezius.audit.domain.persisted;

import ch.admin.bazg.prezius.audit.domain.exception.AuditDatesCannotBeProposedException;
import ch.admin.bazg.prezius.audit.domain.exception.ProposalIsNotWithinDateRangeException;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuditCaseProposeAuditDatesTest {

    private final LocalDate start = LocalDate.now().plusDays(30);

    @Test
    void givenThreeDistinctDatesFittingTheEntireAudit_whenProposingRangeDates_thenStoresDatesAndTransitionsStatus() {
        final ManualAuditCase auditCase = dateRangeCase(new BigDecimal("2.5"));
        final LocalDateTime modifiedAt = auditCase.getModifiedAt();
        final List<LocalDate> proposals = List.of(start, start.plusDays(5), start.plusDays(11));

        auditCase.proposeAuditDates(proposals);

        assertThat(auditCase.getScheduling().getProposedAuditDates()).containsExactlyElementsOf(proposals);
        assertThat(auditCase.getScheduling().getStatus()).isEqualTo(SchedulingStatus.AWAITING_EMK_CONFIRMATION);
        assertThat(auditCase.getModifiedAt()).isAfter(modifiedAt);
    }

    @Test
    void givenHalfDayDuration_whenProposingOnRangeEnd_thenCountsOneCalendarDay() {
        final ManualAuditCase auditCase = dateRangeCase(new BigDecimal("0.5"));
        final List<LocalDate> proposals = List.of(start, start.plusDays(5), start.plusDays(13));

        auditCase.proposeAuditDates(proposals);

        assertThat(auditCase.getScheduling().getProposedAuditDates()).containsExactlyElementsOf(proposals);
        assertThat(auditCase.getScheduling().getStatus()).isEqualTo(SchedulingStatus.AWAITING_EMK_CONFIRMATION);

        final ManualAuditCase beyondRange = dateRangeCase(new BigDecimal("0.5"));
        assertThatThrownBy(() -> beyondRange.proposeAuditDates(List.of(start, start.plusDays(5), start.plusDays(14))))
                .isInstanceOf(ProposalIsNotWithinDateRangeException.class);
        assertUnchanged(beyondRange);
    }

    @Test
    void givenAuditEndingBeyondRange_whenProposingDates_thenRejectsWithoutMutation() {
        final ManualAuditCase auditCase = dateRangeCase(new BigDecimal("2.5"));
        final List<LocalDate> proposals = List.of(start, start.plusDays(5), start.plusDays(12));

        assertThatThrownBy(() -> auditCase.proposeAuditDates(proposals))
                .isInstanceOf(ProposalIsNotWithinDateRangeException.class);

        assertUnchanged(auditCase);
    }

    @Test
    void givenAuditStartingBeforeRange_whenProposingDates_thenRejectsWithoutMutation() {
        final ManualAuditCase auditCase = dateRangeCase(new BigDecimal("1"));

        assertThatThrownBy(() -> auditCase.proposeAuditDates(List.of(start.minusDays(1), start.plusDays(3), start.plusDays(6))))
                .isInstanceOf(ProposalIsNotWithinDateRangeException.class);
        assertUnchanged(auditCase);
    }

    @Test
    void givenWrongCountDuplicateNullOrPastDate_whenProposingDates_thenRejectsWithoutMutation() {
        final ManualAuditCase auditCase = dateRangeCase(new BigDecimal("1"));
        final List<List<LocalDate>> invalid = List.of(
                List.of(start),
                List.of(start, start.plusDays(1), start, start.plusDays(2)),
                List.of(start, start, start.plusDays(2)),
                List.of(LocalDate.now().minusDays(1), start.plusDays(1), start.plusDays(2)));

        for (final List<LocalDate> dates : invalid) {
            assertThatThrownBy(() -> auditCase.proposeAuditDates(dates))
                    .isInstanceOf(IllegalArgumentException.class);
            assertUnchanged(auditCase);
        }
        assertThatThrownBy(() -> auditCase.proposeAuditDates(null)).isInstanceOf(IllegalArgumentException.class);
        assertUnchanged(auditCase);
    }

    @Test
    void givenAlreadySubmittedProposal_whenProposingAgain_thenRejectsWithoutReplacingIt() {
        final ManualAuditCase auditCase = dateRangeCase(new BigDecimal("1"));
        final List<LocalDate> first = List.of(start, start.plusDays(2), start.plusDays(4));
        auditCase.proposeAuditDates(first);
        final LocalDateTime modifiedAt = auditCase.getModifiedAt();

        assertThatThrownBy(() -> auditCase.proposeAuditDates(List.of(start.plusDays(6), start.plusDays(7), start.plusDays(8))))
                .isInstanceOf(AuditDatesCannotBeProposedException.class);
        assertThat(auditCase.getScheduling().getProposedAuditDates()).containsExactlyElementsOf(first);
        assertThat(auditCase.getModifiedAt()).isEqualTo(modifiedAt);
    }

    @Test
    void givenNoOpenRequest_whenProposingDates_thenRejectsWithoutMutation() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate();
        assertThatThrownBy(() -> auditCase.proposeAuditDates(List.of(start, start.plusDays(1), start.plusDays(2))))
                .isInstanceOf(AuditDatesCannotBeProposedException.class);
        assertThat(auditCase.getScheduling()).isNull();
    }

    @Test
    void givenBindingRequest_whenProposingOneToThreeDatesAtInclusiveBounds_thenAcceptsEachCount() {
        for (int count = 1; count <= 3; count++) {
            final ManualAuditCase auditCase = bindingCase();
            final List<LocalDate> proposals = List.of(start, start.plusDays(30), start.plusDays(60)).subList(0, count);

            auditCase.proposeAuditDates(proposals);

            assertThat(auditCase.getScheduling().getProposedAuditDates()).containsExactlyElementsOf(proposals);
            assertThat(auditCase.getScheduling().getStatus()).isEqualTo(SchedulingStatus.AWAITING_EMK_CONFIRMATION);
        }
    }

    @Test
    void givenBindingRequestOutsideInclusiveWindow_whenProposingDates_thenRejectsWithoutMutation() {
        final ManualAuditCase before = bindingCase();
        final ManualAuditCase after = bindingCase();
        assertThatThrownBy(() -> before.proposeAuditDates(List.of(start.minusDays(1))))
                .isInstanceOf(ProposalIsNotWithinDateRangeException.class);
        assertThatThrownBy(() -> after.proposeAuditDates(List.of(start.plusDays(61))))
                .isInstanceOf(ProposalIsNotWithinDateRangeException.class);
        assertUnchanged(before);
        assertUnchanged(after);
    }

    @Test
    void givenApplicationExpiry_whenProposingBindingDates_thenUsesEarlierExpiryBoundInclusively() {
        final LocalDate expiry = start.plusDays(40);
        final AuditScheduling scheduling = bindingScheduling();
        final ApplicationAuditCase atBound = ApplicationAuditCaseGenerator.generate(builder -> builder
                .scheduling(scheduling)
                .subjectRegistrationExpiresOn(expiry));
        atBound.proposeAuditDates(List.of(start.plusDays(10)));
        assertThat(atBound.getScheduling().getStatus()).isEqualTo(SchedulingStatus.AWAITING_EMK_CONFIRMATION);

        final ApplicationAuditCase afterBound = ApplicationAuditCaseGenerator.generate(builder -> builder
                .scheduling(bindingScheduling())
                .subjectRegistrationExpiresOn(expiry));
        assertThatThrownBy(() -> afterBound.proposeAuditDates(List.of(start.plusDays(11))))
                .isInstanceOf(ProposalIsNotWithinDateRangeException.class);
        assertUnchanged(afterBound);
    }

    private ManualAuditCase dateRangeCase(final BigDecimal duration) {
        return ManualAuditCaseGenerator.generate(builder -> builder
                .auditDurationInDays(duration)
                .scheduling(AuditSchedulingGenerator.generate(scheduling -> scheduling
                        .requestedRangeStartOn(start)
                        .requestedRangeEndOn(start.plusDays(13)))));
    }

    private ManualAuditCase bindingCase() {
        return ManualAuditCaseGenerator.generate(builder -> builder.scheduling(bindingScheduling()));
    }

    private AuditScheduling bindingScheduling() {
        return AuditScheduling.builder()
                .mode(SchedulingMode.BINDING_REQUEST)
                .status(SchedulingStatus.AWAITING_BP_RESPONSE)
                .requestedAuditOn(start)
                .build();
    }

    private static void assertUnchanged(final AuditCase auditCase) {
        assertThat(auditCase.getScheduling().getProposedAuditDates()).isEmpty();
        assertThat(auditCase.getScheduling().getStatus()).isEqualTo(SchedulingStatus.AWAITING_BP_RESPONSE);
    }
}
