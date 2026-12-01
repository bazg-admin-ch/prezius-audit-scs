package ch.admin.bazg.prezius.audit.domain.valueobject;

public record AuditProgressStep(AuditProgressStepKey labelKey, StepState stepState) {

    public enum StepState {
        COMPLETED,
        ACTIVE,
        UPCOMING
    }
}
