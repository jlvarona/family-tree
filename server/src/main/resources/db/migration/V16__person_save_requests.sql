-- FT-132: retry-safe person saves. A person create (with its optional birth and death events)
-- and a person save with life dates (`PUT …/people/{id}/with-life-dates`) claim a client
-- request ID like FT-113's relationship creates. They record the person and, for a queued save,
-- every proposal it stored (one per changed part).
alter table write_request drop constraint write_request_operation_check;
alter table write_request add constraint write_request_operation_check
    check (operation in ('CREATE_UNION', 'ADD_CHILD', 'CREATE_UNION_WITH_CHILD', 'CREATE_PERSON', 'SAVE_PERSON'));
alter table write_request add column person_id uuid;
alter table write_request add column proposal_ids uuid[];
