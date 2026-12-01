package ch.admin.bazg.prezius.audit.domain.domainservice;

import ch.admin.bazg.prezius.audit.domain.exception.AuditStatusTransitionNotAllowedException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReviewGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditSchedulingGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.AUDIT_ONGOING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.CANCELED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.CLOSED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.PLANNING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.REVIEWING_DOCUMENTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AuditStatusTransitionServiceTest {

    private static final Map<AuditStatus, List<AuditStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(Map.of(
            PLANNING, List.of(REVIEWING_DOCUMENTS, CANCELED),
            REVIEWING_DOCUMENTS, List.of(AUDIT_ONGOING, CANCELED),
            AUDIT_ONGOING, List.of(CLOSED, CANCELED)
    ));

    private static Stream<Arguments> invalidGraphTransitions() {
        return Arrays.stream(AuditStatus.values())
                .flatMap(from -> Arrays.stream(AuditStatus.values())
                        .filter(to -> from != to && !ALLOWED_TRANSITIONS.getOrDefault(from, List.of()).contains(to))
                        .map(to -> Arguments.of(from, to)));
    }

    private static Stream<Arguments> allAllowedTransitions() {
        return ALLOWED_TRANSITIONS.entrySet().stream()
                .flatMap(entry -> entry.getValue().stream().map(to -> Arguments.of(entry.getKey(), to)));
    }

    @ParameterizedTest
    @MethodSource("invalidGraphTransitions")
    void ensureTransitionAllowed_whenTransitionNotDocumented_thenThrowsAuditStatusTransitionNotAllowedException(
            final AuditStatus from, final AuditStatus to) {
        assertThatThrownBy(() -> AuditStatusTransitionService.ensureTransitionAllowed(from, to))
                .isInstanceOf(AuditStatusTransitionNotAllowedException.class);
    }

    @ParameterizedTest
    @MethodSource("allAllowedTransitions")
    void ensureTransitionAllowed_whenTransitionIsDocumented_thenDoesNotThrow(final AuditStatus from, final AuditStatus to) {
        AuditStatusTransitionService.ensureTransitionAllowed(from, to);
    }

    @ParameterizedTest
    @EnumSource(AuditStatus.class)
    void givenSameStatus_whenCheckingTransition_thenAllowsIt(final AuditStatus status) {
        AuditStatusTransitionService.ensureTransitionAllowed(status, status);
    }

    @ParameterizedTest
    @EnumSource(AuditStatus.class)
    void givenSameStatus_whenTransitioning_thenKeepsStatusAndUpdatesModifiedAt(final AuditStatus status) {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder.status(status));

        AuditStatusTransitionService.transitionTo(auditCase, status);

        assertThat(auditCase.getStatus()).isEqualTo(status);
        assertThat(auditCase.getModifiedAt()).isNotNull();
    }

    @Test
    void transitionTo_whenPlanningToReviewingDocumentsWithFutureAuditOn_thenSucceeds() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.auditOn(LocalDate.now().plusDays(5)));

        AuditStatusTransitionService.transitionTo(auditCase, REVIEWING_DOCUMENTS);

        assertThat(auditCase.getStatus()).isEqualTo(REVIEWING_DOCUMENTS);
    }

    @Test
    void transitionTo_whenPlanningToReviewingDocumentsWithoutAuditOn_thenThrows() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate();

        assertThatThrownBy(() -> AuditStatusTransitionService.transitionTo(auditCase, REVIEWING_DOCUMENTS))
                .isInstanceOf(AuditStatusTransitionNotAllowedException.class);
    }

    @Test
    void transitionTo_whenPlanningToReviewingDocumentsWithAuditOnInThePast_thenThrows() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.auditOn(LocalDate.now().minusDays(1)));

        assertThatThrownBy(() -> AuditStatusTransitionService.transitionTo(auditCase, REVIEWING_DOCUMENTS))
                .isInstanceOf(AuditStatusTransitionNotAllowedException.class);
    }

    @Test
    void transitionTo_whenReviewingDocumentsToAuditOngoingWithFutureAuditOn_thenSucceeds() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.status(REVIEWING_DOCUMENTS).auditOn(LocalDate.now().plusDays(5))
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_SUBMITTED)));

        AuditStatusTransitionService.transitionTo(auditCase, AUDIT_ONGOING);

        assertThat(auditCase.getStatus()).isEqualTo(AUDIT_ONGOING);
    }

    @Test
    void transitionTo_whenReviewingDocumentsToAuditOngoingWithoutAuditOn_thenThrows() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.status(REVIEWING_DOCUMENTS));

        assertThatThrownBy(() -> AuditStatusTransitionService.transitionTo(auditCase, AUDIT_ONGOING))
                .isInstanceOf(AuditStatusTransitionNotAllowedException.class);
    }

    @Test
    void transitionTo_whenReviewingDocumentsToAuditOngoingWithAuditOnInThePast_thenThrows() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.status(REVIEWING_DOCUMENTS).auditOn(LocalDate.now().minusDays(1)));

        assertThatThrownBy(() -> AuditStatusTransitionService.transitionTo(auditCase, AUDIT_ONGOING))
                .isInstanceOf(AuditStatusTransitionNotAllowedException.class);
    }

    @Test
    void transitionTo_whenAuditOngoingToClosed_thenSucceeds() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.status(AUDIT_ONGOING).auditOn(LocalDate.now().plusDays(5))
                        .reportUploaded(true)
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.COMPLETE)));

        AuditStatusTransitionService.transitionTo(auditCase, CLOSED);

        assertThat(auditCase.getStatus()).isEqualTo(CLOSED);
    }

    @Test
    void transitionTo_whenAuditOngoingToClosedWithoutReportUploaded_thenThrows() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.status(AUDIT_ONGOING)
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.COMPLETE)));

        assertThatThrownBy(() -> AuditStatusTransitionService.transitionTo(auditCase, CLOSED))
                .isInstanceOf(AuditStatusTransitionNotAllowedException.class);
    }

    @Test
    void transitionTo_whenReviewingDocumentsToAuditOngoingWithDocumentsRequired_thenThrows() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.status(REVIEWING_DOCUMENTS).auditOn(LocalDate.now().plusDays(5))
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_REQUIRED)));

        assertThatThrownBy(() -> AuditStatusTransitionService.transitionTo(auditCase, AUDIT_ONGOING))
                .isInstanceOf(AuditStatusTransitionNotAllowedException.class);
    }

    @ParameterizedTest
    @EnumSource(value = AuditStatus.class, names = {"PLANNING", "REVIEWING_DOCUMENTS", "AUDIT_ONGOING"})
    void transitionTo_whenCancelingWithSchedulingSet_thenSucceeds(final AuditStatus sourceStatus) {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.status(sourceStatus).scheduling(AuditSchedulingGenerator.generate()));

        AuditStatusTransitionService.transitionTo(auditCase, CANCELED);

        assertThat(auditCase.getStatus()).isEqualTo(CANCELED);
    }
}
