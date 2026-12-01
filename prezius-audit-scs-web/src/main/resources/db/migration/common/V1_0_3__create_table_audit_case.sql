CREATE TABLE audit_case
(
    id                                    UUID PRIMARY KEY,
    origin                                VARCHAR(20)  NOT NULL,
    legal_basis                           VARCHAR(10)  NOT NULL,
    business_id                           VARCHAR(30)  NOT NULL,
    application_business_id               VARCHAR(255),
    status                                VARCHAR(30)  NOT NULL,
    business_partner_id                   VARCHAR(255) REFERENCES business_partner (id) NOT NULL,
    audit_on                              DATE,
    audit_duration_in_days                NUMERIC,
    scheduling_mode                       VARCHAR(20),
    scheduling_status                     VARCHAR(30),
    scheduling_requested_range_start_on   DATE,
    scheduling_requested_range_end_on     DATE,
    scheduling_requested_audit_on         DATE,
    scheduling_message_to_bp              VARCHAR(1000),
    cancel_reason                         VARCHAR(1000),
    canceled_at                           TIMESTAMP,
    started_at                            TIMESTAMP,
    closed_at                             TIMESTAMP,
    created_at                            TIMESTAMP    NOT NULL,
    modified_at                           TIMESTAMP    NOT NULL,
    audit_date_reminder_required          BOOLEAN      NOT NULL DEFAULT FALSE,
    audit_date_reminder_sent_at           TIMESTAMP,
    application_id                        UUID,
    registration_detail_type              VARCHAR(255),
    application_type                      VARCHAR(30),
    subject_registration_expires_on       DATE,
    CONSTRAINT uq_audit_case_business_id UNIQUE (business_id)
);

CREATE INDEX audit_case_business_partner_id ON audit_case (business_partner_id);

CREATE TABLE audit_case_scheduling_proposed_dates
(
    audit_case_id       UUID NOT NULL REFERENCES audit_case (id),
    proposed_audit_date DATE NOT NULL
);

CREATE INDEX audit_case_scheduling_proposed_dates_audit_case_id ON audit_case_scheduling_proposed_dates (audit_case_id);
