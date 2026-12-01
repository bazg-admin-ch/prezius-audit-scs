package ch.admin.bazg.prezius.audit.domain.valueobject;

public enum AuditOverviewAction {
    SCHEDULE_AUDIT,
    CONFIRM_PROPOSED_DATES,
    RESPOND_TO_DATE_REQUEST,
    UPLOAD_DOCUMENTS,
    REVIEW_DOCUMENTS;

    public int sortRank() {
        return switch (this) {
            case SCHEDULE_AUDIT -> 1;
            case RESPOND_TO_DATE_REQUEST -> 2;
            case CONFIRM_PROPOSED_DATES -> 3;
            case UPLOAD_DOCUMENTS -> 4;
            case REVIEW_DOCUMENTS -> 5;
        };
    }
}
