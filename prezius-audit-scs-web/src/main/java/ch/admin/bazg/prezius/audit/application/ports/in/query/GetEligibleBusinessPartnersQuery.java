package ch.admin.bazg.prezius.audit.application.ports.in.query;

import java.util.List;

public interface GetEligibleBusinessPartnersQuery {

    List<EligibleBusinessPartner> getEligibleBusinessPartners();

    record EligibleBusinessPartner(String businessPartnerId, String name) {
    }
}
