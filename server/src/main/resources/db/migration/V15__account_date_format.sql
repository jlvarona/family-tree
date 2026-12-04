-- FT-141: each account's date format (decisions table, "Dates: storage, validation and
-- format"). It decides how dates are written for that person (display and entry); stored
-- dates stay ISO 8601 (FT-140). AUTO, the default, follows the platform's locale.
alter table account
    add column date_format text not null default 'AUTO'
        constraint account_date_format_check check (date_format in (
            'AUTO', 'DAY_MONTH_YEAR', 'MONTH_DAY_YEAR', 'YEAR_MONTH_DAY', 'MONTH_NAME'));

-- An account belongs to no tree, so its own changes can't go in the tree-scoped audit_log
-- (tree_id is required there). Immutable, append-only, written in the same transaction as
-- the change it describes (AGENTS.md "Every write is audited"). Never updated or deleted.
create table account_audit (
    id           uuid        primary key default gen_random_uuid(),
    account_id   uuid        not null references account (id),
    field        text        not null,
    before_value text,
    after_value  text,
    at           timestamptz not null default now()
);

create index account_audit_account_idx on account_audit (account_id, at desc);
