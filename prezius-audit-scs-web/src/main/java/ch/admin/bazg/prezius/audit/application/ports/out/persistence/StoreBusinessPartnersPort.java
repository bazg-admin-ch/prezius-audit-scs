package ch.admin.bazg.prezius.audit.application.ports.out.persistence;

import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;

import java.util.List;

public interface StoreBusinessPartnersPort {

    BusinessPartner store(BusinessPartner businessPartner);

    void storeAll(List<BusinessPartner> businessPartners);
}
