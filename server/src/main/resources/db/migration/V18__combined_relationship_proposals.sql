-- FT-122: a new family and a child's link to it (FT-113's one-step save) can be queued as one
-- change proposal, approved or rejected as a whole. Only the allowed operations change.

alter table change_proposal drop constraint change_proposal_operation_check;

alter table change_proposal
    add constraint change_proposal_operation_check check (operation in (
        'UPDATE_PERSON', 'DELETE_PERSON',
        'CREATE_UNION', 'UPDATE_UNION', 'DELETE_UNION',
        'ADD_CHILD', 'UPDATE_CHILD', 'DELETE_CHILD',
        'CREATE_EVENT', 'UPDATE_EVENT', 'DELETE_EVENT',
        'CREATE_CITATION',
        'CREATE_UNION_WITH_CHILD'));
