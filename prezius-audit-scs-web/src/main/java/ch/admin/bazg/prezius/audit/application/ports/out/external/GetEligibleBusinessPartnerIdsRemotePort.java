package ch.admin.bazg.prezius.audit.application.ports.out.external;

import ch.admin.bazg.prezius.common.domain.register.LicenceType;

import java.util.List;

public interface GetEligibleBusinessPartnerIdsRemotePort {

    List<String> findByRegistrationDetailTypes(List<LicenceType> registrationDetailTypes);
}
