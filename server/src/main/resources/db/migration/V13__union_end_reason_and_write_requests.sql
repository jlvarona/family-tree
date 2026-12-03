-- FT-113: the partner vocabulary of the FT-110 contract, and request IDs for retry-safe creates.
--
-- 1. Union types become MARRIED, PARTNERS and UNKNOWN (shown as Marriage, Partnership,
--    Unknown), and how a relationship ended is its own nullable column. A former DIVORCED
--    union becomes a marriage that ended in divorce; its end date stays exactly as stored
--    (often none). "Ended" is derived (an end date or an end reason), so no flag is added.
--    Versions don't change: the union means the same, and a client that read it before
--    still sends a matching version (the server reads DIVORCED as MARRIED + DIVORCE).
--    V1 declared the type check inline, so PostgreSQL named it union_record_type_check.

alter table union_record add column end_reason text
    constraint union_record_end_reason_check check (end_reason in ('UNKNOWN', 'DIVORCE', 'SEPARATION', 'DEATH'));

update union_record set type = 'MARRIED', end_reason = 'DIVORCE' where type = 'DIVORCED';

alter table union_record drop constraint union_record_type_check;

alter table union_record add constraint union_record_type_check check (type in ('MARRIED', 'PARTNERS', 'UNKNOWN'));

-- 2. One row per create sent with a client request ID: union create, child-link create and
--    the one-step family-and-child save. Written in the write's own transaction, so a
--    repeated delivery of the same ID by the same account in the same tree finds what the
--    first one did (union, child link or queued proposal) and returns it instead of
--    creating another. fingerprint is a SHA-256 of the operation, its path target and the
--    body without the ID: the same ID with another body is a 409. Rows are kept 7 days
--    (user decision): writes delete expired rows of their tree before claiming an ID.
--    The result columns aren't foreign keys: the records can be removed later, and a retry
--    then answers 409 (REQUEST_ALREADY_APPLIED) rather than creating them again.

create table write_request (
    tree_id      uuid        not null references tree (id),
    account_id   uuid        not null references account (id),
    request_id   uuid        not null,
    operation    text        not null check (operation in ('CREATE_UNION', 'ADD_CHILD', 'CREATE_UNION_WITH_CHILD')),
    fingerprint  text        not null,
    union_id     uuid,
    child_id     uuid,
    proposal_id  uuid,
    created_at   timestamptz not null default now(),
    primary key (tree_id, account_id, request_id)
);

create index write_request_tree_created_idx on write_request (tree_id, created_at);
