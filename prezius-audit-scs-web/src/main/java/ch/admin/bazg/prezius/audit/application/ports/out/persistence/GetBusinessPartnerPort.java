package ch.admin.bazg.prezius.audit.application.ports.out.persistence;

import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;

import java.util.Optional;
import java.util.Collection;
import java.util.List;

public interface GetBusinessPartnerPort {

    Optional<BusinessPartner> getById(String id);

    List<BusinessPartner> getByIds(Collection<String> ids);
}
