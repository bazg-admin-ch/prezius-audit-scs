package ch.admin.bazg.prezius.audit.adapter.out.jpa;

import ch.admin.bazg.prezius.audit.application.ports.out.persistence.StoreAuditCasePort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.DeleteAuditCasePort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.DeleteUploadedFilePort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetAuditCasePort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.SearchAuditCasesPort;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bit.jeap.db.tx.TransactionalReadReplica;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

@Component
@RequiredArgsConstructor
@Transactional
class AuditCaseJpaAdapter implements GetAuditCasePort, StoreAuditCasePort, SearchAuditCasesPort, DeleteAuditCasePort, DeleteUploadedFilePort {

    private final AuditCaseRepository auditCaseRepository;
    private final UploadedFileRepository uploadedFileRepository;

    @Override
    @TransactionalReadReplica
    public Optional<AuditCase> getById(final UUID auditCaseId) {
        return auditCaseRepository.findById(auditCaseId);
    }

    @Override
    @TransactionalReadReplica
    public List<UUID> findIdsDueForAuditDateReminder(final LocalDate today) {
        return auditCaseRepository.findIdsDueForAuditDateReminder(
                AuditStatus.REVIEWING_DOCUMENTS, today, today.plusDays(AuditCase.AUDIT_DATE_REMINDER_DAYS_AHEAD));
    }

    @Override
    @TransactionalReadReplica
    public Optional<ApplicationAuditCase> getByApplicationId(final UUID applicationId) {
        return auditCaseRepository.findByApplicationId(applicationId);
    }

    @Override
    public AuditCase store(final AuditCase auditCase) {
        return auditCaseRepository.save(auditCase);
    }

    @Override
    public void deleteByFileId(final UUID fileId) {
        uploadedFileRepository.deleteById(fileId);
    }

    @Override
    public void delete(final AuditCase auditCase) {
        auditCaseRepository.delete(auditCase);
    }

    @Override
    @TransactionalReadReplica
    public Page<AuditCase> search(final Function<Input.InputBuilder, Input.InputBuilder> searchInput) {
        final Input input = searchInput.apply(Input.builder()).build();
        return auditCaseRepository.findAll(AuditCaseSpecification.forInput(input), buildPageable(input));
    }

    @Override
    @TransactionalReadReplica
    public List<AuditCase> findClosedAuditCasesByBusinessPartnerIds(final Collection<String> businessPartnerIds) {
        if (businessPartnerIds == null || businessPartnerIds.isEmpty()) {
            return List.of();
        }
        return auditCaseRepository.findByStatusAndBusinessPartnerIdIn(AuditStatus.CLOSED, businessPartnerIds);
    }

    private Pageable buildPageable(final Input input) {
        return PageRequest.of(input.pageIndex(), input.pageSize(), Sort.unsorted());
    }
}
