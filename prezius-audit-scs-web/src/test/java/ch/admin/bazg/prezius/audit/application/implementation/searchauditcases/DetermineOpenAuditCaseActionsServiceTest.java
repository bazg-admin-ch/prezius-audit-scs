package ch.admin.bazg.prezius.audit.application.implementation.searchauditcases;

import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReviewGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditSchedulingGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOverviewAction;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DetermineOpenAuditCaseActionsServiceTest {

    private final DetermineOpenAuditCaseActionsService serviceUnderTest =
            new DetermineOpenAuditCaseActionsService();

    @Test
    void givenUnscheduledPlanningCaseAndEmployee_whenDeterminingActions_thenScheduleActionIsReturned() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate();

        final List<DetermineOpenAuditCaseActionsService.OpenAction> actions =
                serviceUnderTest.determine(auditCase, ActorType.EMPLOYEE_EMK);

        assertThat(actions).containsExactly(new DetermineOpenAuditCaseActionsService.OpenAction(
                AuditOverviewAction.SCHEDULE_AUDIT,
                ActorType.EMPLOYEE_EMK));
    }

    @Test
    void givenProposedDatesAwaitingEmployee_whenDeterminingActions_thenConfirmActionIsReturned() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .scheduling(AuditSchedulingGenerator.generate(schedulingBuilder -> schedulingBuilder
                        .status(SchedulingStatus.AWAITING_EMK_CONFIRMATION))));

        final List<DetermineOpenAuditCaseActionsService.OpenAction> actions =
                serviceUnderTest.determine(auditCase, ActorType.EMPLOYEE_EMK);

        assertThat(actions).containsExactly(new DetermineOpenAuditCaseActionsService.OpenAction(
                AuditOverviewAction.CONFIRM_PROPOSED_DATES,
                ActorType.EMPLOYEE_EMK));
    }

    @Test
    void givenDateRequestAwaitingBusinessPartner_whenDeterminingActions_thenRespondActionIsReturned() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .scheduling(AuditSchedulingGenerator.generate(schedulingBuilder -> schedulingBuilder
                        .status(SchedulingStatus.AWAITING_BP_RESPONSE))));

        final List<DetermineOpenAuditCaseActionsService.OpenAction> actions =
                serviceUnderTest.determine(auditCase, ActorType.BUSINESS_PARTNER);

        assertThat(actions).containsExactly(new DetermineOpenAuditCaseActionsService.OpenAction(
                AuditOverviewAction.RESPOND_TO_DATE_REQUEST,
                ActorType.BUSINESS_PARTNER));
    }

    @Test
    void givenEmployeeAction_whenBusinessPartnerIsResponsible_thenNoActionIsReturned() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .scheduling(AuditSchedulingGenerator.generate(schedulingBuilder -> schedulingBuilder
                        .status(SchedulingStatus.AWAITING_BP_RESPONSE))));

        assertThat(serviceUnderTest.determine(auditCase, ActorType.EMPLOYEE_EMK)).isEmpty();
    }

    @Test
    void givenScheduledOrClosedCase_whenDeterminingActions_thenNoActionIsReturned() {
        final ManualAuditCase scheduledCase = ManualAuditCaseGenerator.generate(builder -> builder
                .auditOn(LocalDate.now().plusDays(1)));
        final ManualAuditCase closedCase = ManualAuditCaseGenerator.generate(builder -> builder
                .status(AuditStatus.CLOSED));

        assertThat(serviceUnderTest.determine(scheduledCase, ActorType.EMPLOYEE_EMK)).isEmpty();
        assertThat(serviceUnderTest.determine(closedCase, ActorType.EMPLOYEE_EMK)).isEmpty();
    }

    @Test
    void givenDocumentsRequiredAndBusinessPartner_whenDeterminingActions_thenUploadActionIsReturned() {
        final ManualAuditCase auditCase = reviewingCase(DocumentReviewStatus.DOCUMENTS_REQUIRED);

        assertThat(serviceUnderTest.determine(auditCase, ActorType.BUSINESS_PARTNER)).containsExactly(
                new DetermineOpenAuditCaseActionsService.OpenAction(
                        AuditOverviewAction.UPLOAD_DOCUMENTS, ActorType.BUSINESS_PARTNER));
    }

    @Test
    void givenDocumentsRequiredAndEmployee_whenDeterminingActions_thenNoActionIsReturned() {
        final ManualAuditCase auditCase = reviewingCase(DocumentReviewStatus.DOCUMENTS_REQUIRED);

        assertThat(serviceUnderTest.determine(auditCase, ActorType.EMPLOYEE_EMK)).isEmpty();
    }

    @Test
    void givenDocumentsSubmittedAndEmployee_whenDeterminingActions_thenReviewActionIsReturned() {
        final ManualAuditCase auditCase = reviewingCase(DocumentReviewStatus.DOCUMENTS_SUBMITTED);

        assertThat(serviceUnderTest.determine(auditCase, ActorType.EMPLOYEE_EMK)).containsExactly(
                new DetermineOpenAuditCaseActionsService.OpenAction(
                        AuditOverviewAction.REVIEW_DOCUMENTS, ActorType.EMPLOYEE_EMK));
    }

    @Test
    void givenDocumentsSubmittedAndBusinessPartner_whenDeterminingActions_thenNoActionIsReturned() {
        final ManualAuditCase auditCase = reviewingCase(DocumentReviewStatus.DOCUMENTS_SUBMITTED);

        assertThat(serviceUnderTest.determine(auditCase, ActorType.BUSINESS_PARTNER)).isEmpty();
    }

    @Test
    void givenDocumentsCompleteInReviewing_whenDeterminingActions_thenNoActionIsReturned() {
        final ManualAuditCase auditCase = reviewingCase(DocumentReviewStatus.COMPLETE);

        assertThat(serviceUnderTest.determine(auditCase, ActorType.EMPLOYEE_EMK)).isEmpty();
        assertThat(serviceUnderTest.determine(auditCase, ActorType.BUSINESS_PARTNER)).isEmpty();
    }

    @Test
    void givenDocumentsRequiredInPlanning_whenDeterminingActions_thenNoUploadActionIsReturned() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(builder -> builder
                .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_REQUIRED)));

        assertThat(serviceUnderTest.determine(auditCase, ActorType.BUSINESS_PARTNER)).isEmpty();
    }

    private static ManualAuditCase reviewingCase(final DocumentReviewStatus status) {
        return ManualAuditCaseGenerator.generate(builder -> builder
                .status(AuditStatus.AUDIT_ONGOING)
                .auditOn(LocalDate.now().plusDays(3))
                .documentReview(AuditDocumentReviewGenerator.generate(status)));
    }
}
