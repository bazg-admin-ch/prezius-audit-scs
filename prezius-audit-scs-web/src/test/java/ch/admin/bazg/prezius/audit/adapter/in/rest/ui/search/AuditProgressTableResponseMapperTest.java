package ch.admin.bazg.prezius.audit.adapter.in.rest.ui.search;

import ch.admin.bazg.prezius.audit.api.ui.model.ProgressStepDto;
import ch.admin.bazg.prezius.audit.application.ports.in.usecase.ResolveProgressTableUseCase;
import ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.List;

import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep.StepState.ACTIVE;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep.StepState.COMPLETED;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStep.StepState.UPCOMING;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStepKey.PERFORM_AUDIT;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStepKey.SCHEDULE_AUDIT_DATE;
import static ch.admin.bazg.prezius.audit.domain.valueobject.AuditProgressStepKey.SUBMIT_AUDIT_DOCUMENTS;
import static org.assertj.core.api.Assertions.assertThat;

class AuditProgressTableResponseMapperTest {

    private final AuditProgressTableResponseMapper mapper = Mappers.getMapper(AuditProgressTableResponseMapper.class);

    @Test
    void givenProgressSteps_whenMapping_thenPreservesKeysStatesAndOrder() {
        final var output = new ResolveProgressTableUseCase.Output(List.of(
                new AuditProgressStep(SCHEDULE_AUDIT_DATE, COMPLETED),
                new AuditProgressStep(SUBMIT_AUDIT_DOCUMENTS, ACTIVE),
                new AuditProgressStep(PERFORM_AUDIT, UPCOMING)));

        assertThat(mapper.toDto(output).getSteps()).containsExactly(
                new ProgressStepDto("scheduleAuditDate", ProgressStepDto.StepStateEnum.COMPLETED),
                new ProgressStepDto("submitAuditDocuments", ProgressStepDto.StepStateEnum.ACTIVE),
                new ProgressStepDto("performAudit", ProgressStepDto.StepStateEnum.UPCOMING));
    }

    @Test
    void givenCanceledProgress_whenMapping_thenPreservesEmptySteps() {
        assertThat(mapper.toDto(new ResolveProgressTableUseCase.Output(List.of())).getSteps()).isEmpty();
    }
}
