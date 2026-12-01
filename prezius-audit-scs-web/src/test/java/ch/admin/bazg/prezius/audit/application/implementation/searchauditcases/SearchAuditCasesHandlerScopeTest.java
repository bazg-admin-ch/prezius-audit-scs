package ch.admin.bazg.prezius.audit.application.implementation.searchauditcases;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.SearchAuditCasesUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.SearchAuditCasesPort;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseAccessDeniedException;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class SearchAuditCasesHandlerScopeTest {

    @Test
    void givenBusinessPartnerWithoutAllowedScope_whenSearching_thenAccessIsDenied() {
        final SearchAuditCasesHandler handler = new SearchAuditCasesHandler(
                mock(SearchAuditCasesPort.class),
                new DetermineOpenAuditCaseActionsService());
        final SearchAuditCasesUseCase.Input input = SearchAuditCasesUseCase.Input.builder()
                .filter(SearchAuditCasesUseCase.Filter.builder().build())
                .pageIndex(0)
                .pageSize(10)
                .authenticatedActorType(ActorType.BUSINESS_PARTNER)
                .build();

        assertThatThrownBy(() -> handler.search(input))
                .isInstanceOf(AuditCaseAccessDeniedException.class);
    }
}
