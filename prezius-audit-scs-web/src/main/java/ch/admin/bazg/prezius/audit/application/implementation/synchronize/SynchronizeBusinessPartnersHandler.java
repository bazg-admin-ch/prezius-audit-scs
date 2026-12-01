package ch.admin.bazg.prezius.audit.application.implementation.synchronize;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.SynchronizeBusinessPartnersUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.external.GetBusinessPartnersRemotePort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.StoreBusinessPartnersPort;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
class SynchronizeBusinessPartnersHandler implements SynchronizeBusinessPartnersUseCase {

    private final GetBusinessPartnersRemotePort getBusinessPartnersRemotePort;
    private final StoreBusinessPartnersPort storeBusinessPartnersPort;

    @Override
    public void synchronizeOne(final String businessPartnerId) {
        getBusinessPartnersRemotePort.getById(businessPartnerId).ifPresentOrElse(
                storeBusinessPartnersPort::store,
                () -> log.warn("Synchronization failed: Business partner with ID '{}' not found in remote data hub.", businessPartnerId));
    }

    @Override
    public void synchronizeAll() {
        final List<BusinessPartner> businessPartners = getBusinessPartnersRemotePort.getAll();
        storeBusinessPartnersPort.storeAll(businessPartners);
    }
}
