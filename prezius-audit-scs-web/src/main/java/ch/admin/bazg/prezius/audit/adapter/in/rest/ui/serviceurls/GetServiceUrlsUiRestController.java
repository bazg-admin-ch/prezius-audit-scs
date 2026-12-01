package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.serviceurls;

import ch.admin.bazg.prezius.audit.api.ui.api.ServiceUrlsApi;
import ch.admin.bazg.prezius.audit.api.ui.model.ServiceUrlsResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class GetServiceUrlsUiRestController implements ServiceUrlsApi {

    private final PreziusServicesUrlProperties preziusServicesUrlProperties;
    private final CharteraOutputProperties charteraOutputProperties;

    @Override
    public ResponseEntity<ServiceUrlsResponseDto> getServiceUrls() {
        final ServiceUrlsResponseDto response = ServiceUrlsResponseDto.builder()
                .preziusRegisterServiceBaseUrl(preziusServicesUrlProperties.registerServiceRootUrl().toString())
                .preziusApplicationServiceBaseUrl(preziusServicesUrlProperties.applicationServiceRootUrl().toString())
                .preziusMatchmakingServiceBaseUrl(preziusServicesUrlProperties.matchmakingServiceRootUrl().toString())
                .preziusBillingServiceBaseUrl(preziusServicesUrlProperties.billingServiceRootUrl().toString())
                .preziusReportingServiceBaseUrl(preziusServicesUrlProperties.reportingServiceRootUrl().toString())
                .preziusOrderServiceBaseUrl(preziusServicesUrlProperties.orderServiceRootUrl().toString())
                .preziusAnalysisServiceBaseUrl(preziusServicesUrlProperties.analysisServiceRootUrl().toString())
                .preziusInputServiceBaseUrl(preziusServicesUrlProperties.inputServiceRootUrl().toString())
                .charteraOutputBaseUrl(charteraOutputProperties.uiBaseUrl().toString())
                .build();
        return ResponseEntity.ok(response);
    }
}
