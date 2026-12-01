package ch.admin.bazg.prezius.audit.adapter.out.rest.application;

import ch.admin.bazg.prezius.application.publicapi.client.api.GetApplicationApi;
import ch.admin.bazg.prezius.application.publicapi.client.model.RegistrationApplicationDto;
import ch.admin.bazg.prezius.audit.application.ports.out.external.GetApplicationRemotePort;
import ch.admin.bazg.prezius.audit.domain.valueobject.ApplicationType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationServicePublicRestApiAdapterTest {

    @Mock
    private GetApplicationApi getApplicationApi;

    @Mock
    private ApplicationDtoMapper applicationDtoMapper;

    @InjectMocks
    private ApplicationServicePublicRestApiAdapter adapterUnderTest;

    @Test
    void givenApplicationId_whenGetById_thenCallGeneratedApiAndMapResponse() {
        final UUID applicationId = UUID.randomUUID();
        final RegistrationApplicationDto applicationDto = RegistrationApplicationDto.builder().build();
        final GetApplicationRemotePort.ApplicationData applicationData = new GetApplicationRemotePort.ApplicationData(
                true,
                "application-business-id",
                ApplicationType.NEW_REGISTRATION,
                LocalDate.of(2027, 12, 31));
        when(getApplicationApi.getApplication(applicationId)).thenReturn(applicationDto);
        when(applicationDtoMapper.toModel(applicationDto)).thenReturn(applicationData);

        final var result = adapterUnderTest.getById(applicationId);

        assertThat(result).isEqualTo(applicationData);
        verify(getApplicationApi).getApplication(applicationId);
        verify(applicationDtoMapper).toModel(applicationDto);
    }
}
