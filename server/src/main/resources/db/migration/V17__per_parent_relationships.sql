-- FT-112: a child's relationship to each parent of a family (FT-111 contract; decisions
-- table, "Per-parent child relationships (FT-111)").
--
-- 1. Discard (user decision, 2026-12-12; all existing data is disposable test data): every
--    child link held one family-level relation, which says nothing reliable about each
--    parent, so no entry is derived from it. Every child link goes, with the proposals that
--    create, change or remove one and the retry records of child-link creates. People,
--    families, events, citations and media stay. Audit entries stay as written (immutable):
--    their snapshots still show the old relation, and reverting a child-link entry written
--    before this migration is refused as unreadable. Each affected tree's graph generation
--    advances, so cached grant scopes that counted those links are rebuilt (FT-010).

update tree_graph_generation g set generation = generation + 1
where exists (select 1 from union_child uc where uc.tree_id = g.tree_id);

delete from write_request where operation in ('ADD_CHILD', 'CREATE_UNION_WITH_CHILD');

delete from change_proposal where operation in ('ADD_CHILD', 'UPDATE_CHILD', 'DELETE_CHILD');

delete from union_child;

alter table union_child drop column relation;

-- 2. One row per recorded parent of a link: the child's relationship to that parent, a
--    partner of the family. A partner with no row is "Not specified". The rows are part of
--    the link: they have no version of their own (the link's version covers them, so one
--    version, one audit entry, one revert and one proposal per change), go with the link
--    (deleted or retargeted by a merge through the cascades) and are written only by the
--    link's own writers. The parent is a same-tree person; that it is a partner of the
--    family is checked by every writer (the union's partners are two nullable columns),
--    and a union update can't remove a partner who still has rows (409).

alter table union_child add constraint union_child_key_tree_unique unique (union_id, child_id, tree_id);

create table union_child_parent (
    tree_id    uuid not null references tree (id),
    union_id   uuid not null,
    child_id   uuid not null,
    parent_id  uuid not null,
    relation   text not null
        constraint union_child_parent_relation_check check (relation in ('BIRTH', 'ADOPTED', 'STEP', 'FOSTER')),
    primary key (union_id, child_id, parent_id),
    constraint union_child_parent_link_fkey
        foreign key (union_id, child_id, tree_id) references union_child (union_id, child_id, tree_id)
            on delete cascade on update cascade,
    constraint union_child_parent_parent_same_tree_fkey
        foreign key (parent_id, tree_id) references person (id, tree_id),
    constraint union_child_parent_not_self_check check (parent_id <> child_id)
);

create index union_child_parent_tree_idx on union_child_parent (tree_id);
create index union_child_parent_parent_idx on union_child_parent (parent_id);
