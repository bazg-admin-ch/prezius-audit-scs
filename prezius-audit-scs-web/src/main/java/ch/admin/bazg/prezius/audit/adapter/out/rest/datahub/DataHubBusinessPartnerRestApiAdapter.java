package ch.admin.bazg.prezius.audit.adapter.out.rest.datahub;

import ch.admin.bazg.prezius.audit.application.ports.out.external.GetBusinessPartnersRemotePort;
import ch.admin.bazg.prezius.audit.domain.persisted.BusinessPartner;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Profile("!datahub-mock")
@Component
@RequiredArgsConstructor
class DataHubBusinessPartnerRestApiAdapter implements GetBusinessPartnersRemotePort {

    private final RestClient datahubBusinessPartnerRestClient;
    private final DatahubBusinessPartnerRestProperties datahubBusinessPartnerRestProperties;
    private final DatahubBusinessPartnerRestDtoMapper mapper;

    @Override
    @Retryable
    public List<BusinessPartner> getAll() {
        final String emkCode = datahubBusinessPartnerRestProperties.businessPartnerRoleEmkCode();
        final DatahubBusinessPartnerRestDto[] businessPartnerDtoArray = datahubBusinessPartnerRestClient
                .get()
                .uri(uriBuilder -> uriBuilder.path("/with-role/" + emkCode).build())
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(DatahubBusinessPartnerRestDto[].class);
        if (businessPartnerDtoArray == null) {
            return List.of();
        }
        return Arrays.stream(businessPartnerDtoArray)
                     .map(mapper::toModel)
                     .toList();
    }

    @Override
    @Retryable
    public Optional<BusinessPartner> getById(final String id) {
        final String emkCode = datahubBusinessPartnerRestProperties.businessPartnerRoleEmkCode();
        final DatahubBusinessPartnerRestDto[] businessPartners = datahubBusinessPartnerRestClient
                .post()
                .uri(uriBuilder -> uriBuilder.path("/").queryParam("withRoles", "true").build())
                .body(List.of(id))
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(DatahubBusinessPartnerRestDto[].class);
        if (businessPartners == null || businessPartners.length == 0) {
            return Optional.empty();
        }
        return Arrays.stream(businessPartners)
                     .filter(bp -> bp.roles() != null
                             && bp.roles().stream()
                                  .map(DatahubBusinessPartnerRestDto.RoleRestDto::businessId)
                                  .anyMatch(businessId -> businessId != null && businessId.contains(emkCode)))
                     .map(mapper::toModel)
                     .findFirst();
    }
}
