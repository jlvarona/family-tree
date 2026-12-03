# Family Tree SaaS — Concept & Architecture

Last updated: 2026-11-18 · Live version: https://claude.ai/artifact/UEGgKDMKLry47RfF9imFtZ

## Vision

A multi-tenant SaaS where a family builds one shared tree with photos and life stories, and invites relatives to view or edit only the branches they belong to. Kotlin on the server, Kotlin Multiplatform on the clients, so web, Android and iOS share one codebase for models, validation and the tree layout engine.

**Working name:** TBD (e.g. Rootline, Kinfolk, Lineage).

**Who it is for**

- **Tree owner** — the family historian who creates the tree and invites people.
- **Collaborators** — relatives who add their own branch, photos and stories.
- **Viewers** — family who just want to browse, often on a phone.

**What sets it apart**

- Branch-scoped permissions: "Aunt Maria can edit Mom's side only; cousins can view everything."
- Any person can be the focal point: ancestors only, descendants only, maternal or paternal side, from anyone in the tree.
- Stories first: each person has a rich bio, a timeline of life events and a photo gallery, not just names and dates.

## MVP features

The MVP proves three things: building a tree is easy, branch views are instant, and sharing a branch is safe.

| Area | MVP | Later |
| --- | --- | --- |
| People | Name(s), sex, birth/death dates and places, living flag, bio (rich text), profile photo | Alternate names, occupations, custom facts |
| Relationships | Parents, partners (married/divorced/partner), children; adoptive/step/foster | Twins, DNA matches, uncertain parentage |
| Media | Photo upload, per-person gallery, tag several people in one photo | Documents, audio/video, face detection, crop-to-avatar |
| Tree views | Full tree, ancestors, descendants, maternal side, paternal side, re-centre on anyone | Fan chart, hourglass, timeline, map of places |
| Collaboration | Invite by email/link, roles, branch-scoped grants, change proposals, activity feed | Comments, live presence |
| Import/export | None at launch | GEDCOM 7, PDF/print charts, photo book |
| Accounts | Invite-only sign-up, email + Google/Apple login | Teams/organisations, genealogist pro accounts |
| Search | By name, date range, place | Full-text over bios |

Also in the MVP:

- **Duplicate check**: when someone adds a person, fuzzy-match on name, dates, places and parents, and warn before a second copy is created; offer a merge instead.
- **Spanish and English**: full UI localisation, plus names stored as given names + paternal surname + maternal surname, so Spanish naming displays and sorts correctly.
- **Sources and citations**: attach a source (e.g. a birth certificate or census record) to any fact (a date, place, relationship), with page/detail, a confidence level and an optional scan of the document.

## Branches and permissions

One concept drives both the views and the sharing: a **branch** is an anchor person plus a direction. The same definition that draws "Mom's side" on screen also decides who may edit it.

**Branch definition**

| Field | Values | Example |
| --- | --- | --- |
| Anchor | Any person | Mom |
| Direction | Ancestors, descendants, ancestors + their descendants ("side"), whole tree | Ancestors + their descendants |
| Depth | Unlimited or N generations | 4 generations up |
| Include partners | Yes/no | Yes (spouses of blood relatives) |

"Maternal side of me" = anchor Mom, direction ancestors + their descendants: grandparents, aunts, uncles and cousins on her side, nothing on Dad's side.

**Roles**

| Role | Can do | Scope |
| --- | --- | --- |
| Owner | Everything, delete tree, transfer ownership, approve anywhere | Whole tree |
| Admin | Invite, manage grants, edit anyone | Whole tree |
| Branch owner | Approve proposals and grant access inside the branch they own | Owned branch |
| Contributor | Edit live in home branch; propose changes elsewhere | Home branch + grants |
| Viewer | Read only | Granted branches |

**Rules**

- A member holds one or more **grants** (role + branch). Grants union; the highest role on a person wins.
- Editing a relationship needs edit rights on at least one end. A person added inside a branch is automatically inside it.
- **Living people are private by default**: outside a grant that covers them, they show as "Private" with no dates, photos or bio.
- Grant scopes are resolved to a set of person IDs and cached; the cache is rebuilt when relationships change.
- Every change is written to an audit log (who, what, before/after), so any edit can be reverted.

**Edit approval: home branch vs. the rest**

- Every member's account is **linked to their own person** in the tree; their home branch is derived from that link, with no manual setup.
- **Home branch** = their parents and the parents' descendants (siblings, nieces/nephews, own children and partners).
- Edits inside the home branch go live immediately.
- Owning a higher branch (e.g. a grandparent's line) must be granted by the tree owner or the owner of that branch.
- Edits outside the home branch become a **change proposal**, approved by the owner of that branch or the tree owner. A branch owner approves only inside the branch they own.
- People without an account (deceased relatives, children) can be edited by any contributor on the branch they sit in, as well as its owners.
- Proposals show a before/after diff and can be approved per field.

## Data model

Families are modelled the way GEDCOM does: people connect through **Union** records (two partners + their children), not direct parent edges. This handles remarriage, half-siblings and adoption cleanly and keeps a later GEDCOM import/export nearly 1:1.

| Entity | Key fields | Notes |
| --- | --- | --- |
| Account | id, oidc_issuer + oidc_subject, email, name, locale | A login; can belong to many trees. Found by the verified issuer + subject; email is profile data |
| Tree | id, name, owner_account_id, settings | Tenant boundary; every row below carries tree_id |
| Membership | tree_id, account_id, person_id, status, version | person_id = the member's own person (drives home branch); a person is linked to at most one member (FT-011, V9) |
| Grant | membership (tree_id + account_id), role, anchor_person_id, direction, depth, include_partners, version | Branch-scoped permission. FT-010 (V7, V8) stores it as `tree_grant` |
| GrantScope (cache) | grant_id, tree_id, person_id; stamp: grant version + tree graph generation | Resolved person set, used only while both stamps are current; otherwise computed in the reader's snapshot or refreshed (FT-010) |
| Invitation | tree_id, email, token, person_id, proposed grants, expires_at | Email or shareable link. FT-011 (V9) stores only a SHA-256 digest of the token; the row exists only while pending (accepting or revoking deletes it) |
| Person | id, tree_id, given_names, surname_paternal, surname_maternal, sex, is_living, profile_media_id, bio (rich text JSON), created_by | |
| Event | person_id or union_id, type, date, place_id, notes | Dates as GEDCOM-style text + sortable range ("abt 1890") |
| Union | id, tree_id, partner1_id, partner2_id, type, start/end | Married, divorced, partners, unknown |
| UnionChild | union_id, child_id, relation (birth, adopted, step, foster) | |
| Place | id, name, hierarchy, lat/lng | Shared within a tree |
| Media | id, tree_id, purpose, status, storage_key, mime, width/height, caption, date | Files in S3. FT-008 (V6) has purpose, status, keys, type, sizes, dimensions and hash; caption and date come with the gallery |
| MediaTag | media_id, person_id, region (optional box) | One photo, many people |
| Source | id, tree_id, title, type, author, publisher, repository, url, date | Reused across many facts |
| Citation | source_id, target (person, event or union), page/detail, confidence (0–3), note, media_id | Ties one fact to one source |
| ChangeProposal | tree_id, proposer, operation, target, base version, proposed values (the write's body), subjects, reason, status, reviewer, approved fields, version | Edits outside the caller's live reach. FT-014 (V10) stores it as `change_proposal`; subjects are not foreign keys, so a pending proposal never blocks a delete or merge |
| AuditLog | tree_id, actor, entity, before, after, at | Revert and activity feed |

Branch queries are recursive SQL over Union/UnionChild. Family trees are small graphs (typically under 50,000 people), so PostgreSQL with recursive CTEs is enough; no graph database needed.

## Architecture

Start as a **modular monolith** in Kotlin (Ktor), one PostgreSQL database, S3 for photos, and a Kotlin Multiplatform client shared across Android, iOS and web. Split modules into services only when load or team size demands it.

```mermaid
flowchart TB
  subgraph Clients["Clients: Compose Multiplatform"]
    A[Android] --- C
    I[iOS] --- C
    W["Web (Wasm), desktop-first"] --- C
    C["Shared core: API client, models, validation,<br/>tree layout engine, offline cache"]
  end
  Clients -- "HTTPS REST + WebSocket, JWT" --> B
  subgraph B["Backend: Ktor modular monolith"]
    M1[Identity] ~~~ M2[Trees and members] ~~~ M3[Genealogy graph] ~~~ M4[Permissions]
    M5[Media] ~~~ M6[Collaboration] ~~~ M7[Import / export] ~~~ M8[Billing, notify]
    WK["Background worker: grant scopes, thumbnails, email"]
  end
  B --> PG[(RDS PostgreSQL)]
  B --> S3[S3 + CloudFront]
  B --> AU["Auth (OIDC)"]
  B --> SES[Amazon SES]
  Clients -. "presigned photo upload" .-> S3
```

Every request passes through the Permissions module; photos upload straight from the client to S3 with presigned URLs.

**Technology choices**

| Layer | Choice | Why |
| --- | --- | --- |
| API server | Kotlin + Ktor, REST + OpenAPI, coroutines | Lightweight, shares kotlinx.serialization DTOs with the clients |
| Persistence | PostgreSQL 16, Exposed, Flyway. RDS for deployment | Recursive CTEs for branch queries. Row-level security is planned |
| Search | Postgres full-text + pg_trgm | Fuzzy name search and duplicate check without another system |
| Media | Amazon S3 + CloudFront, presigned uploads, thumbnail worker | Photos never pass through the API server |
| Background jobs | Amazon SQS (or a Postgres job table) + worker | Grant-scope rebuilds, thumbnails, emails |
| Real-time | WebSocket or SSE per tree | Collaborators see edits live |
| Auth | Keycloak OIDC with JWTs. Google and Apple sign-in are planned | Self-hosted provider for local development and production |
| Email | Amazon SES | Invites, notifications |
| Hosting | AWS: ECS Fargate, RDS PostgreSQL, S3 + CloudFront, Terraform | Simple to start, scales horizontally |
| Billing (later) | Stripe Checkout + webhooks | Per-tree subscription or paid storage |

**Backend modules**: identity, trees & membership, genealogy graph, permissions, media, collaboration (proposals, audit, activity), import/export, billing, notifications.

**Clients**

- **Shared KMP module**: API client (Ktor client), DTOs, validation, date parsing, permission checks for the UI, and the **tree layout engine** (positions people and union connectors for any branch view).
- **UI**: Compose Multiplatform for Android, iOS and desktop; web via Compose for Web (Wasm). Tree drawn on a Canvas with pan, zoom and lazy loading by generation.
- **Offline cache**: SQLDelight on mobile.
- **Web is desktop-first and full width**: the tree canvas fills the screen, with a side panel for the selected person, a mini-map and keyboard navigation. If Compose for Web falls short, a TypeScript front end uses the same OpenAPI contract.

**Security**

- Every query is filtered by tree_id and the caller's resolved grant scope, in one permissions layer, with Postgres row-level security as a backstop.
- Media URLs are short-lived signed URLs, checked against the visibility of the tagged people.
- Living-person redaction happens server-side, never in the client.

## SaaS, billing and privacy

Launch is free and invitation-only; trees are private, with no linking between families. Later, the tree becomes the unit of billing (subscription per tree or paid storage) and invited relatives stay free.

**Tenancy**: shared database, tree_id on every row, row-level security. One account can own or join many trees.

**Privacy and compliance**

- Living people hidden from anyone without a grant covering them; owners can mark any person private.
- GDPR/CCPA: data export, account deletion, and a request flow for a living person to ask to be removed.
- Photo metadata (EXIF GPS) stripped on upload unless the owner opts in.
- Encryption at rest and in transit; backups with point-in-time recovery.

## Roadmap

1. **Foundations** — accounts, trees, people, unions, events, sources; full-tree and ancestor/descendant views on web; photo upload.
2. **Branches and sharing** — invitations, account-to-person linking, home branches, grants, change proposals, living-person privacy, maternal/paternal views, audit log, duplicate check. Invite-only launch (ES/EN).
3. **Mobile** — Android and iOS from the same Compose code, offline cache, camera upload.
4. **Billing and import** — Stripe plans, usage limits, GEDCOM import/export. Opens to the public.
5. **Collaboration depth** — comments, live updates.
6. **Delight** — "How are we related?" calculator, memory prompts (text and voice answers added to bios), photo face suggestions, birthday and anniversary reminders, fan and hourglass charts, timelines and maps, print/PDF charts, photo books.

## Decisions

| Topic | Decision |
| --- | --- |
| Relationship editing contract (FT-110) | User decisions, 2026-12-02 (the recommendations), recorded in [`docs/design/relationship-editing.md`](design/relationship-editing.md) with the clickable prototype in `docs/prototypes/relationship-editing/`. **Partner types:** Marriage / Partnership / Unknown. Whether the relationship ended is its own choice ("Not ended, or not known" / "Ended"); when ended, the end date is optional and the reason is Unknown (default), Divorce, Separation or Death of a partner, shown with or without a date (revised after the PR #38 review: replaces "reason shown only with an end date" and the "not recorded" option). An end date never implies a reason and no date is invented. Existing `DIVORCED` unions become Marriage + ended + Divorce by a new migration that keeps the stored end date, including none (recommended in FT-113). **Child's relationship:** no default, labels Biological / Adopted / Step / Foster (stored `BIRTH` unchanged); one value per child link to the family in Milestone A. **Direction:** always asked with named choices, never from drag direction, position, age, name or sex. **Other parent:** existing partners first, then search, pick on tree, new person, or unspecified (no placeholder person); several families for a pair need a choice; a new family from parenthood has type Unknown. **Back/Cancel:** one unwinding order on every platform (menu, discard confirmation, nested view, editor, choosing, selection); Back from an unchanged editor returns to choosing the second person, Cancel leaves the flow; a changed draft asks before discarding; nothing saves on navigation; drafts stay in memory only. FT-110 is done (contract approved for merge, 2026-12-02); the other Milestone A stories were approved and ordered #18–#25, ahead of FT-030, on 2026-12-02. |
| Relationship editing direction (E8 planning) | User accepted the recommendations on 2026-12-02: connect people visually, then define the relationship in a contextual editor; provide a complete tap/click/keyboard alternative to dragging; connect children through a family junction; support different child relationship types for each parent. The current implementation still uses one family-level `UnionChild.relation`. [E8 and FT-110–FT-121 in the delivery log](delivery-log.md#e8--intuitive-relationship-editing-draft) are draft stories for the user's review, including platform-specific navigation. Detailed schema, legacy migration, proposal/transaction, vocabulary, dismissal, and native desktop host decisions remain review items; no model or application behavior has changed yet. **Review decisions, 2026-12-02:** E8 ships in two milestones: A, the new workflow on the current model (one family-level child relationship), then B, a relationship type for each parent (FT-111/FT-112). FT-113 saves a new family and child link in one transaction; a combined save that needs approval is refused until FT-122 queues it as one proposal. The native desktop host (FT-119) is a standalone story outside E8. *Add sibling* is a shortcut to a family link, not a relationship type; dragging into empty canvas creates a person; graph validation (self-links, cycles, duplicate links, a warning for more than two biological parents) lives in `:core`. Partner vocabulary is decided in FT-110 (recommended: Marriage / Partnership / Unknown plus an optional end reason). Milestone A was approved and ordered ahead of FT-030 (#18–#25) on 2026-12-02. *Add sibling* asks whether both parents or one are shared (a half-sibling goes to the shared parent's family with a different or unspecified second parent). Every create the editor sends (combined save, partnership-only, child link) is retry-safe through a client request ID, never by matching the partner pair, as repeated partnerships are supported. |
| Audience | Private family trees only |
| Member identity | Each account is linked to its own person in the tree |
| Home branch | Parents and their descendants; higher branches only when granted |
| Contributor edits | Live in their home branch; approval needed elsewhere |
| Approvers | Branch owner (only for their branch) or tree owner |
| People without accounts | Any contributor on the branch can edit them |
| Web | Desktop-first, uses the full screen |
| Business model | Free and invitation-only at launch; per-tree subscription or paid storage later |
| GEDCOM import | Not at launch |
| Duplicate check | In the MVP |
| Duplicate person merge (FT-007) | The tree owner chooses the surviving record and explicitly chooses the value to keep for each conflicting profile field, including living status. Common values carry forward. The owner confirms the merge after reviewing the choices. |
| Merge integrity (FT-007) | Profile fields are given names, each surname part, sex, living status and bio; an empty and a missing optional value are the same, and empty against a value is a difference that needs a choice. The server takes both reviewed versions with the choices as one decision (`409` if either person changed, `400` unless the choices name exactly the differing fields). Partner positions, child links, events, membership and person citations move to the survivor in one transaction. Unions, events and citations keep their IDs. A moved child link takes the composite key of the survivor. Every changed row with a version receives a new one, and the retired person is deleted. Two identical child links in one union collapse into the survivor's. A merge is a `409` that writes nothing when one person is a partner, parent or ancestor of the other, when both are children of one union with different relations, or when both are linked to member accounts. Since FT-008 the profile photo is one of the profile fields: different photos, or a photo against none, need an explicit choice, and the photo not chosen stays stored as unattached media (owner-readable only). Two unions with the same partners, or the merged person belonging to two families as a child, are allowed as before. Audit records the decision (`PersonMerge`) and every changed row. A per-tree advisory lock serializes merges with writers that add person references or ancestry edges |
| Languages | Spanish and English at launch |
| Sources and citations | Supported in the MVP |
| Cloud | AWS |
| Photo upload verification (FT-008) | Verify presigned photo uploads with a local S3-compatible service. Use runtime configuration for the photo store. AWS bucket, IAM and deployment configuration will be set separately. The local service and test fixture is SeaweedFS `weed mini` (`ghcr.io/chrislusf/seaweedfs:4.54`, loopback only, local-only credentials from the shell). Locally it is opt-in (Compose profile `media`) and refuses to start without both credentials; the server's bucket/CORS bootstrap only runs against an explicit local endpoint. The AWS S3 design is unchanged |
| Photo uploads (FT-008) | Owner-only presign and finalize, by tree. Clients send bytes straight to the store with presigned URLs; the API never carries them and never accepts a storage key. Finalization checks the exact declared size, the format, every pixel and the dimensions (JPEG baseline/progressive or PNG, up to 20 MiB and 50 MP), removes location and other hidden metadata (keeping only the Exif orientation), stores the cleaned file and only then marks it `READY`; it is safe to retry and a failure never makes anything readable. Unverified and rejected uploads are never readable. Readers get a 5-minute presigned `GET` only when they can see the photo's person or every person its citation is about; an unattached image is the owner's only. A media row is attached at most once and only for the purpose it was uploaded for |
| Photo location metadata (FT-008) | Always removed in FT-008. The concept's owner opt-in to keep location ("unless the owner opts in") is deferred until a story defines who may see a kept location |
| Auth provider | Keycloak, self-hosted, run via docker-compose for local dev and deployed alongside the server in production; OIDC discovery keeps the integration provider-agnostic if this changes later |
| API tokens (FT-067) | The API accepts only access tokens (`typ` = `Bearer`) whose `aud` contains the resource-server client ID (`family-tree-server`, set with `OIDC_AUDIENCE`), with a signature from the issuer's JWKS, the configured issuer and an `exp` that hasn't passed. Keycloak adds the audience to the browser client's access tokens through an audience mapper; ID and refresh tokens are rejected |
| Account identity (FT-003) | An account is identified by the access token's verified issuer and subject, unique as a pair and immutable once bound; the first request from a new identity creates its account atomically. Email is mutable profile data: not unique, refreshed from the token, and never used to find, link or transfer an account. Accounts created before FT-003 stay unbound until an operator binds them from an authoritative mapping (`resolve_legacy_account`, README "Resolving legacy accounts") |
| Persistence library | Exposed (JetBrains' Kotlin SQL library); Flyway for migrations |
| Web sign-in (FT-005) | The browser uses Keycloak's authorization code flow with PKCE (S256) for the public `family-tree-web` client, with Web Crypto randomness for `state`, `nonce` and the verifier and a verified callback `state`. No client secret in the frontend, tokens only in memory, nothing in `localStorage`, no token logging. A reload restores the session through Keycloak (`prompt=none`), and an expired session drops all user data from the UI. The existing realm configuration is authoritative |
| Web API routing (FT-005) | The web client calls `/api` on its own origin. In development the dev server on port 3000 proxies `/api` to the server on 8080; in production the same origin must route `/api/*` to the server. The API has no CORS configuration |
| Unions with a private partner (FT-005, FT-006) | The union's type and its partner and child links stay visible next to the private placeholder; its start and end dates are hidden. Clients show union dates only when both partners are visible to the caller, matching the server's redaction |
| Person page text (FT-006) | Bios, event notes and place names are untrusted: clients render them as plain text only (no HTML, Markdown or link parsing) after removing control characters and bidi override marks |
| Updates and versions (FT-001) | Person, union, child link, event, place and source updates are `PUT` replacements with the create route's fields and validation plus the `version` the client last read. Person, union, event and source use their existing `version` columns; place and child link got one in V4 (existing rows start at 1). An update applies only if that version is still stored, and increments it in the same conditional `UPDATE`. Otherwise it is a `409` with no change and no audit entry. A child link is identified by its union and child, so only its relation can change. Because that key can be deleted and created again, child-link versions are opaque change tokens from one database sequence (V5), issued on every insert and update: they increase, can skip numbers, and are never reused, so an old link's version can't change its replacement. Clients must send back the version they read, never compute one. Phase 1 updates were owner-only, like creates; since FT-012 they follow grant-based authorization (place and source updates: owner or whole-tree admin) |
| Deleting referenced records (FT-001) | Delete an unreferenced record when the caller can write and has the current version. Return `409` if another record in the tree still references it, including through a citation. Keep the record, its references and its audit history intact on conflict. Audit a successful deletion in the same transaction |
| Citation writers and deletes (FT-001, FT-002) | A citation's target has no foreign key, so a citation writer must, in the same transaction as the insert (or a retarget), lock the target row with `SELECT … FOR KEY SHARE` filtered by ID and `tree_id`, and return `404` if no row comes back. A delete's `DELETE` then waits for that writer, and the delete re-checks citations afterwards. FT-002 locks the source the same way, so a source deleted first is also a `404` |
| Grant scopes (FT-010) | A grant's branch resolves to its anchor plus its ancestors or descendants up to the depth (null = unlimited), a side (below), or every person in the tree for a whole-tree grant (depth ignored). When the grant includes partners, it adds the direct partners of those people last, and never a partner's own lineage, other children or other partners. Resolution stays inside the grant's tree at every step and ends on cycles in the data. Grant writes are owner-only and audited. Since FT-012 grants decide writes (below), since FT-013 living-person read redaction, and since FT-014 who reviews a proposal |
| Side branches (FT-010) | A side is the anchor and its ancestors up to the depth, plus every descendant of those people with no depth limit; the anchor's own descendants are included even when it has no recorded parents. Depth caps only the ascent. Source: `BranchDirection.SIDE` in `:core` ("ancestors of the anchor, plus all of their descendants"), the FT-015 story ("all of their descendants"), and the branch table above ("4 generations up"). Partners, when included, are added after the descendants, so nothing is walked upward from a partner |
| Branch traversal (FT-010) | Birth, adopted, step and foster child links count, following the existing ancestor and descendant views. A depth of N includes each person reachable within N generations on the bounded leg, even if a longer path also reaches them |
| Side views (FT-015) | A side view is the "Side branches" rule above applied to an explicitly chosen anchor: the anchor, its ancestors up to the depth (unlimited by default), all of their descendants, then, when asked, the anchor's and those people's direct partners, last. "Mum's side" is the side anchored at Mum: Dad appears only as her partner, and his own parents and lineage stay out. The server (`GET …/people/{personId}/side?depth=&partners=`) resolves it with the grant resolver in the reader's snapshot and redacts like every read; it includes the anchor. The web *Side* view asks for partners and no depth cap and draws the bundle's unions between the people returned, so hidden parents stay placeholders with their union's type and links. Neither server nor client derives a parent, mother or father from `partner1`/`partner2` or from `sex`; the user picks the anchor. Maternal/paternal shortcut (user decision, 2026-12-01): the selected person's panel offers one "Side of [parent]" per recorded parent, birth parents first, then adoptive, step and foster (labelled), each parent once under their closest relation; the user picks the parent, so nothing decides which parent is the mother or the father. A depth (generations up) control in the web view is a later story (FT-018); the route already accepts `depth` |
| Activity feed and revert (FT-016) | User decisions, 2026-12-01. **Who sees the feed:** the tree owner and whole-tree admins only (`TreeService.readManagedTree`); everyone else is refused like the other management lists. **Who reverts:** anyone who could make the reversing edit themselves, through the same write checks; since only the owner and whole-tree admins reach the feed, and both edit the whole tree live, a revert is always applied directly and never queued as a proposal. **What can be reverted:** graph records only: people, unions, child links, events, places, sources and citations (not a citation's update, which only merges make). A create is undone by deleting the record, an update by writing the stored "before" back, a delete by restoring the record with its original ID, its version continuing after the deleted one (review fix: starting again at 1 let an update prepared before the deletion overwrite edits made after the restore). Grants, invitations, memberships, photos (a person update that changed the profile photo), media, trees, proposals and merges are listed but not revertible; a person removed by a merge isn't restored. **Conflicts:** only an entity's latest audited change can be reverted; an older entry, or a record changed or removed since, is a `409` with nothing written. A revert is audited like any write and linked to the entry it undid (`reverts_entry_id`, V11), so reverting a revert redoes the change |
| Source types (FT-062) | User decision, 2026-12-01: keep the seven original types unchanged (vital record, census, church record, newspaper, family Bible, oral history, other) and add notarial records (protocolos notariales: wills, dowries, deeds), military records (service files, conscription lists, pensions), immigration and travel records (passenger lists, passports, naturalization) and cemetery records (burial registers, headstones), chosen because names follow Spanish naming and Spanish and Latin American records matter most. `SourceType` lists them with `OTHER` last; V12 replaces the source table's check constraint; clients label every type in English and Spanish and show an unknown name as "Other source" |
| Android client (FT-020) | User decisions, 2026-12-01. **Sign-in:** the shared PKCE sign-in (`SessionManager`) in a Chrome Custom Tab, for a separate public Keycloak client `family-tree-android` whose only redirect URI is the custom scheme `com.moxietech.familytree:/oauth/callback`; no AppAuth dependency. **Staying signed in:** the refresh token and ID-token facts are kept encrypted with an Android Keystore AES-GCM key (`SessionStore`), so a restart restores the session by refreshing it (never `prompt=none`); offline at start it stays signed in and reports the service unavailable; sign-out and every ended session clear it; app backup is off. **Scope:** parity with the web client, including proposals, activity, merges and profile photos through the system photo picker; screens switch to phone layouts below 600 dp (the selected person in a bottom sheet, tighter margins, pinch to zoom), tablets keep the desktop layout. **Invitation links** stay web links, accepted in the browser; opening them in the app (verified Android App Links) waits for deployment. The system Back button closes an open pane, then deselects, then walks the app's route history (`AppHistory`) |
| iOS client (FT-021) | User decisions, 2026-12-01. **Sign-in:** the shared PKCE sign-in in an `ASWebAuthenticationSession` sheet (not Safari), for a separate public Keycloak client `family-tree-ios` with the same custom-scheme redirect `com.moxietech.familytree:/oauth/callback`; a sheet closed without a redirect is a cancelled sign-in. **Staying signed in:** the refresh token and ID-token facts in the Keychain (`AfterFirstUnlockThisDeviceOnly`, never synced or restored onto another device), cleared on the first launch after an install; restored by refreshing, as on Android. **Scope:** parity with the Android app, with the same phone layouts; HEIC photos are converted to JPEG before upload; the edge-swipe back gesture closes a pane, then walks the route history. **Verification:** no macOS CI job for now (user's choice); the story is done when the shared tests pass, with the build and the simulator check recorded as pending until someone runs them on a Mac |
| Offline cache (FT-022) | User decisions, 2026-12-02 (the recommendations). **Read-only:** what was viewed while online stays readable on Android and iOS without a connection; edits stay online-only and never queue (queued offline edits would be a separate story). **What:** every read the app shows, saved when it is read and refreshed whenever it is read again (network first, the saved copy only when the server can't be reached); no background download of whole trees. Answers are stored exactly as the server sent them to this account, so its living-person redaction is kept. **Photos:** profile photos up to 50 MB, least recently used out first; citation scans online-only. **At rest:** the platform's file encryption and app-private storage (Android: the app's database directory, backup off; iOS: the Caches directory, not backed up); no SQLCipher. **Lifetime:** no expiry while signed in; a banner shows when the data shown was saved. One account only: sign-out, an ended session or another account signing in deletes it; a `403`/`404` for a tree, or a tree no longer listed, deletes that tree's data. The web and desktop keep no cache |
| Camera upload (FT-023) | User decisions, 2026-12-02 (the recommendations). **Where:** profile photos on Android and iOS, a *Take photo* action beside *Add photo*, shown only on a device with a camera; citation scans have no upload screen yet, and the web is unchanged (a phone browser's file chooser already offers the camera). **Size:** the shot is shrunk on the device to at most 2048 px on its long edge and sent as JPEG at quality 85 (orientation applied, no metadata copied), then goes through the FT-008 checks, presigned upload, server sanitizing and attach like a chosen file. **Not kept:** never saved to the gallery or Photos; Android's capture file in the app's cache is deleted after every shot, cancel or failure. **Permission:** Android uses the system camera app (`ACTION_IMAGE_CAPTURE` into a `FileProvider` file), so the app has no camera permission; iOS asks with `NSCameraUsageDescription` (English, Spanish). **Offline:** no queued uploads; without a connection the upload fails with the usual message |
| Grant scope cache (FT-010) | The resolved person set is derived data. A cached scope is used only while the grant's version and the tree's graph generation still equal the values it was built from; every write that can change a branch advances the generation in its own transaction. Cache rows never block a delete and are not references: they cascade with their person or grant. A grant's anchor is a real reference, so deleting the anchor person is a `409` |
| Merges and grant anchors (FT-010) | A merge whose retired person anchors a grant is a `409` that writes nothing, so a merge never moves a grant to another person implicitly. The owner re-anchors or removes the grant first. A grant anchored at the survivor stays as it is, and its scope follows the merged relationships |
| Invitation email claims (FT-011) | An email-addressed invitation is claimed only by a signed-in account whose access token, the same validated token whose issuer and subject identify the account, carries that address in `email` with `email_verified` as the JSON boolean `true`. A false, missing or non-boolean claim (including the string `"true"`) is unverified. Addresses are compared trimmed and with ASCII case folded, with no provider-specific aliases. A wrong or unverified address gets one generic `409`, writes nothing and leaves the invitation for the right account. Email never finds or links an account. Link invitations (no address) only need a signed-in account |
| Grant roles (FT-012) | ADMIN is a whole-tree role: it counts only on a `WHOLE_TREE` grant, where it edits everyone and tree-wide records. FT-010 and FT-011 stored any role on any branch, so an ADMIN grant on a limited branch can exist; it fails closed and carries no authority at all (not even a contributor's), and new grant writes and invitation proposals with one are a `400`. BRANCH_OWNER edits everyone in its branch live. CONTRIBUTOR edits the people in its branch who have no account (no membership is linked to them) live. VIEWER changes nothing. Decided by the user (2026-11-18): a linked member must hold an explicit CONTRIBUTOR or higher grant (CONTRIBUTOR, BRANCH_OWNER or whole-tree ADMIN) to edit their home branch; a linked member with no grant, or with only VIEWER grants, is read-only. Members with an editing grant can also edit the unattached people they created. A whole-tree ADMIN also manages access: it creates, lists and revokes invitations and creates, changes and removes grants (including other admins'), and its invitations stay valid only while it keeps that role. Branch owners don't manage grants or invitations yet (scoped delegation is a follow-up). Grants union and the highest role on a person wins. Shared rules: `:core` `GrantRules`, `EditAuthority`, `TreePermissions` |
| Grant-based authorization (FT-012) | Person, union, child-link, event and citation writes need live access to the record as stored and, for a replacement, as it will be: a person; at least one partner of a union; a partner or the child of a child link; the event's person or a partner of its union (before and after a move); a person a citation's target is about. A graph change by a non-tree-wide member must also not give them live access to anyone they couldn't edit before (attaching an existing person below or beside their branch), otherwise it is refused like an out-of-branch edit. Every out-of-branch change is a `403` that writes nothing unless change proposals are enabled (FT-014, below), when it is queued for review instead; an event the caller can't see is the missing-event `404`. The decision is made inside the write's READ COMMITTED transaction: a non-owner takes the tree's graph lock exclusive, then reads their membership and grants with the same `FOR SHARE` statements that lock them (a grant committed while that statement waits is not used), so no graph change, relink, redemption, merge or grant change commits in between. When the path names the record (updates, deletes, photos), the branch decision comes before the body's values and the `version` are validated. Places, sources and media uploads are tree-wide records (owner or whole-tree admin), and attaching an image to a person or a citation needs one of them too, because unattached images are owner-only. Invitations, grant writes and the member list need the owner or a whole-tree admin, behind the default-off invitation gate; admin management writes take the graph lock exclusive so two admins can't deadlock on each other's grants. Redemption rechecks, under locks, that the inviter is still the active owner or a whole-tree admin. Merges and member linking stay owner-only. Write responses go through the read policy (`ViewerPolicy`) except those that carry only the caller's own values (person create, events, citations). Invitations stay off for users (`INVITATIONS_ENABLED`) until FT-014 lands (FT-013 is done) |
| Grant-based living-person redaction (FT-013) | Deceased people are visible to every active member. A living person is visible to the tree owner and to an active member one of whose explicit grants with an effective role covers them: any role counts (VIEWER included), grants union, a whole-tree ADMIN covers everyone, and a stored ADMIN on a limited branch carries nothing (FT-012 fail-closed). The derived home branch is a write rule only: it reveals no one by itself, not even the member's own linked person. Reads decide from the FT-010 snapshot scopes in the same read-only REPEATABLE READ transaction as the membership check and the data they project; writes decide from the grants they locked, as the graph is after their own change. The response envelope is unchanged (placeholder "Private" with ID, tree, living status and version; events omitted; unions keep type and partner and child links, with dates only when both partners are visible; citations and scans only when every subject is visible; a hidden event reads as missing; unattached images stay the owner's only). Placeholders carry `redacted: true` (omitted when false), and clients render that flag with their localized label instead of recomputing privacy from ownership or names. Writers can't change privacy indirectly: a graph change by a member who isn't tree-wide must not reveal a living person who was hidden from them (checked after the change under the same graph lock and locked grants, like FT-012's edit-reach rule; their own unattached creations are exempt, so create-then-attach still works); a writer who can't see a living person can't mark them deceased; a union update can't remove a partner hidden from the writer, and an event update can't move the event off a hidden person, because the record keeps its ID, events, citations and scans. These are `403`s that write nothing; with change proposals enabled (FT-014) they are queued as `REVEALS_PRIVATE` proposals for the branch or tree owner. Write responses show only people the writer sees both before and after their change. Media: a revocation stops new download links at once, but a presigned `GET` already issued (FT-008, 5 minutes) stays usable until it expires; this applies to photos and citation scans alike |
| Change proposals (FT-014) | Part of the sharing workflow behind the default-off `INVITATIONS_ENABLED`, which turns invitations and proposals on together (no separate setting, so a server can't invite members without routing their out-of-branch edits to review); while off every refusal below stays the FT-012/FT-013 `403` and the proposal routes don't exist. While on, a person update or delete, union create, update or delete, child-link create, update or delete, event create, update or delete, or citation create by a member who can contribute is queued as a proposal (`202 Accepted`, the proposal as the proposer may see it) instead of refused when the only obstacle is the branch: outside their live reach (`OUTSIDE_BRANCH`), widening their own edit reach (`WIDENS_REACH`) or revealing a hidden living person, including marking one deceased or moving a union or event off one (`REVEALS_PRIVATE`). Everything else is refused exactly as before and never queued: viewers, members without an editing grant, invitees and non-members (`403`), an event hidden from the caller (the missing-event `404`, indistinguishable from a random ID), other trees' IDs (`404`), invalid bodies (`400`), stale versions (`409`), and tree-wide or owner-only operations (places, sources, media uploads, attaching photos or scans, merges, grants, invitations, member linking). A pending proposal is not a graph write: it stores the write's request body, the record's version and the people the write's checks touched (its subjects), and audits only its own creation. **Review**: the tree owner reviews every proposal; a member reviews one only when every subject is inside one of their effective BRANCH_OWNER grants (a cross-branch change needs a branch owner of all its subjects, or the tree owner); a whole-tree ADMIN edits everything live but reviews only through a BRANCH_OWNER grant, and contributors don't review; nobody reviews their own (they withdraw it). **Decided by the user (2026-11-22): only the tree owner approves a proposal that would expand its author's read or edit access, even when every affected person is inside a branch owner's scope.** At approval the replay checks what would actually become newly exposed to the author, as the graph and their grants are then: people they could newly edit or see after a graph change, a living person hidden from them being marked deceased, and a union or event moving off a person hidden from them onto people who are all visible to them (its dates, events and citations would become readable). Any of these is a `403` for a branch owner, with nothing written; a move that stays on someone hidden from the author, or a death of someone they already see, exposes nothing new and is allowed. A delete's reference checks (a person's or union's events, links and citations, an event's citations) run only on the authorized path, a live delete or an approved replay, never before a proposal is queued: references can be facts hidden from the author, so a queued delete never answers "still referenced" (the reviewer gets the `409`). **Approval** replays the same service write in the reviewer's READ COMMITTED transaction (graph lock, the reviewer's and proposer's grants locked, the proposal row `FOR UPDATE`), with the same validation, tenant lookups, locks, merge waits and per-record audits (actor: the reviewer), then marks the proposal `APPLIED` and audits the transition, all or nothing. Updates are approved per field: person fields one by one; a union's partners together (topology), its type, its start and end dates together; a child link's relation; an event's subject (person or union), type, date, place and notes. Fields not approved are sent as stored, at the proposal's base version, so a record changed since is a stale `409` that leaves the proposal pending (shown as `stale` to whoever may see the record). Creates and deletes are one `RECORD`. A second approval, a retry or a withdrawal racing an approval sees the decision (`409`). **Visibility**: a proposal is listed only to its proposer and its reviewers (anyone else: `404`); proposed values are the proposer's own input; stored values, which fields differ and staleness are shown only when the caller can see every person the record is about; subjects are never listed. So a reviewer can tell which fact a proposal uses, it also names the places and sources it refers to (tree-wide records every member can list) and its events (type, date, person or union) only while the caller can see every person the event is about; clients show names from these and the tree, never raw IDs. Statuses: `PENDING`, `APPLIED`, `REJECTED`, `WITHDRAWN`; a proposal whose target is stale or gone stays pending until a reviewer rejects it or its author withdraws it. **Clients**: `GET …/capabilities` is the server's snapshot of what the caller may do (edit somewhere, tree-wide records, review, sharing on); the web client shows the add-person and link-child controls to anyone who can edit (merges and photos stay owner-only), says whether a queued link or the new union itself went to review, and has a small proposal panel on the tree screen (list, redacted values as sent, field selection, approve, reject, withdraw, conflict reload). No notifications. Role decisions by the implementation within the documented role table (2026-11-18), the tree-owner rule by the user (2026-11-22); open follow-ups under "Still open" |
| Citation visibility (FT-002) | Citations are read only per target (person, event or union); there is no tree-wide listing. A caller gets a target's citations only when they can see every person it is about: the person, a union's partners, an event's person or its union's partners. Otherwise no citation is shown, because a citation's page, note, confidence, source and scan can describe a private person. For a person or a union the list is empty: unions with a hidden partner keep their type and links (FT-066), and only their citations are withheld. An event with a hidden person is omitted by every other route, so its citation route returns the same `404` as a missing event and never confirms it exists. Since FT-008 a citation can carry a scan (`mediaId`): a verified `CITATION_SCAN` upload of the same tree, readable by exactly the callers who can see the citation |

## Still open


- [ ] Grants (FT-012 follow-ups, fail-closed choices in the decisions table): may contributors and branch owners create places and sources, and upload photos (with uploader ownership of unattached images)? May branch owners manage grants and invitations inside their branch, and how is that delegation bounded when graph edits move the branch? (Attaching an existing person to one's branch became a `WIDENS_REACH` proposal in FT-014, approvable only by the tree owner.)
- [ ] Change proposals (FT-014 follow-ups): should profile-photo removal, places and sources be proposable? Should reviewers and authors be notified (email, activity feed FT-016)? (Settled: admins review only through a branch-owner grant; stale or missing targets stay pending; only the tree owner approves an expansion of the author's access.)
- [ ] Photos (FT-008 follow-ups): should the owner be able to keep a photo's location, and who would see it? Should replaced, unchosen (merge) and unused uploads be listed, reused or deleted? Should HEIC/WebP or CMYK JPEGs be accepted (converted server-side)?
