package ch.admin.bazg.prezius.audit.application.ports.out.external;

import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;

import java.util.List;
import java.util.Optional;

public interface GetBusinessPartnersRemotePort {

    List<BusinessPartner> getAll();

    Optional<BusinessPartner> getById(String businessPartnerId);
}
