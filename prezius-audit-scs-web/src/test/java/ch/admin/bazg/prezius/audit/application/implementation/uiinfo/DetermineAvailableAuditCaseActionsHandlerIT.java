package ch.admin.bazg.prezius.audit.application.implementation.uiinfo;

import ch.admin.bazg.prezius.audit.application.ports.common.AuditCaseAuthorizationServiceInput;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.DetermineAvailableAuditCaseActionsUseCase;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReview;
import ch.admin.bazg.prezius.audit.domain.persisted.UploadedFile;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditSchedulingGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReviewGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.CANCEL_AUDIT;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.CLOSE_AUDIT;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.CONFIRM_AUDIT_DATE;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.DELETE_MANUAL_AUDIT_CASE;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.PROPOSE_AUDIT_DATES;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.REQUEST_DOCUMENTS;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.REVIEW_AUDIT_REQUEST;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.SCHEDULE_AUDIT;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.START_AUDIT;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.UPDATE_AUDIT_DATE;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.SUBMIT_AUDIT_DOCUMENTS;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditActionKey.VIEW_DOCUMENTS;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.AUDIT_ONGOING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.CANCELED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.CLOSED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.PLANNING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus.REVIEWING_DOCUMENTS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class DetermineAvailableAuditCaseActionsHandlerIT extends ITBase {

    private final DetermineAvailableAuditCaseActionsHandler handlerUnderTest;
    private final AuditCaseRepository auditCaseRepository;
    private final BusinessPartnerRepository businessPartnerRepository;

    private BusinessPartner businessPartner;

    @BeforeEach
    void setUp() {
        businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
    }

    @Test
    void givenUnscheduledPlanningCase_whenEmployeeRequestsActions_thenOmitsConfirmAuditDate() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner)));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions = actionsFor(
                auditCase,
                ActorType.EMPLOYEE_EMK,
                null);

        assertThat(actions).containsExactly(
                item(SCHEDULE_AUDIT, true, false),
                item(DELETE_MANUAL_AUDIT_CASE, true, false),
                item(CANCEL_AUDIT, true, false));
    }

    @Test
    void givenReviewingCaseAwaitingEmkConfirmation_whenEmployeeRequestsActions_thenReturnsSchedulingAndDeferredDocumentActions() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .status(REVIEWING_DOCUMENTS)
                        .scheduling(AuditSchedulingGenerator.generate(schedulingBuilder -> schedulingBuilder
                                .status(SchedulingStatus.AWAITING_EMK_CONFIRMATION)))));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions = actionsFor(
                auditCase,
                ActorType.EMPLOYEE_EMK,
                null);

        assertThat(actions).containsExactly(
                item(SCHEDULE_AUDIT, true, false),
                item(CONFIRM_AUDIT_DATE, true, true),
                item(START_AUDIT, false, false),
                item(CANCEL_AUDIT, true, false),
                item(VIEW_DOCUMENTS, true, false),
                item(REQUEST_DOCUMENTS, false, false));
    }

    @Test
    void givenReviewingCaseWithAuditDate_whenEmployeeRequestsActions_thenStartIsEnabled() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .status(REVIEWING_DOCUMENTS)
                        .auditOn(LocalDate.now().plusDays(5))
                        .scheduling(AuditSchedulingGenerator.generate())
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_SUBMITTED))));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions = actionsFor(
                auditCase,
                ActorType.EMPLOYEE_EMK,
                null);

        assertThat(actions).contains(
                item(START_AUDIT, true, false),
                item(CANCEL_AUDIT, true, false));
    }

    @Test
    void givenReviewingCaseWithSubmittedDocuments_whenEmployeeRequestsActions_thenRequestDocumentsIsEnabled() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .status(REVIEWING_DOCUMENTS)
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_SUBMITTED))));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions = actionsFor(
                auditCase,
                ActorType.EMPLOYEE_EMK,
                null);

        assertThat(actions).contains(item(REQUEST_DOCUMENTS, true, false));
    }

    @Test
    void givenOngoingCaseWithSubmittedDocuments_whenEmployeeRequestsActions_thenRequestDocumentsIsEnabled() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .status(AUDIT_ONGOING)
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_SUBMITTED))));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions = actionsFor(
                auditCase,
                ActorType.EMPLOYEE_EMK,
                null);

        assertThat(actions).contains(item(REQUEST_DOCUMENTS, true, false));
    }

    @Test
    void givenReviewingCaseWithDocumentsRequired_whenEmployeeRequestsActions_thenRequestDocumentsIsDisabled() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .status(REVIEWING_DOCUMENTS)
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_REQUIRED))));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions = actionsFor(
                auditCase,
                ActorType.EMPLOYEE_EMK,
                null);

        assertThat(actions).contains(item(REQUEST_DOCUMENTS, false, false));
    }

    @Test
    void givenOngoingCaseWithDocumentsRequired_whenEmployeeRequestsActions_thenRequestDocumentsIsDisabled() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .status(AUDIT_ONGOING)
                        .documentReview(AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_REQUIRED))));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions = actionsFor(
                auditCase,
                ActorType.EMPLOYEE_EMK,
                null);

        assertThat(actions).contains(item(REQUEST_DOCUMENTS, false, false));
    }

    @Test
    void givenOngoingCaseWithoutScheduling_whenEmployeeRequestsActions_thenReturnsOngoingMatrix() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner).status(AUDIT_ONGOING)));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions = actionsFor(
                auditCase,
                ActorType.EMPLOYEE_EMK,
                null);

        assertThat(actions).containsExactly(
                item(UPDATE_AUDIT_DATE, true, false),
                item(CLOSE_AUDIT, false, false),
                item(CANCEL_AUDIT, true, false),
                item(VIEW_DOCUMENTS, true, false),
                item(REQUEST_DOCUMENTS, false, false));
    }

    @Test
    void given_ongoing_case_when_business_partner_requests_actions_then_does_not_offer_close() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner).status(AUDIT_ONGOING)));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions = actionsFor(
                auditCase,
                ActorType.BUSINESS_PARTNER,
                businessPartner.getId());

        assertThat(actions).containsExactly(
                item(SUBMIT_AUDIT_DOCUMENTS, false, true),
                item(VIEW_DOCUMENTS, true, false));
    }

    @Test
    void givenDocumentsRequiredWithNewUpload_whenBusinessPartnerRequestsActions_thenSubmitIsEnabledAndPrimary() {
        final ManualAuditCase auditCase = storeWithDocumentsRequired(AuditStatus.REVIEWING_DOCUMENTS, LocalDateTime.now());

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions =
                actionsFor(auditCase, ActorType.BUSINESS_PARTNER, businessPartner.getId());

        assertThat(actions).contains(item(SUBMIT_AUDIT_DOCUMENTS, true, true));
    }

    @Test
    void givenDocumentsRequiredWithOnlyOlderUploads_whenBusinessPartnerRequestsActions_thenSubmitIsDisabled() {
        final ManualAuditCase auditCase =
                storeWithDocumentsRequired(AuditStatus.REVIEWING_DOCUMENTS, LocalDateTime.now().minusDays(1));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions =
                actionsFor(auditCase, ActorType.BUSINESS_PARTNER, businessPartner.getId());

        assertThat(actions).contains(item(SUBMIT_AUDIT_DOCUMENTS, false, true));
    }

    @Test
    void givenOngoingCaseWithDocumentsRequired_whenBusinessPartnerRequestsActions_thenOffersSubmitAndViewDocuments() {
        final ManualAuditCase auditCase = storeWithDocumentsRequired(AuditStatus.AUDIT_ONGOING, LocalDateTime.now());

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions =
                actionsFor(auditCase, ActorType.BUSINESS_PARTNER, businessPartner.getId());

        assertThat(actions).containsExactly(
                item(SUBMIT_AUDIT_DOCUMENTS, true, true),
                item(VIEW_DOCUMENTS, true, false));
    }

    @Test
    void givenSubmitAndReviewAuditRequestApply_whenBusinessPartnerRequestsActions_thenOnlyReviewRequestIsOffered() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(businessPartner)
                .status(AuditStatus.REVIEWING_DOCUMENTS)
                .scheduling(AuditSchedulingGenerator.generate(schedulingBuilder -> schedulingBuilder
                        .mode(SchedulingMode.BINDING_REQUEST)
                        .status(SchedulingStatus.AWAITING_BP_RESPONSE)))
                .documentReview(documentsRequiredReview(LocalDateTime.now()))));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions =
                actionsFor(auditCase, ActorType.BUSINESS_PARTNER, businessPartner.getId());

        assertThat(actions).containsExactly(
                item(REVIEW_AUDIT_REQUEST, true, true),
                item(VIEW_DOCUMENTS, true, false));
    }

    @Test
    void givenDocumentsRequiredWithNewUpload_whenEmployeeRequestsActions_thenSubmitIsNotOffered() {
        final ManualAuditCase auditCase = storeWithDocumentsRequired(AuditStatus.REVIEWING_DOCUMENTS, LocalDateTime.now());

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions =
                actionsFor(auditCase, ActorType.EMPLOYEE_EMK, null);

        assertThat(actions).noneMatch(action -> action.key() == SUBMIT_AUDIT_DOCUMENTS);
    }

    @Test
    void givenTerminalCase_whenEmployeeRequestsActions_thenReturnsOnlyDisabledDocumentAction() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner).status(CLOSED)));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions = actionsFor(
                auditCase,
                ActorType.EMPLOYEE_EMK,
                null);

        assertThat(actions).containsExactly(item(VIEW_DOCUMENTS, true, false));
    }

    @Test
    void givenCanceledCase_whenBusinessPartnerRequestsActions_thenReturnsOnlyDisabledDocumentAction() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner).status(CANCELED)));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions = actionsFor(
                auditCase,
                ActorType.BUSINESS_PARTNER,
                businessPartner.getId());

        assertThat(actions).containsExactly(item(VIEW_DOCUMENTS, true, false));
    }

    @Test
    void givenApplicationOriginPlanningCase_whenEmployeeRequestsActions_thenDeleteIsOmittedAndCancelIsEnabled() {
        final ApplicationAuditCase auditCase = auditCaseRepository.save(ApplicationAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner)));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions = actionsFor(
                auditCase,
                ActorType.EMPLOYEE_EMK,
                null);

        assertThat(actions).extracting(DetermineAvailableAuditCaseActionsUseCase.ActionItem::key)
                .doesNotContain(DELETE_MANUAL_AUDIT_CASE);
        assertThat(actions).contains(item(CANCEL_AUDIT, true, false));
    }

    @Test
    void givenDateRangeSchedulingAwaitingBusinessPartner_whenBusinessPartnerRequestsActions_thenProposeDatesIsPrimary() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .scheduling(AuditSchedulingGenerator.generate(schedulingBuilder -> schedulingBuilder
                                .mode(SchedulingMode.DATE_RANGE)
                                .status(SchedulingStatus.AWAITING_BP_RESPONSE)))));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions = actionsFor(
                auditCase,
                ActorType.BUSINESS_PARTNER,
                businessPartner.getId());

        assertThat(actions).containsExactly(item(PROPOSE_AUDIT_DATES, true, true));
    }

    @Test
    void givenBindingSchedulingAwaitingBusinessPartner_whenBusinessPartnerRequestsActions_thenReviewRequestIsPrimary() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .scheduling(AuditSchedulingGenerator.generate(schedulingBuilder -> schedulingBuilder
                                .mode(SchedulingMode.BINDING_REQUEST)
                                .status(SchedulingStatus.AWAITING_BP_RESPONSE)))));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions = actionsFor(
                auditCase,
                ActorType.BUSINESS_PARTNER,
                businessPartner.getId());

        assertThat(actions).containsExactly(item(REVIEW_AUDIT_REQUEST, true, true));
    }

    @Test
    void givenDateRangeSchedulingAwaitingEmkConfirmation_whenBusinessPartnerRequestsActions_thenOffersDisabledSubmitAndViewDocuments() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .status(REVIEWING_DOCUMENTS)
                        .scheduling(AuditSchedulingGenerator.generate(schedulingBuilder -> schedulingBuilder
                                .status(SchedulingStatus.AWAITING_EMK_CONFIRMATION)))));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions = actionsFor(
                auditCase,
                ActorType.BUSINESS_PARTNER,
                businessPartner.getId());

        assertThat(actions).containsExactly(
                item(SUBMIT_AUDIT_DOCUMENTS, false, true),
                item(VIEW_DOCUMENTS, true, false));
    }

    @Test
    void givenBindingSchedulingAwaitingEmkConfirmation_whenBusinessPartnerRequestsActions_thenOffersDisabledSubmitAndViewDocuments() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .status(REVIEWING_DOCUMENTS)
                        .scheduling(AuditSchedulingGenerator.generate(schedulingBuilder -> schedulingBuilder
                                .mode(SchedulingMode.BINDING_REQUEST)
                                .status(SchedulingStatus.AWAITING_EMK_CONFIRMATION)))));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions = actionsFor(
                auditCase,
                ActorType.BUSINESS_PARTNER,
                businessPartner.getId());

        assertThat(actions).containsExactly(
                item(SUBMIT_AUDIT_DOCUMENTS, false, true),
                item(VIEW_DOCUMENTS, true, false));
    }

    @Test
    void givenPlanningCaseAwaitingEmkConfirmation_whenEmployeeRequestsActions_thenConfirmAuditDateIsEnabledAndPrimary() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .scheduling(AuditSchedulingGenerator.generate(schedulingBuilder -> schedulingBuilder
                                .status(SchedulingStatus.AWAITING_EMK_CONFIRMATION)))));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions = actionsFor(
                auditCase,
                ActorType.EMPLOYEE_EMK,
                null);

        assertThat(actions).contains(item(CONFIRM_AUDIT_DATE, true, true));
    }

    @Test
    void givenReviewingCaseAwaitingBusinessPartnerResponse_whenEmployeeRequestsActions_thenConfirmAuditDateIsOmitted() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .status(REVIEWING_DOCUMENTS)
                        .scheduling(AuditSchedulingGenerator.generate(schedulingBuilder -> schedulingBuilder
                                .status(SchedulingStatus.AWAITING_BP_RESPONSE)))));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions = actionsFor(
                auditCase,
                ActorType.EMPLOYEE_EMK,
                null);

        assertThat(actions).extracting(DetermineAvailableAuditCaseActionsUseCase.ActionItem::key)
                .doesNotContain(CONFIRM_AUDIT_DATE);
    }

    @Test
    void givenUnscheduledPlanningCase_whenBusinessPartnerRequestsActions_thenNoActionsAreReturned() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner)));

        final List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actions = actionsFor(
                auditCase,
                ActorType.BUSINESS_PARTNER,
                businessPartner.getId());

        assertThat(actions).isEmpty();
    }

    @Test
    void givenStoredAuditCase_whenDifferentBusinessPartnerRequestsActions_thenThrowsAccessDenied() {
        final ManualAuditCase auditCase = store(ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner)));

        assertThatThrownBy(() -> handlerUnderTest.process(new AuditCaseAuthorizationServiceInput(
                auditCase.getId(),
                ActorType.BUSINESS_PARTNER,
                "other-business-partner")))
                .isInstanceOf(AuditCaseNotOwnedByBusinessPartnerException.class);
    }

    @Test
    void givenUnknownAuditCaseId_whenRequestingActions_thenThrowsNotFound() {
        assertThatThrownBy(() -> handlerUnderTest.process(new AuditCaseAuthorizationServiceInput(
                UUID.randomUUID(),
                ActorType.EMPLOYEE_EMK,
                null)))
                .isInstanceOf(AuditCaseNotFoundException.class);
    }

    private List<DetermineAvailableAuditCaseActionsUseCase.ActionItem> actionsFor(
            final AuditCase auditCase,
            final ActorType actorType,
            final String allowedBusinessPartnerId) {
        return handlerUnderTest.process(new AuditCaseAuthorizationServiceInput(
                auditCase.getId(),
                actorType,
                allowedBusinessPartnerId)).actions();
    }

    private ManualAuditCase store(final ManualAuditCase auditCase) {
        return auditCaseRepository.save(auditCase);
    }

    private ManualAuditCase storeWithDocumentsRequired(final AuditStatus status, final LocalDateTime uploadedAt) {
        return store(ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(businessPartner)
                .status(status)
                .documentReview(documentsRequiredReview(uploadedAt))));
    }

    private static AuditDocumentReview documentsRequiredReview(final LocalDateTime uploadedAt) {
        return AuditDocumentReviewGenerator.generate(DocumentReviewStatus.DOCUMENTS_REQUIRED, review -> review
                .lastRequestedAt(ZonedDateTime.now().minusHours(1))
                .uploadedFiles(new ArrayList<>(List.of(new UploadedFile(UUID.randomUUID(), "proof.pdf", uploadedAt)))));
    }

    private DetermineAvailableAuditCaseActionsUseCase.ActionItem item(
            final AuditActionKey key,
            final boolean enabled,
            final boolean primary) {
        return new DetermineAvailableAuditCaseActionsUseCase.ActionItem(key, enabled, primary);
    }
}
