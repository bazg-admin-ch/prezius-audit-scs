package ch.admin.bazg.prezius.audit.adapter.out.jpa;

import ch.admin.bazg.prezius.audit.application.ports.out.persistence.SearchAuditCasesPort;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditDocumentReviewGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditSchedulingGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.UploadedFile;
import ch.admin.bazg.prezius.audit.domain.valueobject.DocumentReviewStatus;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.LegalBasis;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import org.springframework.data.domain.Page;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class AuditCaseJpaAdapterIT extends ITBase {

    private final AuditCaseJpaAdapter adapterUnderTest;
    private final BusinessPartnerRepository businessPartnerRepository;
    private final AuditCaseRepository auditCaseRepository;

    private BusinessPartner businessPartner;

    @BeforeEach
    void setUp() {
        businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
    }

    @Test
    void save_whenManualAuditCaseIsCreated_thenBusinessIdFollowsEmkOrderIdNomenclature() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner));

        adapterUnderTest.store(manualAuditCase);

        assertThat(manualAuditCase.getBusinessId()).matches("\\d{6}-PMAC-00-\\d{6}");
    }

    @Test
    void save_whenApplicationAuditCaseIsCreated_thenBusinessIdFollowsEmkOrderIdNomenclature() {
        final ApplicationAuditCase applicationAuditCase = ApplicationAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner));

        adapterUnderTest.store(applicationAuditCase);

        assertThat(applicationAuditCase.getBusinessId()).matches("\\d{6}-PMAC-00-\\d{6}");
    }

    @Test
    void store_whenDocumentReviewIsPersistedAndReloaded_thenAllFieldsArePreserved() {
        final ZonedDateTime lastRequestedAt = ZonedDateTime.now().withNano(0);
        final UploadedFile uploadedFile = new UploadedFile(UUID.randomUUID(), "proof.pdf", LocalDateTime.now().withNano(0));
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner)
                        .reportUploaded(true)
                        .documentReview(AuditDocumentReviewGenerator.generate(
                                DocumentReviewStatus.DOCUMENTS_SUBMITTED,
                                reviewBuilder -> reviewBuilder
                                        .lastRequestedAt(lastRequestedAt)
                                        .lastRequestRemark("please resubmit")
                                        .flaggedFileNames(List.of("a.pdf", "b.pdf"))
                                        .uploadedFiles(List.of(uploadedFile)))));

        adapterUnderTest.store(manualAuditCase);
        final AuditCase reloaded = adapterUnderTest.getById(manualAuditCase.getId()).orElseThrow();

        assertThat(reloaded.isReportUploaded()).isTrue();
        assertThat(reloaded.getDocumentReview().getStatus()).isEqualTo(DocumentReviewStatus.DOCUMENTS_SUBMITTED);
        assertThat(reloaded.getDocumentReview().getLastRequestRemark()).isEqualTo("please resubmit");
        assertThat(reloaded.getDocumentReview().getFlaggedFileNames()).containsExactlyInAnyOrder("a.pdf", "b.pdf");
        assertThat(reloaded.getDocumentReview().getUploadedFiles())
                .extracting(UploadedFile::getFileId, UploadedFile::getFileName)
                .containsExactly(tuple(uploadedFile.getFileId(), "proof.pdf"));
    }

    @Test
    void store_whenNoDocumentReview_thenReloadedDocumentReviewIsNull() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner));

        adapterUnderTest.store(manualAuditCase);
        final AuditCase reloaded = adapterUnderTest.getById(manualAuditCase.getId()).orElseThrow();

        assertThat(reloaded.getDocumentReview()).isNull();
    }

    @Test
    void store_whenApplicationAuditCaseIsPersistedAndReloaded_thenAllFieldsArePreserved() {
        final UUID applicationId = UUID.randomUUID();
        final String applicationBusinessId = "application-business-id";
        final LocalDate subjectRegistrationExpiresOn = LocalDate.of(2027, 2, 28);
        final LocalDateTime createdAt = LocalDateTime.of(2026, 8, 31, 10, 15);
        final LocalDateTime modifiedAt = LocalDateTime.of(2026, 8, 31, 10, 30);
        final List<LocalDate> proposedAuditDates = List.of(
                LocalDate.of(2026, 9, 15),
                LocalDate.of(2026, 9, 16));
        final List<LocalDate> expectedReloadedProposedAuditDates = List.of(
                LocalDate.of(2026, 9, 16),
                LocalDate.of(2026, 9, 15));
        final ApplicationAuditCase applicationAuditCase = ApplicationAuditCase.createNew(
                applicationId,
                applicationBusinessId,
                MarkType.MELTERS_MARK,
                ApplicationType.RENEWAL,
                subjectRegistrationExpiresOn,
                businessPartner).toBuilder()
                .auditOn(LocalDate.of(2026, 10, 15))
                .auditDurationInDays(new BigDecimal("2.5"))
                .scheduling(AuditSchedulingGenerator.generate(
                        builder -> builder
                                .mode(SchedulingMode.BINDING_REQUEST)
                                .status(SchedulingStatus.AWAITING_EMK_CONFIRMATION)
                                .proposedAuditDates(proposedAuditDates)
                                .requestedRangeStartOn(LocalDate.of(2026, 9, 15))
                                .requestedRangeEndOn(LocalDate.of(2026, 9, 30))
                                .requestedAuditOn(LocalDate.of(2026, 10, 15))
                                .messageToBp("Please confirm the proposed audit date.")))
                .cancelReason("No longer required")
                .canceledAt(LocalDateTime.of(2026, 8, 31, 11, 0))
                .startedAt(LocalDateTime.of(2026, 8, 31, 11, 15))
                .closedAt(LocalDateTime.of(2026, 8, 31, 11, 30))
                .createdAt(createdAt)
                .modifiedAt(modifiedAt)
                .auditDateReminderRequired(true)
                .auditDateReminderSentAt(LocalDateTime.of(2026, 8, 31, 10, 45))
                .build();

        adapterUnderTest.store(applicationAuditCase);

        final ApplicationAuditCase reloaded = (ApplicationAuditCase) adapterUnderTest.getById(applicationAuditCase.getId()).orElseThrow();
        assertAuditCaseWasPersisted(applicationAuditCase, reloaded, "businessPartner", "scheduling.proposedAuditDates");
        assertThat(reloaded.getScheduling().getProposedAuditDates())
                .containsExactlyElementsOf(expectedReloadedProposedAuditDates);
        assertThat(reloaded.getApplicationId()).isEqualTo(applicationId);
        assertThat(reloaded.getApplicationBusinessId()).isEqualTo(applicationBusinessId);
        assertThat(reloaded.getApplicationType()).isEqualTo(ApplicationType.RENEWAL);
        assertThat(reloaded.getRegistrationDetailType()).isEqualTo(MarkType.MELTERS_MARK);
        assertThat(reloaded.getSubjectRegistrationExpiresOn()).isEqualTo(subjectRegistrationExpiresOn);
    }

    @Test
    void store_whenManualAuditCaseIsPersistedAndReloaded_thenAllFieldsArePreserved() {
        final LocalDateTime createdAt = LocalDateTime.of(2026, 8, 31, 12, 15);
        final LocalDateTime modifiedAt = LocalDateTime.of(2026, 8, 31, 12, 30);
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder
                        .legalBasis(LegalBasis.GWG)
                        .status(AuditStatus.AUDIT_ONGOING)
                        .businessPartner(businessPartner)
                        .auditOn(LocalDate.of(2026, 10, 20))
                        .auditDurationInDays(new BigDecimal("3.75"))
                        .scheduling(AuditSchedulingGenerator.generate(
                                schedulingBuilder -> schedulingBuilder
                                        .mode(SchedulingMode.BINDING_REQUEST)
                                        .status(SchedulingStatus.AWAITING_BP_RESPONSE)
                                        .proposedAuditDates(List.of(LocalDate.of(2026, 9, 20)))
                                        .requestedRangeStartOn(LocalDate.of(2026, 9, 20))
                                        .requestedRangeEndOn(LocalDate.of(2026, 10, 10))
                                        .requestedAuditOn(LocalDate.of(2026, 10, 20))
                                        .messageToBp("Please propose an audit date.")))
                        .cancelReason("Audit cancelled by the business partner")
                        .canceledAt(LocalDateTime.of(2026, 8, 31, 13, 0))
                        .startedAt(LocalDateTime.of(2026, 8, 31, 13, 15))
                        .closedAt(LocalDateTime.of(2026, 8, 31, 13, 30))
                        .createdAt(createdAt)
                        .modifiedAt(modifiedAt)
                        .auditDateReminderRequired(true)
                        .auditDateReminderSentAt(LocalDateTime.of(2026, 8, 31, 12, 45)));

        adapterUnderTest.store(manualAuditCase);

        final AuditCase reloaded = adapterUnderTest.getById(manualAuditCase.getId()).orElseThrow();
        assertAuditCaseWasPersisted(manualAuditCase, reloaded);
        assertThat(reloaded).isInstanceOf(ManualAuditCase.class);
        assertThat(reloaded.getOrigin()).isEqualTo(AuditOrigin.MANUAL);
    }

    @Test
    void save_whenAuditCaseHasEmbeddedScheduling_thenSchedulingStatusIsStoredInDedicatedColumnDistinctFromAuditCaseStatus() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner)
                        .status(AuditStatus.PLANNING)
                        .scheduling(AuditSchedulingGenerator.generate(
                                schedulingBuilder -> schedulingBuilder.status(SchedulingStatus.AWAITING_EMK_CONFIRMATION))));

        adapterUnderTest.store(manualAuditCase);

        final ManualAuditCase reloaded = (ManualAuditCase) auditCaseRepository.findById(manualAuditCase.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(AuditStatus.PLANNING);
        assertThat(reloaded.getScheduling().getStatus()).isEqualTo(SchedulingStatus.AWAITING_EMK_CONFIRMATION);
    }

    @Test
    void save_whenAuditCaseHasNoScheduling_thenSchedulingIsNullAfterReload() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner));

        adapterUnderTest.store(manualAuditCase);

        final Optional<AuditCase> reloaded = adapterUnderTest.getById(manualAuditCase.getId());
        assertThat(reloaded).isPresent();
        assertThat(reloaded.get().getScheduling()).isNull();
    }

    @Test
    void getById_whenAuditCaseIsLoaded_thenBusinessPartnerIsInitializedForDetailMapping() {
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner));
        adapterUnderTest.store(manualAuditCase);

        final AuditCase reloaded = adapterUnderTest.getById(manualAuditCase.getId()).orElseThrow();

        assertThat(reloaded.getBusinessPartner().getName()).isEqualTo(businessPartner.getName());
    }

    @Test
    void search_whenFilteringByCombinedAuditOrigins_thenMatchesManualAndApplicationCases() {
        final ApplicationAuditCase applicationAuditCase = ApplicationAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .applicationType(ApplicationType.NEW_REGISTRATION)
                        .registrationDetailType(LicenceType.MELTERS_LICENCE));
        final ManualAuditCase manualAuditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner));
        final ApplicationAuditCase renewalAuditCase = ApplicationAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .applicationType(ApplicationType.RENEWAL)
                        .registrationDetailType(LicenceType.MELTERS_LICENCE));
        adapterUnderTest.store(applicationAuditCase);
        adapterUnderTest.store(manualAuditCase);
        adapterUnderTest.store(renewalAuditCase);

        final Page<AuditCase> result = adapterUnderTest.search(builder -> builder
                .auditOrigins(List.of(
                        new SearchAuditCasesPort.AuditOriginFilter(
                                AuditOrigin.MANUAL,
                                null,
                                null),
                        new SearchAuditCasesPort.AuditOriginFilter(
                                AuditOrigin.APPLICATION,
                                ApplicationType.NEW_REGISTRATION.name(),
                                "MELTERS_LICENCE")))
                .pageIndex(0)
                .pageSize(10));

        assertThat(result.getContent()).extracting(AuditCase::getId)
                .containsExactlyInAnyOrder(manualAuditCase.getId(), applicationAuditCase.getId());
    }

    @Test
    void givenApplicationMarkAndLicenceCases_whenFilteringByOrigin_thenMatchesOnlySelectedApplicationCombination() {
        final ApplicationAuditCase deletionAssayersMark = ApplicationAuditCaseGenerator.generate(builder -> builder
                .businessPartner(businessPartner)
                .applicationType(ApplicationType.DELETION)
                .registrationDetailType(MarkType.ASSAYERS_MARK));
        final ApplicationAuditCase newRegistrationMeltersMark = ApplicationAuditCaseGenerator.generate(builder -> builder
                .businessPartner(businessPartner)
                .applicationType(ApplicationType.NEW_REGISTRATION)
                .registrationDetailType(MarkType.MELTERS_MARK));
        final ApplicationAuditCase newRegistrationMeltersLicence = ApplicationAuditCaseGenerator.generate(builder -> builder
                .businessPartner(businessPartner)
                .applicationType(ApplicationType.NEW_REGISTRATION)
                .registrationDetailType(LicenceType.MELTERS_LICENCE));
        final ManualAuditCase manualCase = ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner));
        auditCaseRepository.saveAll(List.of(
                deletionAssayersMark, newRegistrationMeltersMark, newRegistrationMeltersLicence, manualCase));

        assertThat(searchByApplicationOrigin(ApplicationType.DELETION, "ASSAYERS_MARK"))
                .containsExactly(deletionAssayersMark.getId());
        assertThat(searchByApplicationOrigin(ApplicationType.NEW_REGISTRATION, "MELTERS_MARK"))
                .containsExactly(newRegistrationMeltersMark.getId());
        assertThat(searchByApplicationOrigin(ApplicationType.NEW_REGISTRATION, "MELTERS_LICENCE"))
                .containsExactly(newRegistrationMeltersLicence.getId());
    }

    private List<UUID> searchByApplicationOrigin(final ApplicationType applicationType, final String registrationDetailType) {
        return adapterUnderTest.search(builder -> builder
                        .auditOrigins(List.of(new SearchAuditCasesPort.AuditOriginFilter(
                                AuditOrigin.APPLICATION, applicationType.name(), registrationDetailType)))
                        .pageIndex(0)
                        .pageSize(10))
                .getContent().stream().map(AuditCase::getId).toList();
    }

    @Test
    void givenLegalBasisAndStatusFilter_whenSearching_thenMatchesOnlySelectedAuditType() {
        final ManualAuditCase emkgPlanningCase = ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .status(AuditStatus.PLANNING));
        final ManualAuditCase gwgPlanningCase = ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .legalBasis(LegalBasis.GWG)
                        .status(AuditStatus.PLANNING));
        final ManualAuditCase gwgClosedCase = ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .legalBasis(LegalBasis.GWG)
                        .status(AuditStatus.CLOSED));
        auditCaseRepository.saveAll(List.of(emkgPlanningCase, gwgPlanningCase, gwgClosedCase));

        final Page<AuditCase> result = adapterUnderTest.search(builder -> builder
                .businessPartnerId(businessPartner.getId())
                .statuses(List.of(AuditStatus.PLANNING))
                .legalBases(List.of(LegalBasis.GWG))
                .pageIndex(0)
                .pageSize(10));

        assertThat(result.getContent()).extracting(AuditCase::getId)
                .containsExactly(gwgPlanningCase.getId());
    }

    @Test
    void search_whenSortingByAuditDate_thenPlacesUnscheduledCasesLast() {
        final ManualAuditCase scheduledCase = ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .auditOn(LocalDate.of(2026, 9, 10)));
        final ManualAuditCase unscheduledCase = ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner));
        adapterUnderTest.store(unscheduledCase);
        adapterUnderTest.store(scheduledCase);

        final Page<AuditCase> result = adapterUnderTest.search(builder -> builder
                .sortColumn("auditOn")
                .sortAscending(true)
                .pageIndex(0)
                .pageSize(10));

        assertThat(result.getContent()).extracting(AuditCase::getId)
                .containsExactly(scheduledCase.getId(), unscheduledCase.getId());
    }

    @Test
    void givenCasesWithAndWithoutPreviousAudit_whenSortingByLastAuditCase_thenUsesDateAndPlacesMissingValuesLast() {
        final BusinessPartner secondBusinessPartner = businessPartnerRepository.save(
                BusinessPartnerGenerator.generate(builder -> builder
                        .id("1000131413")
                        .name("Second Partner")));
        final BusinessPartner thirdBusinessPartner = businessPartnerRepository.save(
                BusinessPartnerGenerator.generate(builder -> builder
                        .id("1000131414")
                        .name("Third Partner")));
        final ManualAuditCase firstPartnerPreviousAudit = ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .status(AuditStatus.CLOSED)
                        .auditOn(LocalDate.of(2026, 1, 1)));
        final ManualAuditCase secondPartnerPreviousAudit = ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(secondBusinessPartner)
                        .status(AuditStatus.CLOSED)
                        .auditOn(LocalDate.of(2026, 2, 1)));
        final ManualAuditCase firstPartnerCurrentAudit = ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner));
        final ManualAuditCase secondPartnerCurrentAudit = ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(secondBusinessPartner));
        final ManualAuditCase thirdPartnerCurrentAudit = ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(thirdBusinessPartner));
        auditCaseRepository.saveAll(List.of(
                firstPartnerPreviousAudit,
                secondPartnerPreviousAudit,
                firstPartnerCurrentAudit,
                secondPartnerCurrentAudit,
                thirdPartnerCurrentAudit));

        final Page<AuditCase> ascendingResult = adapterUnderTest.search(builder -> builder
                .statuses(List.of(AuditStatus.PLANNING))
                .sortColumn("lastAuditCase")
                .sortAscending(true)
                .pageIndex(0)
                .pageSize(10));
        final Page<AuditCase> descendingResult = adapterUnderTest.search(builder -> builder
                .statuses(List.of(AuditStatus.PLANNING))
                .sortColumn("lastAuditCase")
                .sortAscending(false)
                .pageIndex(0)
                .pageSize(10));

        assertThat(ascendingResult.getContent()).extracting(AuditCase::getId)
                .containsExactly(
                        firstPartnerCurrentAudit.getId(),
                        secondPartnerCurrentAudit.getId(),
                        thirdPartnerCurrentAudit.getId());
        assertThat(descendingResult.getContent()).extracting(AuditCase::getId)
                .containsExactly(
                        secondPartnerCurrentAudit.getId(),
                        firstPartnerCurrentAudit.getId(),
                        thirdPartnerCurrentAudit.getId());
    }

    @Test
    void givenCasesWithEmployeeActions_whenSortingByOpenActions_thenOrdersVisibleActionsGloballyAndPlacesMissingValuesLast() {
        final ManualAuditCase scheduleCase = ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner));
        final ManualAuditCase confirmCase = ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .scheduling(AuditSchedulingGenerator.generate(schedulingBuilder -> schedulingBuilder
                                .status(SchedulingStatus.AWAITING_EMK_CONFIRMATION))));
        final ManualAuditCase invisibleBusinessPartnerActionCase = ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .scheduling(AuditSchedulingGenerator.generate(schedulingBuilder -> schedulingBuilder
                                .status(SchedulingStatus.AWAITING_BP_RESPONSE))));
        auditCaseRepository.saveAll(List.of(scheduleCase, confirmCase, invisibleBusinessPartnerActionCase));

        final Page<AuditCase> ascendingFirstPage = adapterUnderTest.search(builder -> builder
                .sortColumn("openActions")
                .sortAscending(true)
                .actorType(ActorType.EMPLOYEE_EMK)
                .pageIndex(0)
                .pageSize(2));
        final Page<AuditCase> ascendingSecondPage = adapterUnderTest.search(builder -> builder
                .sortColumn("openActions")
                .sortAscending(true)
                .actorType(ActorType.EMPLOYEE_EMK)
                .pageIndex(1)
                .pageSize(2));
        final Page<AuditCase> descendingResult = adapterUnderTest.search(builder -> builder
                .sortColumn("openActions")
                .sortAscending(false)
                .actorType(ActorType.EMPLOYEE_EMK)
                .pageIndex(0)
                .pageSize(10));

        assertThat(ascendingFirstPage.getContent()).extracting(AuditCase::getId)
                .containsExactly(scheduleCase.getId(), confirmCase.getId());
        assertThat(ascendingSecondPage.getContent()).extracting(AuditCase::getId)
                .containsExactly(invisibleBusinessPartnerActionCase.getId());
        assertThat(descendingResult.getContent()).extracting(AuditCase::getId)
                .containsExactly(confirmCase.getId(), scheduleCase.getId(), invisibleBusinessPartnerActionCase.getId());
    }

    @Test
    void givenCasesWithBusinessPartnerActions_whenSortingByOpenActions_thenOrdersVisibleActionsFirst() {
        final ManualAuditCase visibleResponseCase = ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .scheduling(AuditSchedulingGenerator.generate(schedulingBuilder -> schedulingBuilder
                                .status(SchedulingStatus.AWAITING_BP_RESPONSE))));
        final ManualAuditCase invisibleEmployeeActionCase = ManualAuditCaseGenerator.generate(
                builder -> builder
                        .businessPartner(businessPartner)
                        .scheduling(AuditSchedulingGenerator.generate(schedulingBuilder -> schedulingBuilder
                                .status(SchedulingStatus.AWAITING_EMK_CONFIRMATION))));
        auditCaseRepository.saveAll(List.of(visibleResponseCase, invisibleEmployeeActionCase));

        final Page<AuditCase> ascendingFirstPage = adapterUnderTest.search(builder -> builder
                .sortColumn("openActions")
                .sortAscending(true)
                .actorType(ActorType.BUSINESS_PARTNER)
                .pageIndex(0)
                .pageSize(1));
        final Page<AuditCase> ascendingSecondPage = adapterUnderTest.search(builder -> builder
                .sortColumn("openActions")
                .sortAscending(true)
                .actorType(ActorType.BUSINESS_PARTNER)
                .pageIndex(1)
                .pageSize(1));

        assertThat(ascendingFirstPage.getContent()).extracting(AuditCase::getId)
                .containsExactly(visibleResponseCase.getId());
        assertThat(ascendingSecondPage.getContent()).extracting(AuditCase::getId)
                .containsExactly(invisibleEmployeeActionCase.getId());
    }

    @ParameterizedTest
    @MethodSource("actorsAndSortDirections")
    void givenDocumentActionsAndEmptyRows_whenSortingByOpenActions_thenRanksVisibleDocumentsAndKeepsEmptyRowsLast(
            final ActorType actor, final boolean ascending) {
        final DocumentReviewStatus visibleStatus = actor == ActorType.EMPLOYEE_EMK
                ? DocumentReviewStatus.DOCUMENTS_SUBMITTED : DocumentReviewStatus.DOCUMENTS_REQUIRED;
        final DocumentReviewStatus otherActorStatus = actor == ActorType.EMPLOYEE_EMK
                ? DocumentReviewStatus.DOCUMENTS_REQUIRED : DocumentReviewStatus.DOCUMENTS_SUBMITTED;
        final ManualAuditCase reviewing = storeDocumentSortCase("Z-reviewing", AuditStatus.REVIEWING_DOCUMENTS, visibleStatus);
        final ManualAuditCase ongoing = storeDocumentSortCase("Y-ongoing", AuditStatus.AUDIT_ONGOING, visibleStatus);
        final ManualAuditCase complete = storeDocumentSortCase("A-complete", AuditStatus.REVIEWING_DOCUMENTS, DocumentReviewStatus.COMPLETE);
        final ManualAuditCase otherActor = storeDocumentSortCase("B-other-actor", AuditStatus.REVIEWING_DOCUMENTS, otherActorStatus);
        final ManualAuditCase noReview = storeDocumentSortCase("C-no-review", AuditStatus.REVIEWING_DOCUMENTS, null);
        final ManualAuditCase planning = storeDocumentSortCase("D-planning", AuditStatus.PLANNING, visibleStatus);
        final ManualAuditCase closed = storeDocumentSortCase("E-closed", AuditStatus.CLOSED, visibleStatus);
        final ManualAuditCase canceled = storeDocumentSortCase("F-canceled", AuditStatus.CANCELED, visibleStatus);

        final Page<AuditCase> result = adapterUnderTest.search(builder -> builder
                .sortColumn("openActions").sortAscending(ascending).actorType(actor)
                .pageIndex(0).pageSize(20));

        assertThat(result.getContent()).extracting(AuditCase::getId).containsExactly(
                ongoing.getId(), reviewing.getId(), complete.getId(), otherActor.getId(),
                noReview.getId(), planning.getId(), closed.getId(), canceled.getId());
        assertThat(result.getTotalElements()).isEqualTo(8);
        final Page<AuditCase> secondPage = adapterUnderTest.search(builder -> builder
                .sortColumn("openActions").sortAscending(ascending).actorType(actor)
                .pageIndex(1).pageSize(1));
        assertThat(secondPage.getContent()).extracting(AuditCase::getId).containsExactly(reviewing.getId());
        assertThat(secondPage.getTotalElements()).isEqualTo(8);
    }

    @ParameterizedTest
    @MethodSource("actorsAndSortDirections")
    void givenOverlappingSchedulingAndDocumentActions_whenSorting_thenUsesSchedulingRankAndStableBusinessIdOrder(
            final ActorType actor, final boolean ascending) {
        final DocumentReviewStatus reviewStatus = actor == ActorType.EMPLOYEE_EMK
                ? DocumentReviewStatus.DOCUMENTS_SUBMITTED : DocumentReviewStatus.DOCUMENTS_REQUIRED;
        final SchedulingStatus schedulingStatus = actor == ActorType.EMPLOYEE_EMK
                ? SchedulingStatus.AWAITING_EMK_CONFIRMATION : SchedulingStatus.AWAITING_BP_RESPONSE;
        final ManualAuditCase schedulingOnly = auditCaseRepository.save(ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(businessPartner).businessId("A-scheduling").auditOn(null)
                .status(AuditStatus.PLANNING)
                .scheduling(AuditSchedulingGenerator.generate(scheduling -> scheduling.status(schedulingStatus)))));
        final ManualAuditCase overlapping = auditCaseRepository.save(ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(businessPartner).businessId("B-overlapping").auditOn(null)
                .status(AuditStatus.REVIEWING_DOCUMENTS)
                .scheduling(AuditSchedulingGenerator.generate(scheduling -> scheduling.status(schedulingStatus)))
                .documentReview(AuditDocumentReviewGenerator.generate(reviewStatus))));
        final ManualAuditCase documentsOnly = storeDocumentSortCase("Z-documents", AuditStatus.AUDIT_ONGOING, reviewStatus);
        final ManualAuditCase empty = storeDocumentSortCase("C-empty", AuditStatus.AUDIT_ONGOING, DocumentReviewStatus.COMPLETE);

        final Page<AuditCase> result = adapterUnderTest.search(builder -> builder
                .sortColumn("openActions").sortAscending(ascending).actorType(actor)
                .pageIndex(0).pageSize(20));

        assertThat(result.getContent()).extracting(AuditCase::getId).containsExactlyElementsOf(ascending
                ? List.of(schedulingOnly.getId(), overlapping.getId(), documentsOnly.getId(), empty.getId())
                : List.of(documentsOnly.getId(), schedulingOnly.getId(), overlapping.getId(), empty.getId()));
    }

    static Stream<Arguments> actorsAndSortDirections() {
        return Stream.of(ActorType.EMPLOYEE_EMK, ActorType.BUSINESS_PARTNER)
                .flatMap(actor -> Stream.of(true, false).map(ascending -> Arguments.of(actor, ascending)));
    }

    private ManualAuditCase storeDocumentSortCase(
            final String businessId, final AuditStatus status, final DocumentReviewStatus reviewStatus) {
        return auditCaseRepository.save(ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(businessPartner).businessId(businessId).status(status)
                .auditOn(LocalDate.of(2027, 1, 15)).scheduling(null)
                .documentReview(reviewStatus == null ? null : AuditDocumentReviewGenerator.generate(reviewStatus))));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "businessId",
            "status",
            "businessPartnerName",
            "lastAuditCase",
            "auditOn",
            "auditOrigin",
            "legalBasis",
            "openActions"
    })
    void search_whenSortingByAllowedColumn_thenReturnsResults(final String sortColumn) {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner));
        adapterUnderTest.store(auditCase);

        final Page<AuditCase> result = adapterUnderTest.search(builder -> builder
                .sortColumn(sortColumn)
                .sortAscending(true)
                .actorType(ActorType.EMPLOYEE_EMK)
                .pageIndex(0)
                .pageSize(10));

        assertThat(result.getContent()).extracting(AuditCase::getId).contains(auditCase.getId());
    }

    private void assertAuditCaseWasPersisted(final AuditCase expected, final AuditCase actual) {
        assertAuditCaseWasPersisted(expected, actual, "businessPartner");
    }

    private void assertAuditCaseWasPersisted(
            final AuditCase expected,
            final AuditCase actual,
            final String... ignoredFields) {
        assertThat(actual).isInstanceOf(expected.getClass());
        assertThat(actual)
                .usingRecursiveComparison()
                .ignoringFields(ignoredFields)
                .isEqualTo(expected);
        assertThat(actual.getBusinessPartner().getId()).isEqualTo(expected.getBusinessPartner().getId());
    }
}
