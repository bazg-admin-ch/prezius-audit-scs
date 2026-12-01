package ch.admin.bazg.prezius.audit.application.implementation.cancelauditcase;

import ch.admin.bazg.prezius.audit.application.ports.in.usecase.CancelAuditCaseUseCase;
import ch.admin.bazg.prezius.audit.application.ports.out.message.PublishAuditCaseCanceledEventPort;
import ch.admin.bazg.prezius.audit.application.ports.out.persistence.GetAuditCasePort;
import ch.admin.bazg.prezius.audit.domain.exception.AuditCaseNotFoundException;
import ch.admin.bazg.prezius.audit.domain.exception.AuditStatusTransitionNotAllowedException;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ApplicationAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.persisted.AuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCase;
import ch.admin.bazg.prezius.audit.domain.persisted.ManualAuditCaseGenerator;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CancelAuditCaseHandlerTest {

    @Mock
    private GetAuditCasePort getAuditCasePort;

    @Mock
    private PublishAuditCaseCanceledEventPort publishAuditCaseCanceledEventPort;

    @InjectMocks
    private CancelAuditCaseHandler handlerUnderTest;

    @Test
    void givenManualCase_whenCancel_thenSetsCanceledStateAndPublishesEvent() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate();
        when(getAuditCasePort.getById(auditCase.getId())).thenReturn(Optional.of(auditCase));

        handlerUnderTest.cancel(new CancelAuditCaseUseCase.Input(auditCase.getId(), "No longer required"));

        assertThat(auditCase.getStatus()).isEqualTo(AuditStatus.CANCELED);
        assertThat(auditCase.getCancelReason()).isEqualTo("No longer required");
        assertThat(auditCase.getCanceledAt()).isNotNull();
        verify(publishAuditCaseCanceledEventPort).publishAuditCaseCanceledEvent(same(auditCase));
    }

    @Test
    void givenApplicationCase_whenCancel_thenPublishesCanceledEvent() {
        final ApplicationAuditCase auditCase = ApplicationAuditCaseGenerator.generate();
        when(getAuditCasePort.getById(auditCase.getId())).thenReturn(Optional.of(auditCase));

        handlerUnderTest.cancel(new CancelAuditCaseUseCase.Input(auditCase.getId(), "No longer required"));

        verify(publishAuditCaseCanceledEventPort).publishAuditCaseCanceledEvent(same(auditCase));
    }

    @Test
    void givenCanceledCase_whenCancel_thenLeavesStateAndDoesNotPublishEvent() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.status(AuditStatus.CANCELED).cancelReason("Existing reason"));
        when(getAuditCasePort.getById(auditCase.getId())).thenReturn(Optional.of(auditCase));

        handlerUnderTest.cancel(new CancelAuditCaseUseCase.Input(auditCase.getId(), "New reason"));

        assertThat(auditCase.getCancelReason()).isEqualTo("Existing reason");
        verify(publishAuditCaseCanceledEventPort, never()).publishAuditCaseCanceledEvent(any(AuditCase.class));
    }

    @Test
    void givenClosedCase_whenCancel_thenThrowsAndLeavesState() {
        final ManualAuditCase auditCase = ManualAuditCaseGenerator.generate(
                builder -> builder.status(AuditStatus.CLOSED));
        when(getAuditCasePort.getById(auditCase.getId())).thenReturn(Optional.of(auditCase));

        assertThatThrownBy(() -> handlerUnderTest.cancel(
                new CancelAuditCaseUseCase.Input(auditCase.getId(), "No longer required")))
                .isInstanceOf(AuditStatusTransitionNotAllowedException.class);
        assertThat(auditCase.getStatus()).isEqualTo(AuditStatus.CLOSED);
        verify(publishAuditCaseCanceledEventPort, never()).publishAuditCaseCanceledEvent(any(AuditCase.class));
    }

    @Test
    void givenUnknownCase_whenCancel_thenThrowsNotFound() {
        final UUID auditCaseId = UUID.randomUUID();
        when(getAuditCasePort.getById(auditCaseId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> handlerUnderTest.cancel(
                new CancelAuditCaseUseCase.Input(auditCaseId, "No longer required")))
                .isInstanceOf(AuditCaseNotFoundException.class);
    }
}
