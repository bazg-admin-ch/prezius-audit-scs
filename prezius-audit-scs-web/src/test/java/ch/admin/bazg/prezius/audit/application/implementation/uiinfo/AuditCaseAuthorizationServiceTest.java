package ch.admin.bazg.prezius.audit.application.implementation.uiinfo;

import ch.admin.bazg.prezius.audit.application.ports.common.AuditCaseAuthorizationServiceInput;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetAuditCasePort;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseAccessDeniedException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotOwnedByBusinessPartnerException;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.ActorType;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuditCaseAuthorizationServiceTest {

    private final GetAuditCasePort getAuditCasePort = mock(GetAuditCasePort.class);
    private final AuditCaseAuthorizationService serviceUnderTest =
            new AuditCaseAuthorizationService(getAuditCasePort);

    @Test
    void givenEmployeeInput_whenGettingAuditCase_thenReturnsStoredCase() {
        final AuditCase auditCase = ManualAuditCaseGenerator.generate();
        when(getAuditCasePort.getById(auditCase.getId())).thenReturn(Optional.of(auditCase));

        assertThat(serviceUnderTest.getAuditCase(new AuditCaseAuthorizationServiceInput(
                auditCase.getId(), ActorType.EMPLOYEE_EMK, null))).isSameAs(auditCase);
    }

    @Test
    void givenOwningBusinessPartnerInput_whenGettingAuditCase_thenReturnsStoredCase() {
        final AuditCase auditCase = ManualAuditCaseGenerator.generate();
        when(getAuditCasePort.getById(auditCase.getId())).thenReturn(Optional.of(auditCase));

        assertThat(serviceUnderTest.getAuditCase(new AuditCaseAuthorizationServiceInput(
                auditCase.getId(),
                ActorType.BUSINESS_PARTNER,
                auditCase.getBusinessPartner().getId()))).isSameAs(auditCase);
    }

    @Test
    void givenDifferentBusinessPartnerInput_whenGettingAuditCase_thenThrowsOwnershipException() {
        final AuditCase auditCase = ManualAuditCaseGenerator.generate();
        when(getAuditCasePort.getById(auditCase.getId())).thenReturn(Optional.of(auditCase));

        assertThatThrownBy(() -> serviceUnderTest.getAuditCase(new AuditCaseAuthorizationServiceInput(
                auditCase.getId(), ActorType.BUSINESS_PARTNER, "other-business-partner")))
                .isInstanceOf(AuditCaseNotOwnedByBusinessPartnerException.class);
    }

    @Test
    void givenUnknownAuditCaseId_whenGettingAuditCase_thenThrowsNotFoundException() {
        final UUID auditCaseId = UUID.randomUUID();
        when(getAuditCasePort.getById(auditCaseId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> serviceUnderTest.getAuditCase(new AuditCaseAuthorizationServiceInput(
                auditCaseId, ActorType.EMPLOYEE_EMK, null)))
                .isInstanceOf(AuditCaseNotFoundException.class);
    }

    @Test
    void givenUnsupportedActor_whenGettingAuditCase_thenThrowsAccessDeniedException() {
        final AuditCase auditCase = ManualAuditCaseGenerator.generate();
        when(getAuditCasePort.getById(auditCase.getId())).thenReturn(Optional.of(auditCase));

        assertThatThrownBy(() -> serviceUnderTest.getAuditCase(new AuditCaseAuthorizationServiceInput(
                auditCase.getId(), ActorType.SYSTEM, null)))
                .isInstanceOf(AuditCaseAccessDeniedException.class);
    }
}
