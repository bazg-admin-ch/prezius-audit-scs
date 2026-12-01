package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.search;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.SearchAuditCasesUseCase;
import ch.admin.bazg.prezius.audit.common.ITBase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import ch.admin.bazg.prezius.audit.domain.valueobject.ApplicationType;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditOverviewAction;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import ch.admin.bazg.prezius.audit.domain.valueobject.LegalBasis;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@RequiredArgsConstructor(onConstructor_ = @Autowired)
class SearchAuditCasesRestControllerIT extends ITBase {

    private static final String AUDIT_CASE_READ_RESOURCE = "auditcase";
    private static final String READ_OPERATION = "read";
    private static final String AUDIT_CASE_SEARCH_URL = "/ui-api/audit-cases";

    private final MockMvc mockMvc;

    @MockitoBean
    private final SearchAuditCasesUseCase searchAuditCasesUseCase;

    @Test
    void givenEmployeeReadRole_whenSearchingWithFilterAndSort_thenReturnsCompletePageJson() throws Exception {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate();
        when(searchAuditCasesUseCase.search(any())).thenReturn(new SearchAuditCasesUseCase.Output(
                new PageImpl<>(List.of(new SearchAuditCasesUseCase.Result(
                        auditCase,
                        null,
                        List.of(new SearchAuditCasesUseCase.OpenAction(
                                AuditOverviewAction.SCHEDULE_AUDIT,
                                ActorType.EMPLOYEE_EMK)))),
                        PageRequest.of(1, 5),
                        6)));

        mockMvc.perform(get(AUDIT_CASE_SEARCH_URL)
                        .with(authentication(employeeAuthenticationToken()))
                        .param("filter", """
                                {"uid":"overview","categories":[
                                  {"category":"status","items":["PLANNING"]},
                                  {"category":"auditOrigin","items":["MANUAL"]}
                                ]}
                                """.replaceAll("\\s+", ""))
                        .param("sort", "sort=status,desc")
                        .param("pageIndex", "1")
                        .param("pageSize", "5"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(content().json("""
                        {
                          "content": [
                            {
                              "id": "%s",
                              "businessId": "%s",
                              "status": "PLANNING",
                              "businessPartnerName": "Rolex",
                              "auditOrigin": "MANUAL",
                              "legalBasis": "EMKG",
                              "lastAuditCase": null,
                              "auditOn": null,
                              "applicationType": null,
                              "registrationDetailType": null,
                              "openActions": [
                                {
                                  "openActionKey": "SCHEDULE_AUDIT",
                                  "responsibleActor": "EMPLOYEE_EMK"
                                }
                              ]
                            }
                          ],
                          "pageNumber": 1,
                          "pageSize": 5,
                          "totalElements": 6,
                          "totalPages": 2
                        }
                        """.formatted(auditCase.getId(), auditCase.getBusinessId()), JsonCompareMode.STRICT))
                .andExpect(result -> verify(searchAuditCasesUseCase).search(argThat(input ->
                        input.authenticatedActorType() == ActorType.EMPLOYEE_EMK
                                && input.allowedBusinessPartnerId() == null
                                && input.pageIndex() == 1
                                && input.pageSize() == 5
                                && input.filter().statuses().contains(AuditStatus.PLANNING)
                                && input.filter().auditOrigins().size() == 1
                                && input.filter().auditOrigins().stream().findFirst().orElseThrow().origin()
                                == ch.admin.bazg.prezius.audit.domain.valueobject.AuditOrigin.MANUAL
                                && input.filter().sortColumn().equals("status")
                                && !input.filter().sortAscending())));
    }

    @Test
    void givenBusinessPartnerReadRole_whenSearching_thenPassesBusinessPartnerScope() throws Exception {
        when(searchAuditCasesUseCase.search(any())).thenReturn(
                new SearchAuditCasesUseCase.Output(new PageImpl<>(List.of())));
        final String businessPartnerId = "business-partner-id";

        mockMvc.perform(get(AUDIT_CASE_SEARCH_URL)
                        .with(authentication(businessPartnerAuthenticationToken(businessPartnerId))))
                .andExpect(status().isOk());

        verify(searchAuditCasesUseCase).search(argThat(input ->
                input.authenticatedActorType() == ActorType.BUSINESS_PARTNER
                        && businessPartnerId.equals(input.allowedBusinessPartnerId())));
    }

    @Test
    void givenMissingReadRole_whenSearching_thenReturnsForbidden() throws Exception {
        mockMvc.perform(get(AUDIT_CASE_SEARCH_URL)
                        .with(authentication(JeapAuthenticationTestTokenBuilder.create().build())))
                .andExpect(status().isForbidden());

        verify(searchAuditCasesUseCase, never()).search(any());
    }

    @Test
    void givenInvalidSortOrPageSize_whenSearching_thenReturnsBadRequest() throws Exception {
        mockMvc.perform(get(AUDIT_CASE_SEARCH_URL)
                        .with(authentication(employeeAuthenticationToken()))
                        .param("sort", "sort=unsupported,asc"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get(AUDIT_CASE_SEARCH_URL)
                        .with(authentication(employeeAuthenticationToken()))
                        .param("sort", "sort=lastAuditOn,asc"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get(AUDIT_CASE_SEARCH_URL)
                        .with(authentication(employeeAuthenticationToken()))
                        .param("pageSize", "0"))
                .andExpect(status().isBadRequest());

        verify(searchAuditCasesUseCase, never()).search(any());
    }

    @Test
    void givenLegalBasisFilter_whenSearching_thenMapsSelectedAuditTypes() throws Exception {
        when(searchAuditCasesUseCase.search(any())).thenReturn(
                new SearchAuditCasesUseCase.Output(new PageImpl<>(List.of())));

        mockMvc.perform(get(AUDIT_CASE_SEARCH_URL)
                        .with(authentication(employeeAuthenticationToken()))
                        .param("filter", """
                                {"uid":"overview","categories":[
                                  {"category":"legalBasis","items":["EMKG","GWG"]}
                                ]}
                                """.replaceAll("\\s+", "")))
                .andExpect(status().isOk());

        verify(searchAuditCasesUseCase).search(argThat(input ->
                input.filter().legalBases().equals(List.of(LegalBasis.EMKG, LegalBasis.GWG))));
    }

    @Test
    void givenApplicationMarkOriginFilters_whenSearching_thenMapsBothApplicationTypesAndRegistrationDetails()
            throws Exception {
        when(searchAuditCasesUseCase.search(any())).thenReturn(
                new SearchAuditCasesUseCase.Output(new PageImpl<>(List.of())));

        mockMvc.perform(get(AUDIT_CASE_SEARCH_URL)
                        .with(authentication(employeeAuthenticationToken()))
                        .param("filter", """
                                {"uid":"overview","categories":[{"category":"auditOrigin","items":[
                                  "APPLICATION_DELETION_ASSAYERS_MARK",
                                  "APPLICATION_NEW_REGISTRATION_MELTERS_MARK",
                                  "APPLICATION_RENEWAL_MELTERS_LICENCE"
                                ]}]}
                                """.replaceAll("\\s+", "")))
                .andExpect(status().isOk());

        verify(searchAuditCasesUseCase).search(argThat(input -> input.filter().auditOrigins().equals(List.of(
                new SearchAuditCasesUseCase.AuditOriginFilter(
                        AuditOrigin.APPLICATION, ApplicationType.DELETION.name(), "ASSAYERS_MARK"),
                new SearchAuditCasesUseCase.AuditOriginFilter(
                        AuditOrigin.APPLICATION, ApplicationType.NEW_REGISTRATION.name(), "MELTERS_MARK"),
                new SearchAuditCasesUseCase.AuditOriginFilter(
                        AuditOrigin.APPLICATION, ApplicationType.RENEWAL.name(), "MELTERS_LICENCE")))));
    }

    @Test
    void givenInvalidLegalBasisFilter_whenSearching_thenReturnsBadRequest() throws Exception {
        mockMvc.perform(get(AUDIT_CASE_SEARCH_URL)
                        .with(authentication(employeeAuthenticationToken()))
                        .param("filter", "{\"uid\":\"overview\",\"categories\":[{\"category\":\"legalBasis\",\"items\":[\"INVALID\"]}]}"))
                .andExpect(status().isBadRequest());

        verify(searchAuditCasesUseCase, never()).search(any());
    }

    @Test
    void givenSupportedOverviewSortKeys_whenSearching_thenPassesSharedSortKeys() throws Exception {
        when(searchAuditCasesUseCase.search(any())).thenReturn(
                new SearchAuditCasesUseCase.Output(new PageImpl<>(List.of())));

        mockMvc.perform(get(AUDIT_CASE_SEARCH_URL)
                        .with(authentication(employeeAuthenticationToken()))
                        .param("sort", "sort=lastAuditCase,asc"))
                .andExpect(status().isOk());
        mockMvc.perform(get(AUDIT_CASE_SEARCH_URL)
                        .with(authentication(employeeAuthenticationToken()))
                        .param("sort", "sort=openActions,desc"))
                .andExpect(status().isOk());

        verify(searchAuditCasesUseCase).search(argThat(input ->
                "lastAuditCase".equals(input.filter().sortColumn())
                        && input.filter().sortAscending()));
        verify(searchAuditCasesUseCase).search(argThat(input ->
                "openActions".equals(input.filter().sortColumn())
                        && !input.filter().sortAscending()));
    }

    @Test
    void givenMultipleBusinessPartnerReadRoles_whenSearching_thenReturnsForbidden() throws Exception {
        mockMvc.perform(get(AUDIT_CASE_SEARCH_URL)
                        .with(authentication(JeapAuthenticationTestTokenBuilder.create()
                                .withBusinessPartnerRoles("bp-one", readRole())
                                .withBusinessPartnerRoles("bp-two", readRole())
                                .build())))
                .andExpect(status().isForbidden());

        verify(searchAuditCasesUseCase, never()).search(any());
    }

    @Test
    void givenUnknownFilterCategory_whenSearching_thenReturnsBadRequest() throws Exception {
        mockMvc.perform(get(AUDIT_CASE_SEARCH_URL)
                        .with(authentication(employeeAuthenticationToken()))
                        .param("filter", "{\"uid\":\"overview\",\"categories\":[{\"category\":\"unknown\",\"items\":[\"x\"]}]}"))
                .andExpect(status().isBadRequest());

        verify(searchAuditCasesUseCase, never()).search(any());
    }

    @Test
    void givenUnknownEmptyFilterCategory_whenSearching_thenReturnsBadRequest() throws Exception {
        mockMvc.perform(get(AUDIT_CASE_SEARCH_URL)
                        .with(authentication(employeeAuthenticationToken()))
                        .param("filter", "{\"uid\":\"overview\",\"categories\":[{\"category\":\"unknown\",\"items\":[]}]}"))
                .andExpect(status().isBadRequest());

        verify(searchAuditCasesUseCase, never()).search(any());
    }

    private JeapAuthenticationToken employeeAuthenticationToken() {
        return JeapAuthenticationTestTokenBuilder.create()
                .withUserRoles(readRole())
                .build();
    }

    private JeapAuthenticationToken businessPartnerAuthenticationToken(final String businessPartnerId) {
        return JeapAuthenticationTestTokenBuilder.create()
                .withBusinessPartnerRoles(businessPartnerId, readRole())
                .build();
    }

    private SemanticApplicationRole readRole() {
        return SemanticApplicationRole.builder()
                .system("prezius")
                .resource(AUDIT_CASE_READ_RESOURCE)
                .operation(READ_OPERATION)
                .build();
    }
}
