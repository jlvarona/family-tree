-- FT-016: activity feed and revert.
--
-- * The feed reads one tree's entries newest first, paged by (at, id): this index serves
--   both the order and the keyset cursor.
-- * reverts_entry_id: on an entry written by a revert, the entry it reverted (same tree).
--   Null for every other entry, including all entries written before this migration.
--   A revert is itself an ordinary entry (CREATE, UPDATE or DELETE of the record), so
--   reverting it redoes the change.

create index audit_log_tree_at_idx on audit_log (tree_id, at desc, id desc);

alter table audit_log add column reverts_entry_id uuid references audit_log (id);
