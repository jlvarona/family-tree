# Delivery backlog review — 2026-12-12

Reviewed the delivery board and every unfinished story against architecture, recorded
decisions, the relationship contract and current GitHub issue/PR metadata. This is a
definition review, not an implementation or code review. No application checks were
run. The checkout is `6b47c7b` on `claude/FT-145-date-field-icon`; its Done entries can
describe branch work awaiting merge. GitHub has one open PR, FT-145 #78 (not draft),
and no open draft PRs. “Drafts” below means the twelve draft backlog stories.

At initial review the board contained **33 unfinished stories: 20 To do, 1 In progress,
12 Draft**. After the user's decisions below it contains **22 To do, 1 In progress,
2 Blocked and 8 Draft**, still 33 unfinished stories.
Thirteen scheduled stories lack full definitions. Being scheduled does not make
them ready. Existing approved criteria remain authoritative; additions below are
proposed refinements until the open product choices are settled. The user's explicit
decisions below supersede the original recommendations; priorities and deployment
authorization are unchanged.

## User decisions after review

- **Name history:** approved explicit display-name selection, other names on the
  person page and in search, birth/married/former/alias/other categories, unknown or
  overlapping dates and the existing contributor/proposal policy. FT-135 still needs
  its detailed contract and the separately asked optional partnership-link answer.
  FT-135–FT-139 remain unscheduled; approving policy is not assigning delivery slots.
- **Desktop:** defer FT-119. No desktop OS, sign-in or storage policy was selected.
- **Platform/deployment:** accept deferral pending external dependencies. FT-118 and
  FT-126 are Blocked on Mac/build availability; FT-124 remains an unscheduled,
  deferred rollout pending target/operator selection. This does not claim a Mac is
  unavailable as an independently verified fact. iOS acceptance remains deferred.
- **GEDCOM:** FT-031 → FT-127 → FT-128 become To do at #27–#29, after the
  relationship milestone and before billing (#30); later slots shift by three.
  FT-118 retains its blocked slot without preventing web/Android milestone delivery.
- **Future placeholders:** keep unready and prioritize the current queue. The criteria
  below are refinement drafts, not permission to guess missing product choices.
- **Still awaiting answers:** per-parent unknown types/removal/counting, consistency
  of a parent/child assertion across families, and optional name-to-partnership links.

The recommendations below preserve the assessment made before these answers; use
this section and the live delivery board for current scheduling and decision status.

## Readiness of the current queue

| Story | Assessment and next step |
| --- | --- |
| FT-147 | Substantially defined. Clarify the privacy case: withheld ending metadata must not be announced as a confirmed current partnership. Use an unknown/unavailable status rather than claiming current; use only the caller's visible data. Verify end-reason redaction as well as dates. |
| FT-149 | Ready for implementation. Include fresh-load failure/retry after successful redemption, repeated entry to the same route, unrelated-tree isolation and a mobile cached refusal in verification. Redemption must not be repeated merely because the subsequent load fails. |
| FT-111 | Design work can start; dependent implementation needs the contract. Resolve unknown-type representation, partner removal/replacement, conflicting assertions for the same parent across families, and distinct-parent biological counts. Preserve the existing warning rather than making a third biological parent a hard refusal. |
| FT-112 | Depends on the FT-111 contract. Local criteria now explicitly include versioned writes, retries, proposals/approval, activity/revert and offline-cache compatibility, as already required by issue #59. Read projections belong here; user-facing editor work belongs in FT-142. |
| FT-142 | Defined, waiting on FT-111/112. Also verify cancel/retry and a rejected/stale proposal preserve both parents' independent values. |
| FT-122 | Defined, waiting on FT-142. Specify composite undo: a latest untouched combined creation removes both parts atomically; subsequent edits/references refuse the whole revert, preserving the existing reference and permission rules. Test no orphan union after failure or retry. |
| FT-118 | Detailed criteria; platform dependency is not represented in its To do status. Name a Mac/build/test owner or mark Blocked. Do not treat a Windows/shared build as device acceptance. FT-126 may share a device session but has separate sign-in evidence. |
| FT-121 | Keep milestone evidence separate: web/Android Milestone A has partial walkthrough evidence; Milestone B waits on FT-111/112/142/122. Record iOS as passed, failed or explicitly deferred, never implicitly complete. |

FT-111/112 priorities disagree: the local board/details say P2, whereas GitHub
issues #58/#59 say P1. Ask which priority is intended rather than silently changing
the queue. FT-149's issue also explicitly requires Try again; that requirement has
now been restored in the local story alongside a way back.

## Definitions needed for the thirteen scheduled placeholders

All client work below inherits EN/ES, keyboard/screen-reader access, loading/empty/
failure states, server permission enforcement and living-person privacy. Writes
inherit tenant checks, audit, concurrency and the existing proposal policy. A new
permission policy requires a recorded decision. These shared requirements do not
replace the story-specific criteria below.

### FT-030 — Stripe plans and usage limits

As a tree owner, I can understand my tree's plan and limits and manage its subscription;
invited relatives remain free under the recorded business model.

Proposed acceptance:

- Publish an agreed plan/entitlement matrix before implementation: billable unit,
  quotas, prices/currency, over-limit behavior and cancellation/grace rules.
- Use hosted Checkout and a billing-management flow; server-side verified, retry-safe
  provider events drive entitlements. Browser success redirects cannot grant access.
- Enforce quotas on every applicable write path, including imports and concurrent
  requests. Replayed events cannot charge or provision twice; event ordering is handled.
- Show current usage, renewal/cancellation and actionable failures without exposing
  billing data to unauthorized members. Existing family data survives loss of entitlement
  according to the approved policy.
- Verify sandbox checkout, renewal, failed payment, cancellation, duplicate/out-of-order
  events and a concurrent quota boundary. No live charge is part of acceptance testing.

Open: plans, quotas, commercial policy and launch timing. Split billing integration
from quota enforcement if they cannot ship together. Not implementation-ready.

### FT-032 — GEDCOM export and PDF export

As an authorized member, I can download supported tree facts without leaking facts
outside my visibility. Recommend splitting GEDCOM data export from chart/PDF rendering;
the latter overlaps FT-055 and needs one clear owner.

Proposed acceptance:

- Agree export authority, whole-tree versus current-view scope, media inclusion and
  whether private placeholders are omitted or represented before implementation.
- GEDCOM 7 output preserves supported people, distinct families, parent-specific facts,
  dates/ranges/periods, sources and citations; report unsupported mappings explicitly.
  Do not silently flatten mixed parent types or historical names.
- Take one authorized snapshot; protect filenames and downloaded content from hidden
  names, dates, notes, citations and relationship details. Recheck access when serving
  any asynchronously prepared artifact.
- Validate synthetic output with parser fixtures and supported-field round trips;
  cover Unicode, repeated partnerships, uncertain dates, private people and empty trees.
- If PDF remains here, define paper sizes, pagination, view selection, readable labels
  and accessibility separately; verify output rather than merely generating a file.

Depends on FT-111/112 for parent-specific mapping; FT-139 adds name history when
available. Export is not dependent on implementing import merely to download a tree.

### FT-040 — Comments

As a member, I can discuss a permitted person, event or photo in context.

Proposed acceptance: define comment-author/moderator permissions and whether comments
are proposable; create/list/edit/remove with audit and stale-write protection; hide
comments whenever their target is hidden; refuse cross-tree targets; preserve text on
failed send without duplicate retries; paginate discussions and show author/time and
edited status. Verify revoked access, target deletion, script-like text, concurrent
editing and private event/photo targets. Decide deletion retention, threading and
notifications. Photo comments depend on a defined gallery/photo target model.

### FT-041 — Presence and live updates

As a collaborator, I can see current permitted changes without reloading manually.

Proposed acceptance: authenticate connections and authorize every tree subscription;
refresh authorized server projections after changes rather than broadcasting raw audit
snapshots; reconnect and resynchronize after missed events; deduplicate notifications;
preserve an unsaved editor and surface a version conflict rather than overwrite it;
remove access on membership/grant changes; keep manual refresh/offline reading usable.
Test reconnect gaps, out-of-order updates, token expiry, revoked grants and cross-tree
subscriptions. Decide whether presence reveals names, which users may see it, timeout
behavior and whether presence and updates should be separate stories.

### FT-050 — Relationship calculator

As a member, I can choose two permitted people and understand their recorded connection.

Proposed acceptance: specify whether biological, adoptive, step, foster and partner
paths participate and how multiple valid paths are ranked; compute in pure core using
Union/UnionChild and parent identity; return a bounded, deterministic result for self,
disconnected people, repeated ancestors and cycles; show the path with localized names
and relationship wording without revealing hidden intermediates. Verify full/half
siblings, cousins, adoption, blended families, multiple paths, private people and large
graphs. Depends on the FT-111 model; visibility and path policy remain decisions.

### FT-051 — Memory prompts

As a contributor, I can answer a prompt about a person and preserve their story.

Proposed acceptance: choose a person and localized prompt; review/edit before saving;
never silently replace an existing bio; preserve author/evidence and permission policy;
keep failed drafts and prevent duplicate saves. Define how text is appended or stored
and how corrections/reverts work. Split voice capture/transcription/storage from the
text workflow; voice requires consent, retention and provider decisions and a defined
media contract. Verify private targets, proposals, cancel, retry and existing bios.

### FT-052 — Face-tagging suggestions

As an authorized photo editor, I can review a suggested tag and explicitly accept or
reject it; a suggestion never asserts identity automatically.

Proposed acceptance: establish the gallery/MediaTag model first; decide face detection
versus identity recognition, processing location/provider, opt-in and retention; only
offer visible people and permitted photos; never expose cross-tree or hidden-person
matches; save confirmed tags with audit, retry protection and removal support; preserve
manual tagging when processing fails. Verify false positives, rejection, revoked
access and deletion of derived data under the approved retention policy. Unready until
the underlying gallery/tag feature and processing policy are defined.

### FT-053 — Birthday and anniversary reminders

As a member, I can opt into reminders for permitted people and recorded occasions.

Proposed acceptance: agree channel, recipient selection, timezone/send time, lead time,
Feb 29 rule and treatment of partial/uncertain dates; do not invent a day; respect
ended partnerships and living status according to the approved policy; support opt-out;
recheck visibility and preferences at send time; deduplicate scheduled sends/retries;
avoid disclosing hidden facts through delivery content. Test timezone boundaries,
date edits, revoked access, leap years, ended unions and retries. Channels/dates policy
must be decided before implementation; this story does not create a reminder now.

### FT-054 — Additional views

As a member, I can explore permitted family facts through alternative presentations.
Split fan, hourglass, timeline and map into four slices before scheduling.

Proposed acceptance: each slice defines anchor, depth, filters, navigation and empty/
unknown/conflicting data; uses the same privacy-safe server graph and parent semantics;
supports selection, zoom, keyboard access and narrow screens without changing data.
Fan/hourglass cover repeated ancestors and multiple families; timeline represents
uncertain periods without fabricated precision; map requires an explicit place-coordinate/
geocoding model, provider and handling of private locations. Set a representative graph
size and measurable interaction target before implementation. Verify the agreed cases
per view; FT-055 owns export if the export split is accepted.

### FT-055 — Printable charts and photo books

As a member, I can preview and download a readable artifact containing only permitted
family information. Split chart PDF from photo-book composition; printing/ordering is
outside the proposed first slice unless explicitly requested.

Proposed acceptance: settle overlap with FT-032; specify supported charts, page sizes,
orientation, pagination and selection scope; show a faithful preview and omitted-data
warnings; preserve readable Unicode names and dates and usable page breaks; include
only permitted photos/captions; record snapshot behavior and artifact retention/access.
Verify multi-page, empty and large trees, private people, image failures and long EN/ES
names. Books depend on gallery/tagging and layout decisions, not just profile photos.

### FT-017 — PostgreSQL row-level security

As an operator, I have a database backstop against accidental cross-tree queries.

Acceptance for refinement: identify a concrete security/operational trigger and document
the threat model; define request-local tenant context, application versus migration/job
roles and safe pool reuse; fail closed on absent/incorrect context; add new migrations
and keep application permission checks. Verify using the actual restricted application
role (not a superuser/table-owner bypass), two-tree reads/writes, pooled connection
reuse, rollback, background jobs and an agreed performance baseline. Account-global
tables need explicit treatment. Keep deferred until the documented trigger exists.

### FT-061 — Queryable audit JSON

As an operator/developer, I can query specified audit fields when a real consumer needs it.

Acceptance for refinement: name that consumer/query and demonstrate why text storage is
insufficient; inventory historical payload validity; migrate only via a new Flyway
file with an explicit failure/remediation policy for invalid values; preserve audit
meaning, immutability, activity/revert behavior and null handling; add only indexes
justified by the consumer. Verify representative historical snapshots, fresh/upgrade
schemas, semantic before/after equality and query performance. Keep deferred; converting
types without a consumer is not a product outcome.

### FT-018 — Depth control for side views

As a member, I can limit how many generations up a chosen side reaches.

Proposed acceptance: offer All and a positive generations-up value; keep the chosen
anchor and depth in the URL and restore them on reload/navigation; validate invalid
values with localized guidance; cap ascent only, leaving descendant and partner
semantics as documented; changing the view never changes grants or the home branch;
cancel stale loads and keep selection/viewport where applicable; cache by anchor/depth
on mobile. Verify unlimited/one/two generations, partial ancestors, same-route changes,
URL restoration, inaccessible anchors and failed loads. Decide exposed platforms and
whether to use a numeric input or a bounded preset list.

## Recommendations for every draft

| Draft | Definition assessment | Recommended next step |
| --- | --- | --- |
| FT-119 | Host behavior is defined; OS coverage, sign-in and protected session storage are deliberately undecided. | Decide Windows-first versus all desktop OSes; agree browser PKCE/loopback and OS credential storage. Then split host/auth from device interaction validation if needed. Keep outside E8. |
| FT-124 | Detailed deployment and rollback criteria; target environment/version/owner absent. | Identify the existing realm and operator, then schedule a configuration rollout with rollback evidence. If there is no target yet, leave unscheduled. |
| FT-125 | Ready as a validation story once the themed test realm and Android device/emulator exist. | Approve/schedule soon; record browser provider, TalkBack, EN/ES and return/cancel evidence. Failures become focused fixes rather than a misleading pass. |
| FT-126 | Good validation criteria; runnable Mac/iOS build is an external prerequisite. | Name Mac/test owner and target device; otherwise keep explicitly blocked/deferred. Combine the test session with FT-118 while retaining separate results. |
| FT-031 | Exceptionally detailed and already approved in the 2026-12-04 narrative despite Draft status. | Confirm scheduling only; do not re-ask settled encodings/surnames/privacy rules. Reconcile family-level PEDI mapping with FT-111's parent assertions before implementation. Add parser work/record/depth limits within the existing 20 MB cap. |
| FT-127 | Defined, approved scope; depends on FT-031. | Queue after preview if desired. Define owner tree-deletion semantics (members, media, audit, pending work) and request-ID retention beyond preview expiry before implementing its promised undo. Verify the full 20 MB transaction with agreed operational limits. |
| FT-128 | Detailed matching, atomic apply and undo; large delivery scope. | Keep after FT-031/127; consider review/matching, apply and undo slices while preserving the promised complete workflow. Calibrate thresholds/margin from named fixtures; include versions for every reviewed mutable record and relationships added after review. |
| FT-135 | Strong design-story criteria; display, alternate-name and partnership-link decisions open. | Decide those choices, then approve the contract with examples, fallback/removal behavior, disputed evidence and correction-versus-change. No schema in this story. |
| FT-136 | Defined implementation dependent on FT-135. | Follow the approved model; extend citations, proposals, migration and cache contracts together. Resolve display-name consistency with existing Person fields before persistence. |
| FT-137 | Defined UI dependent on FT-136. | Schedule next; use the shared date control and verify name-history versus correction, failed drafts and applied/queued outcomes on web/mobile. |
| FT-138 | Defined search/merge slice dependent on FT-136/137. | Schedule after manual history works; add historical-name fixtures without weakening corroboration or leaking private matches. |
| FT-139 | Defined integration but depends on import/export delivery. | Keep deferred; attach import and export integration slices to their underlying workflows. Document unsupported mappings and prove supported-field round trips. |

## Backlog integrity and uncovered scope

- Corrected the local epic-table summaries for E1/E2/E3/E7/E8/E9 and the stale E9
  narrative. Historical section anchors/titles are retained to avoid breaking links.
- FT-031/127/128 originally recorded full user approval but no scheduling. The user
  has now scheduled them at #27–#29; local story statuses and order match the board.
- GitHub issue #57 still says all E11 work is draft, while its children are scheduled
  or done on branches. #63 is open while the current branch says FT-145 Done and PR #78
  awaits review/merge. Preserve implementation versus merge status explicitly.
- Corrected README's starter-screen claim: Android/iOS mount the shared client;
  iOS still awaits a Mac build and device evidence, and desktop retains the starter UI.
- The concept MVP includes a per-person photo gallery, manual multi-person tags, rich
  text bio and date/place search that have no clear unfinished delivery stories. Do not
  assume FT-052 covers manual tagging. Confirm whether each remains launch scope and
  create separate definitions if so. Source/citation authoring UI also needs explicit
  ownership if it is required beyond the implemented read-only person-page citations.
- “Still open” grant delegation, contributor media/source/place writes, proposal
  notifications and unattached-media lifecycle have no delivery slots. They remain
  decisions, not implied scope expansions of the completed stories.
- The FT-145 session records browser keyboard failures after tabbing from a text field
  (Enter/Space and Escape), reproduced on main. Track a focused follow-up: reproduce
  in a real browser; fix activation and focus/navigation; verify calendar, Sex menu,
  dialog actions and Escape after typing/tabbing in EN/ES, with no unwanted save.
  Rendered JVM tests alone did not catch it. No new story ID is assigned by this review.

## Decision checklist

Display/alternate names and GEDCOM scheduling are answered above. Desktop and rollout
are deferred, and future placeholders remain unready. Immediate pending questions are
optional partnership links, unknown parent types, partner removal and consistency of
the same parent's assertions across families.

Before their own implementation, future stories also need the product decisions listed
in their definitions above. Avoid asking for prices, notification channels or geocoding
providers now if those stories remain distant. FT-111 additionally needs a decision on
conflicting types for the same parent in different families. FT-147 needs a display rule
for withheld ending metadata. No unanswered choice is treated as approved by elapsed time.
