set referential_integrity false;

truncate table idempotent_processing;
truncate table shedlock;
truncate table deferred_message;
truncate table audit_case_scheduling_proposed_dates;
truncate table audit_case;
truncate table business_partner;

set referential_integrity true;
