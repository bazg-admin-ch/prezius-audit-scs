package ch.admin.bazg.prezius.audit.application.implementation.uiinfo;

import ch.admin.bazg.prezius.audit.adapter.out.jpa.AuditCaseRepository;
import ch.admin.bazg.prezius.audit.adapter.out.jpa.BusinessPartnerRepository;
import ch.admin.bazg.prezius.audit.application.ports.common.AuditCaseAuthorizationServiceInput;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseAccessDeniedException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditSchedulingGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartnerGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingMode;
import ch.admin.bazg.prezius.audit.domain.valueobject.SchedulingStatus;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.AUDIT_DATE_ACCEPTANCE_REQUIRED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.AUDIT_DATE_CONFIRMATION_REQUIRED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.AUDIT_DATE_PROPOSALS_REQUIRED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.UPLOAD_REPORT;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.AWAITING_AUDIT_PROPOSAL;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.AWAITING_EMK_CONFIRMATION;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.CANCELED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.CLOSED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditInfoBannerKey.SCHEDULE_REQUIRED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@RequiredArgsConstructor(onConstructor_ = @Autowired)
class ResolveInfobannerHandlerIT extends ITBase {

    private final ResolveInfobannerHandler handler;
    private final AuditCaseRepository auditCaseRepository;
    private final BusinessPartnerRepository businessPartnerRepository;
    private BusinessPartner businessPartner;

    @BeforeEach
    void setUp() {
        businessPartner = businessPartnerRepository.save(BusinessPartnerGenerator.generate());
    }

    @ParameterizedTest
    @MethodSource("schedulingMatrix")
    void given_scheduling_matrix_when_resolving_then_returns_single_effective_banner(final MatrixCase matrix) {
        final ManualAuditCase auditCase = auditCaseRepository.save(ManualAuditCaseGenerator.generate(builder -> builder
                .businessPartner(businessPartner)
                .status(matrix.status())
                .auditOn(matrix.confirmed() ? LocalDate.now().plusDays(30) : null)
                .scheduling(AuditSchedulingGenerator.generate(scheduling -> scheduling
                        .mode(matrix.mode())
                        .status(matrix.schedulingStatus())))));

        assertThat(resolve(auditCase, matrix.actor())).isEqualTo(matrix.expected());
    }

    static Stream<MatrixCase> schedulingMatrix() {
        return Stream.of(ActorType.EMPLOYEE_EMK, ActorType.BUSINESS_PARTNER).flatMap(actor ->
                Stream.of(AuditStatus.values()).flatMap(status ->
                        Stream.of(SchedulingMode.values()).flatMap(mode ->
                                Stream.of(SchedulingStatus.values()).flatMap(schedulingStatus ->
                                        Stream.of(false, true).map(confirmed -> {
                                            final AuditInfoBannerKey expected = switch (status) {
                                                case CLOSED -> CLOSED;
                                                case CANCELED -> CANCELED;
                                                case AUDIT_ONGOING -> actor == ActorType.EMPLOYEE_EMK ? UPLOAD_REPORT : null;
                                                case PLANNING -> confirmed
                                                        ? null
                                                        : schedulingExpected(actor, mode, schedulingStatus);
                                                case REVIEWING_DOCUMENTS -> confirmed
                                                        ? null
                                                        : schedulingExpected(actor, mode, schedulingStatus);
                                            };
                                            return new MatrixCase(actor, status, mode, schedulingStatus, confirmed,
                                                    expected == null ? List.of() : List.of(expected));
                                        })))));
    }

    private static AuditInfoBannerKey schedulingExpected(final ActorType actor, final SchedulingMode mode,
                                                         final SchedulingStatus status) {
        if (actor == ActorType.EMPLOYEE_EMK) {
            return status == SchedulingStatus.AWAITING_BP_RESPONSE ? AWAITING_AUDIT_PROPOSAL : AUDIT_DATE_CONFIRMATION_REQUIRED;
        }
        if (status == SchedulingStatus.AWAITING_EMK_CONFIRMATION) {
            return AWAITING_EMK_CONFIRMATION;
        }
        return mode == SchedulingMode.DATE_RANGE ? AUDIT_DATE_PROPOSALS_REQUIRED : AUDIT_DATE_ACCEPTANCE_REQUIRED;
    }

    @Test
    void given_no_scheduling_or_review_when_resolving_then_only_employee_planning_banner_applies() {
        for (final ActorType actor : List.of(ActorType.EMPLOYEE_EMK, ActorType.BUSINESS_PARTNER)) {
            final ManualAuditCase planning = auditCaseRepository.save(ManualAuditCaseGenerator.generate(
                    builder -> builder.businessPartner(businessPartner)));
            assertThat(resolve(planning, actor)).isEqualTo(
                    actor == ActorType.EMPLOYEE_EMK ? List.of(SCHEDULE_REQUIRED) : List.of());
            final ManualAuditCase reviewing = auditCaseRepository.save(ManualAuditCaseGenerator.generate(
                    builder -> builder.businessPartner(businessPartner).status(AuditStatus.REVIEWING_DOCUMENTS)));
            assertThat(resolve(reviewing, actor)).isEmpty();
        }
    }

    @Test
    void given_confirmed_date_without_scheduling_or_review_when_resolving_then_only_employee_planning_banner_applies() {
        for (final ActorType actor : List.of(ActorType.EMPLOYEE_EMK, ActorType.BUSINESS_PARTNER)) {
            for (final AuditStatus status : List.of(AuditStatus.PLANNING, AuditStatus.REVIEWING_DOCUMENTS)) {
                final ManualAuditCase auditCase = auditCaseRepository.save(ManualAuditCaseGenerator.generate(
                        builder -> builder.businessPartner(businessPartner)
                                .status(status)
                                .auditOn(LocalDate.now().plusDays(30))));

                assertThat(resolve(auditCase, actor)).isEqualTo(
                        status == AuditStatus.REVIEWING_DOCUMENTS ? List.of()
                                : actor == ActorType.EMPLOYEE_EMK ? List.of(SCHEDULE_REQUIRED) : List.of());
            }
        }
    }

    @Test
    void given_ongoing_audit_without_review_when_resolving_then_only_employee_upload_report_applies() {
        final ManualAuditCase auditCase = auditCaseRepository.save(ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner).status(AuditStatus.AUDIT_ONGOING)));

        for (final ActorType actor : List.of(ActorType.EMPLOYEE_EMK, ActorType.BUSINESS_PARTNER)) {
            assertThat(resolve(auditCase, actor)).isEqualTo(actor == ActorType.EMPLOYEE_EMK ? List.of(UPLOAD_REPORT) : List.of());
        }
    }

    @Test
    void givenForeignBusinessPartner_whenResolving_thenRejectsOwnership() {
        final ManualAuditCase auditCase = auditCaseRepository.save(ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner)));

        assertThatThrownBy(() -> handler.process(new AuditCaseAuthorizationServiceInput(
                auditCase.getId(), ActorType.BUSINESS_PARTNER, "foreign-bp")))
                .isInstanceOf(AuditCaseNotOwnedByBusinessPartnerException.class);
    }

    @Test
    void givenUnauthorizedActor_whenResolving_thenRejectsAccess() {
        final ManualAuditCase auditCase = auditCaseRepository.save(ManualAuditCaseGenerator.generate(
                builder -> builder.businessPartner(businessPartner)));

        assertThatThrownBy(() -> handler.process(new AuditCaseAuthorizationServiceInput(auditCase.getId(), null, null)))
                .isInstanceOf(AuditCaseAccessDeniedException.class);
    }

    @Test
    void givenMissingAudit_whenResolving_thenThrowsNotFound() {
        assertThatThrownBy(() -> handler.process(new AuditCaseAuthorizationServiceInput(
                UUID.randomUUID(), ActorType.EMPLOYEE_EMK, null))).isInstanceOf(AuditCaseNotFoundException.class);
    }

    private List<AuditInfoBannerKey> resolve(final ManualAuditCase auditCase, final ActorType actor) {
        return handler.process(new AuditCaseAuthorizationServiceInput(
                auditCase.getId(), actor, actor == ActorType.BUSINESS_PARTNER ? businessPartner.getId() : null)).bannerKeys();
    }

    record MatrixCase(ActorType actor, AuditStatus status, SchedulingMode mode, SchedulingStatus schedulingStatus,
                      boolean confirmed, List<AuditInfoBannerKey> expected) {
    }
}
