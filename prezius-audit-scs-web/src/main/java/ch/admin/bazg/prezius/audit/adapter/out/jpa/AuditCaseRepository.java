package ch.admin.bazg.prezius.audit.adapter.out.jpa;

import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AuditCaseRepository extends JpaRepository<AuditCase, UUID>, JpaSpecificationExecutor<AuditCase> {

    @Override
    @EntityGraph(attributePaths = {"businessPartner", "scheduling.proposedAuditDates"})
    Optional<AuditCase> findById(UUID uuid);

    @EntityGraph(attributePaths = {"businessPartner"})
    @Query("""
            select auditCase
            from ApplicationAuditCase auditCase
            where auditCase.applicationId = :applicationId
            """)
    Optional<ApplicationAuditCase> findByApplicationId(@Param("applicationId") UUID applicationId);

    @Override
    @EntityGraph(attributePaths = {"businessPartner"})
    Page<AuditCase> findAll(org.springframework.data.jpa.domain.Specification<AuditCase> specification, Pageable pageable);

    @Query("""
            select auditCase
            from AuditCase auditCase
            join fetch auditCase.businessPartner
            where auditCase.status = :status
              and auditCase.businessPartner.id in :businessPartnerIds
              and auditCase.auditOn is not null
            order by auditCase.businessPartner.id, auditCase.auditOn desc
            """)
    List<AuditCase> findByStatusAndBusinessPartnerIdIn(
            @Param("status") AuditStatus status,
            @Param("businessPartnerIds") Collection<String> businessPartnerIds);

    @Query("""
            select auditCase.id
            from AuditCase auditCase
            where auditCase.auditDateReminderRequired = true
              and auditCase.auditDateReminderSentAt is null
              and auditCase.status = :status
              and auditCase.auditOn > :today
              and auditCase.auditOn <= :lastReminderDay
            order by auditCase.auditOn, auditCase.id
            """)
    List<UUID> findIdsDueForAuditDateReminder(
            @Param("status") AuditStatus status,
            @Param("today") LocalDate today,
            @Param("lastReminderDay") LocalDate lastReminderDay);
}
