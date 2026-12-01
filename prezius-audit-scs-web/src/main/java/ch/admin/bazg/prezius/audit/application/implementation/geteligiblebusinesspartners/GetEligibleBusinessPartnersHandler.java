package ch.admin.bazg.prezius.audit.application.implementation.geteligiblebusinesspartners;

import ch.admin.bazg.prezius.audit.application.ports.in.query.GetEligibleBusinessPartnersQuery;
import ch.admin.bazg.prezius.audit.application.ports.out.external.GetEligibleBusinessPartnerIdsRemotePort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetBusinessPartnerPort;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
class GetEligibleBusinessPartnersHandler implements GetEligibleBusinessPartnersQuery {

    private static final List<LicenceType> ELIGIBLE_REGISTRATION_TYPES = List.of(
            LicenceType.MELTERS_LICENCE,
            LicenceType.ASSAYER_LICENCE,
            LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING);

    private final GetBusinessPartnerPort getBusinessPartnerPort;
    private final GetEligibleBusinessPartnerIdsRemotePort eligibleBusinessPartnerIdsRemotePort;

    @Override
    public List<EligibleBusinessPartner> getEligibleBusinessPartners() {
        final Set<String> eligibleIds = new HashSet<>(
                eligibleBusinessPartnerIdsRemotePort.findByRegistrationDetailTypes(ELIGIBLE_REGISTRATION_TYPES));
        if (eligibleIds.isEmpty()) {
            return List.of();
        }
        final List<BusinessPartner> partners = getBusinessPartnerPort.getByIds(eligibleIds);
        final Set<String> missingIds = new HashSet<>(eligibleIds);
        partners.forEach(partner -> missingIds.remove(partner.getId()));
        missingIds.forEach(id -> log.warn("Eligible business partner {} is missing from the local business partner table", id));
        return partners.stream()
                .map(partner -> new EligibleBusinessPartner(partner.getId(), partner.getName()))
                .toList();
    }
}
