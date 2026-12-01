package ch.admin.bazg.prezius.audit.application.implementation.createmanualauditcase;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.CreateManualAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.external.GetEligibleBusinessPartnerIdsRemotePort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetBusinessPartnerPort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.StoreAuditCasePort;
import ch.admin.bazg.prezius.audit.domain.exception.BusinessPartnerNotEligibleForAuditException;
import ch.admin.bazg.prezius.audit.domain.exception.BusinessPartnerNotFoundException;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Transactional
class CreateManualAuditCaseHandler implements CreateManualAuditCaseUseCase {

    private static final List<LicenceType> ELIGIBLE_REGISTRATION_TYPES = List.of(
            LicenceType.MELTERS_LICENCE,
            LicenceType.ASSAYER_LICENCE,
            LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING);

    private final GetBusinessPartnerPort getBusinessPartnerPort;
    private final GetEligibleBusinessPartnerIdsRemotePort eligibleBusinessPartnerIdsRemotePort;
    private final StoreAuditCasePort storeAuditCasePort;

    @Override
    public UUID create(final Input input) {
        final BusinessPartner businessPartner = getBusinessPartnerPort.getById(input.businessPartnerId())
                .orElseThrow(() -> new BusinessPartnerNotFoundException(input.businessPartnerId()));
        final List<String> eligibleIds = eligibleBusinessPartnerIdsRemotePort.findByRegistrationDetailTypes(ELIGIBLE_REGISTRATION_TYPES);
        if (!eligibleIds.contains(input.businessPartnerId())) {
            throw new BusinessPartnerNotEligibleForAuditException(input.businessPartnerId());
        }
        final ManualAuditCase auditCase = ManualAuditCase.createNew(input.legalBasis(), businessPartner);
        return storeAuditCasePort.store(auditCase).getId();
    }
}
