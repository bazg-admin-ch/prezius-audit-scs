package ch.admin.bazg.prezius.audit.application.ports.out.persistence;

import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;

import java.util.List;

public interface GetAllBusinessPartnersPort {

    List<BusinessPartner> getAll();
}
