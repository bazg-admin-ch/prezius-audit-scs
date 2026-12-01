ALTER TABLE audit_case ADD COLUMN document_review_status VARCHAR(30);
ALTER TABLE audit_case ADD COLUMN document_review_last_requested_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE audit_case ADD COLUMN document_review_last_request_remark VARCHAR(1000);
ALTER TABLE audit_case ADD COLUMN report_uploaded BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE audit_case_flagged_file_name
(
    audit_case_id UUID         NOT NULL REFERENCES audit_case (id),
    file_name     VARCHAR(255) NOT NULL
);

CREATE INDEX audit_case_flagged_file_name_audit_case_id ON audit_case_flagged_file_name (audit_case_id);

CREATE TABLE audit_case_uploaded_file
(
    file_id       UUID PRIMARY KEY,
    audit_case_id UUID         NOT NULL REFERENCES audit_case (id),
    file_name     VARCHAR(255) NOT NULL,
    uploaded_at   TIMESTAMP    NOT NULL
);

CREATE INDEX audit_case_uploaded_file_audit_case_id ON audit_case_uploaded_file (audit_case_id);
