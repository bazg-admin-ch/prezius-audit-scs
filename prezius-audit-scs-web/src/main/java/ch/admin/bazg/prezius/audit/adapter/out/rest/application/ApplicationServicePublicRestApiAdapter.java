package ch.admin.bazg.prezius.audit.adapter.out.rest.application;

import ch.admin.bazg.prezius.application.publicapi.client.api.GetApplicationApi;
import ch.admin.bazg.prezius.audit.application.ports.out.external.GetApplicationRemotePort;
import lombok.RequiredArgsConstructor;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
class ApplicationServicePublicRestApiAdapter implements GetApplicationRemotePort {

    private final GetApplicationApi getApplicationApi;
    private final ApplicationDtoMapper applicationDtoMapper;

    @Override
    @Retryable
    public ApplicationData getById(final UUID applicationId) {
        return applicationDtoMapper.toModel(getApplicationApi.getApplication(applicationId));
    }
}
