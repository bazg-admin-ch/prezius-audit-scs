package ch.admin.bazg.prezius.audit.adapter.out.rest.register;

import ch.admin.bazg.prezius.audit.application.ports.out.external.GetEligibleBusinessPartnerIdsRemotePort;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.register.publicapi.client.api.ActiveRegistrationsPublicApiApi;
import ch.admin.bazg.prezius.register.publicapi.client.model.RegistrationDetailType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
class RegisterServicePublicRestApiAdapter implements GetEligibleBusinessPartnerIdsRemotePort {

    private final ActiveRegistrationsPublicApiApi activeRegistrationsPublicApiApi;

    @Override
    public List<String> findByRegistrationDetailTypes(final List<LicenceType> registrationDetailTypes) {
        final List<RegistrationDetailType> types = registrationDetailTypes.stream()
                .map(type -> RegistrationDetailType.fromValue(type.getName()))
                .toList();
        return activeRegistrationsPublicApiApi.findEligibleBusinessPartnerIds(types);
    }
}
