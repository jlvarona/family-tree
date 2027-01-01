# Delivery Log

[Product decisions](concept-architecture.md#decisions) · [Epics](#epics) · [E13 account settings](#e13--user-profile-and-account-settings) · [Session history](#session-history) · [Database design](#database-design)

## Story status

<a name="status-board"></a>

**109 stories** · **Done (80)** · **In progress (1)** · **To do (17)** · **Blocked (2)** · **Draft (9)**

| Order | ID | Story | Epic | Priority | Status |
| --- | --- | --- | --- | --- | --- |
| — | [FT-090](#ft-090--resolve-auth-provider--persistence-library) | Resolve auth provider + persistence library | E0 | P1 | Done |
| — | [FT-091](#ft-091--core-domain-model-with-typed-ids) | `:core` domain model with typed ids | E0 | P1 | Done |
| — | [FT-092](#ft-092--core-shared-logic-dates-names-duplicates-validation) | `:core` shared logic: dates, names, duplicates, validation | E0 | P1 | Done |
| — | [FT-093](#ft-093--core-api-dtos) | `:core` API DTOs | E0 | P1 | Done |
| — | [FT-094](#ft-094--server-scaffold-postgres-flyway-keycloak-jwt-error-mapping) | Server scaffold: Postgres, Flyway, Keycloak JWT, error mapping | E0 | P1 | Done |
| — | [FT-095](#ft-095--accounts-trees-memberships) | Accounts, trees, memberships | E0 | P1 | Done |
| — | [FT-096](#ft-096--graph-api-people-unions-children-events-places-ancestorsdescendants) | Graph API: people, unions, children, events, places, ancestors/descendants | E0 | P1 | Done |
| — | [FT-097](#ft-097--sources-createlist) | Sources create/list | E0 | P1 | Done |
| — | [FT-098](#ft-098--initial-audit-logging-and-redacted-person-views) | Initial audit logging and redacted person views | E0 | P1 | Done |
| — | [FT-099](#ft-099--local-dev-environment) | Local dev environment | E0 | P1 | Done |
| — | [FT-100](#ft-100--repair-the-desktopshared-starter-build) | Repair the desktop/shared starter build | E0 | P2 | Done |
| — | [FT-063](#ft-063--restore-postgresql-integration-tests-on-docker) | Restore PostgreSQL integration tests on Docker | E7 | P1 | Done |
| — | [FT-065](#ft-065--enforce-tenant-isolation-in-graph-routes-and-postgresql) | Enforce tenant isolation in graph routes and PostgreSQL | E7 | P1 | Done |
| — | [FT-068](#ft-068--require-active-membership-and-authorize-writes-separately) | Require active membership and authorize writes separately | E7 | P1 | Done |
| — | [FT-066](#ft-066--apply-living-person-privacy-across-api-responses) | Apply living-person privacy across API responses | E7 | P1 | Done |
| — | [FT-067](#ft-067--require-api-audience-on-keycloak-access-tokens) | Require API audience on Keycloak access tokens | E7 | P1 | Done |
| — | [FT-003](#ft-003--bind-local-accounts-to-oidc-issuer-and-subject) | Bind local accounts to OIDC issuer and subject | E1 | P1 | Done |
| — | [FT-072](#ft-072--require-authenticated-postgresql-regression-tests-in-ci) | Require authenticated PostgreSQL regression tests in CI | E7 | P1 | Done |
| — | [FT-060](#ft-060--keep-private-data-out-of-routine-server-logs) | Keep private data out of routine server logs | E7 | P2 | Done |
| — | [FT-069](#ft-069--complete-transactional-audit-coverage) | Complete transactional audit coverage | E7 | P2 | Done |
| — | [FT-070](#ft-070--return-structured-client-errors-for-invalid-inputs-and-duplicate-links) | Return structured client errors for invalid inputs and duplicate links | E7 | P2 | Done |
| — | [FT-071](#ft-071--correct-uncertain-and-inverted-date-bounds) | Correct uncertain and inverted date bounds | E7 | P2 | Done |
| — | [FT-004](#ft-004--whole-tree-bundle-endpoint) | "Whole tree" bundle endpoint | E1 | P1 | Done |
| — | [FT-005](#ft-005--authenticated-owner-workflow-and-web-tree-views) | Authenticated owner workflow and web tree views | E1 | P1 | Done |
| — | [FT-006](#ft-006--person-page-ui) | Person page UI | E1 | P1 | Done |
| — | [FT-001](#ft-001--update--delete-endpoints) | Update & delete endpoints | E1 | P1 | Done |
| — | [FT-002](#ft-002--citation-routes) | Citation routes | E1 | P1 | Done |
| — | [FT-007](#ft-007--duplicate-merge-workflow) | Duplicate-merge workflow | E1 | P1 | Done |
| — | [FT-008](#ft-008--photo-upload-s3-presigned-urls) | Photo upload (S3 presigned URLs) | E1 | P1 | Done |
| — | [FT-064](#ft-064--make-compose-host-ports-configurable) | Make compose host ports configurable | E7 | P2 | Done |
| — | [FT-010](#ft-010--grant--grantscope-tables-branch-resolution) | `Grant` + `GrantScope` tables, branch resolution | E2 | P1 | Done |
| — | [FT-011](#ft-011--invitations--account-to-person-linking) | Invitations + account-to-person linking | E2 | P1 | Done |
| — | [FT-012](#ft-012--grant-based-authorization) | Grant-based authorization | E2 | P1 | Done |
| — | [FT-013](#ft-013--grant-based-living-person-redaction) | Grant-based living-person redaction | E2 | P1 | Done |
| — | [FT-014](#ft-014--changeproposal-workflow) | `ChangeProposal` workflow | E2 | P1 | Done |
| — | [FT-015](#ft-015--maternalpaternal-side-views) | Maternal/paternal "side" views | E2 | P1 | Done |
| — | [FT-016](#ft-016--activity-feed-ui--revert) | Activity feed UI + revert | E2 | P1 | Done |
| — | [FT-062](#ft-062--decide-which-citation-source-types-come-first) | Decide which citation source types come first | E7 | P2 | Done |
| — | [FT-020](#ft-020--android-compose-screens) | Android Compose screens | E3 | P3 | Done |
| — | [FT-021](#ft-021--ios-compose-screens) | iOS Compose screens | E3 | P3 | Done |
| — | [FT-022](#ft-022--offline-cache-sqldelight) | Offline cache (SQLDelight) | E3 | P3 | Done |
| — | [FT-023](#ft-023--camera-upload) | Camera upload | E3 | P3 | Done |
| — | [FT-123](#ft-123--brand-the-hosted-keycloak-sign-in-pages) | Brand the hosted Keycloak sign-in pages | E7 | P2 | Done |
| — | [FT-110](#ft-110--prototype-and-agree-the-relationship-editing-contract) | Prototype and agree the relationship editing contract (Milestone A) | E8 | P2 | Done |
| — | [FT-113](#ft-113--save-a-new-family-and-child-link-in-one-step) | Save a new family and child link in one step (Milestone A) | E8 | P2 | Done |
| — | [FT-114](#ft-114--shared-contextual-relationship-editor-and-person-chooser) | Shared contextual relationship editor and person chooser (Milestone A) | E8 | P2 | Done |
| — | [FT-115](#ft-115--family-connectors-relationship-selection-and-draft-previews) | Family connectors, relationship selection, and draft previews (Milestone A) | E8 | P2 | Done |
| — | [FT-120](#ft-120--inspect-edit-and-remove-existing-relationships) | Inspect, edit, and remove existing relationships (Milestone A) | E8 | P2 | Done |
| — | [FT-116](#ft-116--web-pointer-keyboard-touch-and-browser-navigation) | Web: pointer, keyboard, touch, and browser navigation (Milestone A) | E8 | P2 | Done |
| — | [FT-117](#ft-117--android-tap-to-connect-and-back-navigation) | Android: tap-to-connect and Back navigation (Milestone A) | E8 | P2 | Done |
| — | [FT-129](#ft-129--collapse-and-resume-the-web-tree-sidebar) | Collapse and resume the web tree sidebar | E9 | P2 | Done |
| — | [FT-134](#ft-134--recover-from-web-failures-without-exposing-internals) | Recover from web failures without exposing internals | E9 | P2 | Done |
| — | [FT-130](#ft-130--scroll-relationship-forms-with-fixed-actions) | Scroll relationship forms with fixed actions | E9 | P2 | Done |
| — | [FT-140](#ft-140--store-dates-as-iso-8601-and-validate-them-in-the-api) | Store dates as ISO 8601 and validate them in the API | E9 | P2 | Done |
| — | [FT-141](#ft-141--choose-a-preferred-date-format-on-the-account) | Choose a preferred date format on the account | E9 | P2 | Done |
| — | [FT-131](#ft-131--locale-aware-date-picker-and-keyboard-entry) | Locale-aware date picker and keyboard entry | E9 | P2 | Done |
| — | [FT-132](#ft-132--capture-optional-birth-and-death-dates) | Capture optional birth and death dates | E9 | P2 | Done |
| — | [FT-133](#ft-133--toggle-responsive-life-dates-on-tree-cards) | Toggle responsive life dates on tree cards | E9 | P2 | Done |
| — | [FT-148](#ft-148--end-the-keycloak-session-when-signing-out-on-the-web) | End the Keycloak session when signing out on the web | E11 | P1 | Done |
| — | [FT-144](#ft-144--keep-typed-dates-and-the-calendar-on-the-same-day-and-month) | Keep typed dates and the calendar on the same day and month | E11 | P1 | Done |
| — | [FT-146](#ft-146--restore-photo-display-and-verify-the-media-path-end-to-end) | Restore photo display and verify the media path end to end | E11 | P1 | Done |
| — | [FT-143](#ft-143--open-the-side-panel-when-a-tree-target-is-selected) | Open the side panel when a tree target is selected | E11 | P2 | Done |
| — | [FT-145](#ft-145--put-a-calendar-icon-and-a-format-example-inside-the-date-field) | Put a calendar icon and a format example inside the date field | E11 | P2 | Done |
| — | [FT-147](#ft-147--draw-ended-partnerships-with-dotted-lines) | Draw ended partnerships with dotted lines | E11 | P2 | Done |
| — | [FT-111](#ft-111--model-each-parents-relationship-to-a-child) | Model each parent's relationship to a child (Milestone B) | E8 | P2 | Done |
| — | [FT-112](#ft-112--migrate-and-persist-parent-specific-relationship-types) | Migrate and persist parent-specific relationship types (Milestone B) | E8 | P2 | Done |
| — | [FT-142](#ft-142--edit-and-show-biological-and-step-relationships-per-parent) | Edit and show biological and step relationships per parent | E11 | P1 | Done |
| — | [FT-150](#ft-150--pan-the-tree-by-dragging-and-zoom-with-the-wheel) | Pan the tree by dragging and zoom with the wheel | E12 | P1 | Done |
| — | [FT-151](#ft-151--center-the-canvas-on-the-chosen-person) | Center the canvas on the chosen person | E12 | P1 | Done |
| — | [FT-149](#ft-149--open-the-tree-after-accepting-an-invitation-even-after-an-earlier-refusal) | Open the tree after accepting an invitation, even after an earlier refusal | E11 | P2 | Done |
| — | [FT-152](#ft-152--fit-the-tree-and-keep-the-place-while-zooming) | Fit the tree and keep the place while zooming | E12 | P2 | Done |
| — | [FT-153](#ft-153--find-a-person-in-the-tree) | Find a person in the tree | E12 | P2 | Done |
| 23 | [FT-154](#ft-154--move-around-the-tree-with-the-keyboard) | Move around the tree with the keyboard | E12 | P2 | To do |
| — | [FT-155](#ft-155--mini-map-of-the-tree) | Mini-map of the tree | E12 | P2 | Done |
| — | [FT-122](#ft-122--queue-a-combined-relationship-change-as-one-proposal) | Queue a combined relationship change as one proposal | E8 | P2 | Done |
| 25 | [FT-118](#ft-118--ios-tap-to-connect-dismissal-and-voiceover) | iOS: tap-to-connect, dismissal, and VoiceOver (Milestone A) | E8 | P2 | Blocked |
| 26 | [FT-121](#ft-121--relationship-workflow-walkthrough-per-milestone) | Relationship workflow walkthrough, per milestone | E8 | P2 | In progress |
| — | [FT-156](#ft-156--resolve-a-persons-blood-relatives) | Resolve a person's blood relatives | E2 | P2 | Done |
| — | [FT-157](#ft-157--bloodline-view-on-the-tree) | Bloodline view on the tree | E2 | P2 | Done |
| — | [FT-158](#ft-158--open-settings-from-the-account-menu) | Open Settings from the account menu | E13 | P2 | Done |
| — | [FT-160](#ft-160--change-my-password-from-settings) | Change my password from Settings | E13 | P2 | Done |
| — | [FT-161](#ft-161--edit-my-account-name-and-email-through-keycloak) | Edit my account name and email through Keycloak | E13 | P2 | Done |
| — | [FT-162](#ft-162--browse-family-anniversaries-on-a-calendar) | Browse family anniversaries on a calendar | E6 | P2 | Done |
| 33 | [FT-031](#ft-031--gedcom-import-read-a-file-and-preview-it) | GEDCOM import: read a file and preview it | E4 | P3 | To do |
| 34 | [FT-127](#ft-127--import-a-gedcom-file-as-a-new-tree) | Import a GEDCOM file as a new tree | E4 | P3 | To do |
| 35 | [FT-128](#ft-128--merge-a-gedcom-file-into-an-existing-tree) | Merge a GEDCOM file into an existing tree | E4 | P3 | To do |
| 36 | [FT-030](#ft-030--stripe-plans--usage-limits) | Stripe plans + usage limits | E4 | P3 | To do |
| 37 | [FT-032](#ft-032--gedcom-7--pdf-export) | GEDCOM 7 / PDF export | E4 | P3 | To do |
| 38 | [FT-040](#ft-040--comments) | Comments | E5 | P3 | To do |
| 39 | [FT-041](#ft-041--live-presence--websocket-updates) | Live presence / WebSocket updates | E5 | P3 | To do |
| 40 | [FT-050](#ft-050--how-are-we-related-calculator) | "How are we related?" calculator | E6 | P3 | To do |
| 41 | [FT-051](#ft-051--memory-prompts) | Memory prompts | E6 | P3 | To do |
| 42 | [FT-052](#ft-052--photo-face-tagging-suggestions) | Photo face-tagging suggestions | E6 | P3 | To do |
| 43 | [FT-053](#ft-053--birthday--anniversary-reminders) | Birthday / anniversary reminders | E6 | P3 | To do |
| 44 | [FT-054](#ft-054--fan-hourglass-timeline-map-views) | Fan, hourglass, timeline, map views | E6 | P3 | To do |
| 45 | [FT-055](#ft-055--printpdf-charts-and-photo-books) | Print/PDF charts and photo books | E6 | P3 | To do |
| 46 | [FT-017](#ft-017--row-level-security-on-tree_id) | Row-level security on `tree_id` | E2 | P3 | To do |
| 47 | [FT-061](#ft-061--audit_log-json-columns-text--jsonb) | `audit_log` JSON columns `text` → `jsonb` | E7 | P3 | To do |
| 48 | [FT-018](#ft-018--depth-control-for-side-views) | Depth control for side views | E2 | P3 | To do |
| — | [FT-119](#ft-119--native-desktop-host-signed-in-shared-client) | Native desktop host (signed-in shared client) | — (standalone) | P2 | Draft |
| — | [FT-124](#ft-124--roll-out-the-login-theme-to-an-existing-keycloak-realm) | Roll out the login theme to an existing Keycloak realm | E7 | P2 | Draft |
| — | [FT-125](#ft-125--validate-themed-sign-in-on-android) | Validate themed sign-in on Android | E3 | P2 | Draft |
| — | [FT-126](#ft-126--validate-themed-sign-in-on-ios) | Validate themed sign-in on iOS | E3 | P2 | Blocked |
| — | [FT-135](#ft-135--agree-the-person-name-history-model-and-display-rules) | Agree the person name-history model and display rules | E10 | P2 | Draft |
| — | [FT-136](#ft-136--persist-and-authorize-person-name-history) | Persist and authorize person name history | E10 | P2 | Draft |
| — | [FT-137](#ft-137--view-and-edit-a-persons-name-history) | View and edit a person's name history | E10 | P2 | Draft |
| — | [FT-138](#ft-138--find-and-merge-people-across-historical-names) | Find and merge people across historical names | E10 | P2 | Draft |
| — | [FT-139](#ft-139--preserve-name-history-through-gedcom-import-and-export) | Preserve name history through GEDCOM import and export | E10 | P3 | Draft |
| — | [FT-159](#ft-159--choose-system-light-or-dark-appearance) | Choose System, Light or Dark appearance | E13 | P3 | Draft |

Keep this table, counts, story details and epic summary in sync in the same commit.
Track work here using FT IDs. Do not create or maintain GitHub issues. Existing issue
links are historical. See [queue rules](#backlog-status-priority-and-order-of-work).

## Session history

Entries appear newest first. The backlog and database design are maintained in place.

## 2026-12-31 — FT-162 Browse family anniversaries on a calendar

Status: done; client only. No API, schema or deployment change.

- **Calendar**, after *Bloodline* in the tree toolbar, shows the whole tree's birthdays, death anniversaries and
  ongoing marriages in the canvas's place, from the tree already loaded, so it also reads offline on the apps.
- **Month** marks the days that have something and lists the selected day, **Week** is a seven-day agenda and
  **Today** lists today and follows local midnight. Weeks start on the device region's first day.
- **Coming back.** The view chosen before returns with its root, selection, place and zoom, also after a person page,
  whose link back reads *Back to calendar* and leaves the tree's selection alone. Back never deselects under the calendar.
- **Address.** `calendar=1` is added to the view's own address, so a reload or a shared link keeps both.
- **Defaults, not user decisions:** see the decisions table.
- **Verification.** Rule, controller, offline and rendered tests (desktop, 400 dp, and 360 dp with text at 200%).
  Seven behaviors broken on purpose each failed at least one of them. All suites pass: core 167, server 326,
  shared 781 (JVM), 529 (JS), 529 (Wasm), 540 (Android host); the Android debug app and the iOS code compile.
  Walked through in Chromium against the real API and Keycloak: the tree came back pixel for pixel after dates and a
  person page, browser Back, a reload, a failed load and its retry, arrow keys, and at phone width in Spanish a leap-day
  wedding on March 1, 2027 and February 29, 2028.
- **Toolbar.** *Show dates* now follows *Find person* and the row is a little tighter, so the search still fits a
  1024 dp window beside the new chip.
- **Not verified:** an Android or iOS device, a real screen reader, Firefox. On a phone the selected person's sheet
  covers the toolbar (FT-117), so *Calendar* is reached with nobody selected there.
- **PR #111 review.** The selected day is scrolled into view whenever a mode is shown, also when coming back from a
  person page; before, it could stay off a small screen after switching between Month and Week. The weekday names over
  the grid become single letters, all seven, where a short name wouldn't fit its column. Each has a rendered test that
  fails without it. Not repeated in a browser or on a device.

## 2026-12-31 — Clarify Calendar navigation for FT-162

- Updated [FT-162](#ft-162--browse-family-anniversaries-on-a-calendar) and the
  decisions table. Calendar sits beside Bloodline in the tree toolbar. Returning
  restores the previous view, selection, canvas position and zoom.
- Planning only. The delivery order and story statuses are unchanged.

## 2026-12-31 — FT-161 Edit my account name and email

Status: done; server and client. Migration V19; `AccountDto.emailVerified` and `matchesSignIn` added; no realm change.

- **Settings → Profile → Edit profile** opens Keycloak's own form for the name and email, the way *Change password*
  does. A line beside it says what to do about a detail that can't be changed there.
- **Coming back.** Settings and the header show the new details, and Settings says the profile is up to date. A new
  address is marked as not verified until Keycloak says otherwise. Cancelling says nothing.
- **When they can't be read again**, Settings says the latest details couldn't be confirmed. *Try again* only reads
  them; the edit is never sent twice. The message is still there when Settings is opened again.
- **On the server** the name now follows the sign-in too, not only the address, so accounts whose name was copied
  once catch up at their next request. A token issued before the stored details never changes them, so another
  session can't bring the former ones back. Account, preferences, memberships and linked person stay as they are.
- **PR #109 review.** Token times are whole seconds: when another session's token of the same second had already been
  read, Settings confirmed the former details. The server now says when the details aren't the caller's sign-in's;
  the app then renews and reads once more a second later, and otherwise says they couldn't be confirmed. On the apps, a
  date format saved while the edited profile was being read no longer leaves the former profile in the offline copy.
  Second round: *Try again* on the offline banner, answered from the saved copy during that read, no longer keeps the
  new details off the screen while Settings confirms them; and a server that doesn't say whether the details match
  the sign-in (one from before this story) confirms nothing.
- **Also fixed:** the date format's "couldn't be saved" message is scrolled into view; it could appear out of sight.
- **For administrators:** the production realm sends no mail, so a changed address stays unverified until someone
  verifies it there, and *Verify email* needs a mail server first (`.railway/README.md`).
- **Defaults, not user decisions:** see the decisions table.
- **Verification.** Server tests of newer, older and racing tokens and a linked member; session, controller, offline and
  rendered Settings tests; those for late answers and equal times fail with their guards removed. The live Keycloak suite (seven tests)
  cancels, is refused a taken address, saves, and reads the account with old, renewed and fresh tokens. The web build
  with the real API, PostgreSQL 16 and a disposable Keycloak 26.7.1, in headless Chromium: cancel, save both,
  API out of reach and *Try again*, reload, and signing in with the new address. That walkthrough came before the review
  fixes. Suites: server 326, core 166, shared client JVM 751, JS and Wasm 512 each, Android host 522. The Android debug build passes and the shared
  iOS code compiles.
- **Not verified:** an Android or iOS device, a real screen reader and the production realm.

## 2026-12-31 — Plan the family anniversary calendar

- Scheduled [FT-162](#ft-162--browse-family-anniversaries-on-a-calendar) at P2,
  #32 after FT-161. GEDCOM import and later work move down one place together.
- The calendar opens on Month and includes Week and Today on web, Android and
  iOS. [FT-053](#ft-053--birthday--anniversary-reminders) keeps notifications
  separate at P3, #43.
- Checked the rendered board, story links, counts, dependencies and queue order.
  Planning only. No application, schema or deployment changes.

## 2026-12-31 — FT-160 Change my password from Settings

Status: done; client only. No API, schema or realm change.

- **Settings → Security → Change password** opens Keycloak's own password form in the browser that signs in, with
  `kc_action=UPDATE_PASSWORD` on the usual authorization request. Keycloak asks for the current sign-in again when
  it wants to, checks the password and lets a refused one be corrected. No password reaches the app or the API.
- **Coming back.** A change says "Your password was changed." in Settings; cancelling or closing the browser says
  nothing. Only Keycloak's own word counts: a return without it is an error, never a success. On the web, whose
  page is loaded anew, Settings opens again; the browser asks first before leaving unsaved work. The apps keep the
  page and its drafts, and their session, whatever comes back.
- **When it can't start** (Keycloak out of reach, no browser), Settings says "We found an error, please try again."
  Offline, it says that a connection is needed. An ended session leads to the usual sign-in.
- **After sign-out** a late return opens nothing. If someone else signed in at Keycloak meanwhile, they get their own
  session, without word of the change. A signed-in app ignores redirects it isn't waiting for.
- **PR #107 review.** A change is confirmed only with verified tokens for the account that asked; if fetching them
  fails, Settings shows the error, as someone else's password may have changed. An expired session drops the
  request like sign-out does. An answer that can't be read leaves the apps' session alone. The web also asks before
  leaving a filled *Add person* form, a new tree's name or a merge with choices made. The live test no longer
  needs an app running at the callback's address, which had hidden its failure in CI. Second round: on an app that
  goes straight to another account, nothing typed by the first one stays on screen; a late return that starts the
  Android app restores its saved session; and a request called off by leaving Settings stays off when Settings opens
  again.
- **Verification.** Session, controller and rendered Settings tests. The live Keycloak suite (now six tests; CI runs it
  when the sign-in code changes) cancels, corrects and completes a change for a user made for it: the new password
  works, the old one fails and the session that asked goes on. The web build against a disposable Keycloak
  26.7.1, in headless Chromium: cancel, browser Back, correction, success, Keycloak out of reach and retry, reload,
  a stale return after sign-out, and signing in with both passwords; no password in any request to the app's
  address. The account and tree list there were made-up answers; not repeated after the review fixes. Shared client tests (JVM 735, JS and
  Wasm 501 each, Android host 511) and the Android debug build pass; the shared iOS code compiles.
- **Not verified:** an Android or iOS device (the browser tab, the sheet, dismissing them), a real screen reader and
  the production realm.

## 2026-12-30 — FT-155 Mini-map of the tree

Status: done; client only. No API or schema change.

- **The map**, in the canvas's bottom left corner on wider layouts, shows everyone drawn in the current view as
  shapes without names: the selected person filled, a ring around the root, and an outline of the visible
  part. Private people look like everyone else.
- **Moving.** A click centers the canvas there; a drag moves it with the pointer, and the outline can be
  grabbed anywhere. The visibility limit of FT-150 applies.
- **When it is there.** Only while part of the tree is out of view, and never where it doesn't fit beside the
  zoom controls. *Hide mini-map* / *Show mini-map* under it is remembered on the device, like *Show dates*.
  Screen readers skip the map but not that button.
- **Connections.** The map goes away while a connection is dragged, so it takes no drop and hides nobody
  one could drop on.
- **PR #106 review.** The map, or its button alone, no longer hides all of the tree still in view: it moves to
  the top left corner, or goes away in a canvas too short for that. A relative or family chosen from a list
  while behind the map is brought out from it; one in sight stays. A drag on the map goes on while the whole
  tree passes through the view, and the map goes only when it ends. Every press holds the map where it is
  on screen, also after it moved to the other corner or the canvas changed size.
- **Defaults, not user decisions:** the corner, its size (at most 220 × 140 dp and a third of the canvas on
  either side), and stretching the short side of a very wide or tall tree, which would otherwise be a line.
- **Smoothness.** 500 people in seven generations, development JS build, Chrome at 2560 × 1351: dragging the map
  and dragging the canvas both had a median and 95th percentile frame of 17 ms (60 a second), the same as
  with the map hidden; the slowest frame was 33 ms, in the first drag. The tree was made up in the browser by
  replacing the bundle's response, so nothing was saved.
- **Verification.** `MiniMapScaleTest`, `MiniMapTest` (rendered: click, finger, drag, outline after panning, zooming
  and resizing, marks, private people, small canvases, hiding and focus, connection drop, phone, and the review's cases) and a
  controller test for the remembered choice. Shared client tests (JVM 712, JS and Wasm 483 each, Android host
  493) and the Android debug build pass. Chrome on the local stack: click, drag, selection, *Fit*, hiding, and
  the choice after a reload; after the review fixes, a relative chosen from behind the map. The timing
  was not repeated.
- **Not verified:** a tablet, iOS (not compiled; no Mac), a real screen reader, the Spanish texts on screen,
  and the timing of the Wasm build.

## 2026-12-29 — Align local Keycloak with Railway

- Updated Compose from Keycloak 26.0 to Railway's 26.7.1. The live suite reads the
  production base image from `ops/railway/auth.Dockerfile`. The local realm and
  credentials stay separate. No running service or production configuration changed.
- CI checks the image match and runs one version of the sign-in suite. Changes to
  either image definition trigger the check. All eight browser scenarios remain.
- Verified Compose configuration, all five live tests and eight screenshots on
  26.7.1. The CI check accepted the matching image and rejected a temporary Compose
  configuration pinned to 26.0.

## 2026-12-29 — FT-158 Open Settings from the account menu

Status: done; client only, no API or schema change.

- **Account** opens a menu with *Settings* and *Sign out*, on every signed-in screen and also when the
  account couldn't be loaded. A press beside it, Back or Escape closes it. The date choices left it.
- **Settings** shows the account name and email in full, and the date format with a sample for each
  choice. While the account loads it says so; a failed load offers *Try again* and *Back*.
- **The page waits underneath.** Settings lies over it, so Back brings back the same view, zoom, place,
  selection and unsaved work, a half-filled *Add person* included. Meanwhile nothing of the page is
  drawn, focusable or read out. Settings has no address: a reload shows the page.
- **Dates being typed.** A format change keeps the day and month and rewrites the text (`03/04/1901`,
  4 March, becomes `04/03/1901`). Text that couldn't be read is tried again once the new format is saved.
- **A failed save** restores the earlier choice and says so, over the page if Settings was already left.
- **Offline (apps).** The offline notice stays while a choice is tried, a line says that changing the
  format needs a connection, and a format saved online still applies after an offline restart.
- **Fixed on the way.** *Account* drifted towards the middle of the header beside a tree's name; it
  stays at the end now. On the web, the chosen format says "selected" in its name, since Compose's
  accessibility tree there doesn't carry a radio button's state.
- **Defaults, not user decisions:** the Spanish names (*Ajustes*, *Perfil*), and Settings without an address.
- **Verification.** `AccountSettingsTest` (rendered), controller tests (Back order, leaving, sign-out) and
  an offline cache test. Full run on the final source: core 166,
  server 322, shared 676 on the JVM, 476 on JS and on Wasm, 486 on Android; the Android debug build.
  Chrome on the local stack: the menu by mouse and keyboard, browser Back and Escape, zoom and place kept,
  an unsaved person with a date through a format change, sign-out from over Settings ending the Keycloak
  session, and Back after it. Android emulator (Pixel 9 Pro XL): the same screen, system Back, an offline
  restart and a failed change, text at 200%, sign-out and Back.
- **Not verified:** iOS (not compiled; no Mac), a real screen reader and a physical phone.
- **Review fixes (PR #105, 2026-12-30).** Each has a test that fails without it.
  - *Try again* over Settings reads only the account, so a form on the page keeps what was typed. An
    account already shown also stays when reading it again fails (a refusal still shows).
  - A format that couldn't be saved no longer turns an unreadable date into a valid one.
  - Tab and the arrows stay in the account menu while it is open.
  - A long email or large text no longer takes *Account*'s room in the header.
  - A failed page's *Try again* can be scrolled to in a short window, on every page that uses it.
  - The messages above the page wrap and take at most two fifths of the height, scrolling in it.
  - Rerun: core 166, server 322, shared 682 on the JVM, 476 on JS and on Wasm, 486 on Android; the
    Android debug build; in Chrome, Tab and Shift+Tab in the open menu. The Android walkthrough wasn't repeated.
  - Second review: when both dates of the editor's *New person* form became readable in a newly saved
    format, only one was kept, as the form sent itself back whole. Its fields now change one at a time.
    Tested with the format saved at once and late, up to the dates sent; also for a partnership's dates.
    Rerun: shared 683 on the JVM, 476 on JS and on Wasm, 486 on Android; the Android debug build.
  - Third review: an unreadable date stayed so when its field was off the screen while the format
    changed (the form left, before or during the save, or the death date hidden). The format a date was
    typed in is now kept with the date, not in the drawn field. Tested for those cases and for a phone
    turned under Settings, with dates that could and couldn't be read, up to the dates sent.
    Rerun: shared 686 on the JVM, 477 on JS and on Wasm, 487 on Android; the Android debug build.

## 2026-12-29 — Plan E13 user profile and account settings

- Scheduled [FT-158, FT-160 and FT-161](#e13--user-profile-and-account-settings) as P2 for
  web, Android and iOS. GEDCOM import and later work move down three places together.
- Deferred [FT-159](#ft-159--choose-system-light-or-dark-appearance) at the user's request.
  Its acceptance criteria remain available for a future enhancement.
- Moved the linked status table to the top. The delivery log is the sole tracker
  for epics and stories. Pull requests remain the review process.
- Checked the rendered board, totals, story links, queue positions and dependencies.
  Planning only. No application, schema or deployment changes.

## 2026-12-29 — FT-153 Find a person in the tree

Status: done; client, plus a shared name comparison in `:core`. No API or schema change.

- ***Find person***, beside the root picker, opens a panel with a name field and everyone who matches,
  with their dates (also while *Show dates* is off). The person chosen is selected and centered; the
  view and its root stay. It searches the loaded tree and sends no request.
- **Search.** Every word typed must be in the name, in any order, without regard to accents or case.
  The relationship editor's choosers use the same search, so they ignore accents too now, and the
  duplicate check compares names through the same folding (more letters than before, and accents
  written as separate marks). Hidden people are left out before anything is compared.
- **Outside the view.** "*Zoe isn't in this view*" with *Show in whole tree*, in the person's sheet on a
  phone. It goes when the selection, view or root changes.
- **Keyboard and screen readers.** The arrows move the highlighted result and keep the focus in the
  field; Enter takes it and Escape or Back closes the search. Then the focus is on the person's card,
  on *Show in whole tree*, or back on the button. Every change of the highlight is announced.
- **PR #102 review.** Enter after Tab and an arrow takes the person announced; a search opened again
  during the move to a card keeps the focus, also from the outside-the-view message; typing announces
  the count and the new highlight in one message, which the apps get as a live region; opening the
  search closes the root picker's list, so results and *Show in whole tree* fit a short window; and
  every accented Latin, Greek and Cyrillic letter matches both of its spellings ("Nguyễn"), and Greek σ and its
  word-final ς count as one letter, so capitals find a name at every letter typed.
- **Drafts.** The search lies over an open or hidden relationship draft and never changes it. While
  picking on the tree, finding someone centers them without picking them.
- **Fixed on the way (web).** Once a text field had closed, keys did nothing until the next click:
  Compose removes the field's hidden input and the browser's focus falls to the bare page. Such keys
  now go to the canvas. The app's root also no longer takes the focus from something that just got it.
- **Defaults, not user decisions:** the matching rule, the highlighted first match and centering only
  while picking.
- **Verification.** `SearchTextTest`, `PersonSearchTest`, controller tests (inside and outside the view, drafts,
  Back, what closes the search), `PersonFinderTest` (rendered: keyboard, namesakes, phone, a long name) and
  `KeysToCanvasWebTest` (both web targets). Shared client tests (JVM 661, JS and Wasm 473 each, Android host
  483), `:core` and `:server` tests and the Android debug build pass. Chrome on the local stack, by
  keyboard after opening: an accented search, all results, Escape, someone outside *Ancestors* shown in the
  whole tree, a draft kept, browser Back, no request. Android emulator (Pixel 9 Pro XL): the same
  outside-the-view flow, with the Enter key sent instead of the on-screen Search key.
- **Not verified:** a real screen reader, iOS (not compiled; no Mac) and a physical phone. Hidden people
  and dates in the results are covered by tests only, not in Chrome.

## 2026-12-29 — FT-157 Bloodline view on the tree

Status: done; client only, no API or schema change.

- ***Bloodline*** is a view beside *Side*, with its *Bloodline of* picker and *Bloodline of [name]* in
  the side panel. The view and the person are in the address; the person is centered.
- **What is drawn.** Blood relatives only, by FT-156's rule. A child's line starts from their
  biological parents alone: from the couple's dot when both are, or from that one parent's card, on
  a bar of its own, when the other partner is a step or adoptive parent. Such a line is solid, with
  no "Step" label; the panel and family details still show every relationship.
- **One copy of the tree.** The app runs the rule on the tree it has loaded, so the people, the lines
  and the count can't disagree, online or offline. It doesn't call FT-156's server read.
- **Messages.** A notice counts the Not specified relationships left out, and someone without blood
  relatives sees their own card and a message. English and Spanish (*Familia de sangre*).
- **Defaults, not user decisions:** the Spanish name, and a blood relative's childless partnership with
  someone who isn't one is not drawn.
- **Verification.** `BloodlineViewTest` (people, couples, and which card each line really leads from),
  controller tests (address, Back, a late *Side* answer, a retry), an offline test (the only biological
  link changed to Step, then *Bloodline* opened offline) and `BloodlineRenderTest` (the drawn line of
  the cousins' stepchild in pixels, both relationships in family details, notice, empty message, panel
  button, Spanish). Six deliberate faults each fail at least one test.
  Shared client tests (JVM 633, JS and Wasm 459 each, Android host 470) and the Android debug build pass.
  On the local stack with a blended family, Chrome: the lines, family details, the panel button,
  Back, a fresh load, and a partner who isn't a blood relative saved but not drawn, as the editor says.
  Android emulator (Pixel 9 Pro XL): the same view from the panel, and again offline after a restart.
- **PR #101 review:**
  - *Lines.* A child of one partner standing right under the couple's dot had a line that ran into the
    couple's, as if both were the parents. So did a child recorded in two families (second review), which
    joined a half-sibling to the wrong couple, and neighbouring families whose lines overlap: 3 to 14%
    of random test trees had such a line. Now the overlapping bars of a whole generation each have
    their own height, in an order that keeps every child's line off the drop of parents who aren't
    theirs; a parent's drop moves along their card when no order is enough; and a child with lines from
    two sets of parents has a separate entry for each. Tests follow every drawn line of every family, for
    every mix of up to five children of each kind and for 400 random families.
  - *Speed.* Keeping lines apart no longer scans every person for every family: on 8,191 people the
    whole *Bloodline* layout takes about 50 ms on the JVM, from about 140 ms.
  - *Messages.* In a short window the messages above the tree could take the whole canvas. They now leave
    it 96 dp and scroll in what remains (one line at least), also with Page Up and Page Down; this goes
    for every branch view. Rendered tests at 600 × 320 and 600 × 360 dp check *Fit*, the whole card and
    that both messages can be reached. Chrome and the emulator weren't walked through again.
- **Known limits:** when a child is drawn a generation lower than a sibling and right below them, the
  line passes behind the sibling's card, as in the whole tree. Lines can also touch when a couple is
  drawn across two generations because their records fit no rows (a partner of both a parent and that
  parent's child). The other views keep their layout, where neighbouring families' lines can overlap.
- **Not verified:** iOS (not compiled; no Mac) and a physical phone.

## 2026-12-28 — FT-156 Resolve a person's blood relatives

Status: done; `:core` and server only. No schema change, and nothing in the app uses it yet (FT-157).

- **The rule.** `:core` `Bloodline`: the person, their biological ancestors on every side and all
  biological descendants of those. Each parent's link counts on its own, so a stepfather in a blended
  family stays out while the mother is followed. The walk goes up first and only then down, so a
  half-sibling never leads to their other parent.
- **Not specified links** are left out and counted: once per parent and child, and only when
  recording that link as Biological would add someone. That includes a parent who is already a
  relative (a cousin) but whose own ancestors are not.
- **The read.** `GET /api/v1/trees/{treeId}/people/{personId}/bloodline` returns
  `{people, notSpecifiedLinks}` for any active member, from one snapshot and redacted like *Side*.
  A person of another tree is a `404`. It runs the `:core` rule itself, so there is no SQL version
  to keep in step. Grants, home branches, proposals and the other views are unchanged.
- **Verification.** `BloodlineTest` covers every case of the story, and compares the count with its
  definition on 400 random trees. Four deliberate faults (counting only absent parents, going up from
  everyone, counting a pair twice, following step links) each fail at least one test. On PostgreSQL 16:
  a blended family where the route agrees with `:core` for all 17 people, a loop, another tree's
  person, non-members, and each kind of reader's redaction over HTTP.
  Core (163 on each of JVM, JS, Wasm and Android host), server (322) and shared client tests (JVM 606,
  JS and Wasm 439 each, Android host 450) and the Android debug build pass.

## 2026-12-28 — FT-152 Fit the tree and keep the place while zooming

Status: done; client only, no API or schema change.

- ***Fit*** under the zoom buttons, on every platform, shows the whole drawn tree in the middle
  with a margin, never above 100%. When someone would be behind the zoom controls it fits beside or
  above them instead. Nothing fits by itself.
- **How far (user decision).** *Fit* zooms out as far as the tree needs. By hand (wheel, pinch, −) one
  can zoom out to that same level and no further; a tree that fits at 50% or more keeps the 50% minimum.
- **Small cards (user decision).** Below 50% a card shows only the name, in larger letters; below 25% it
  is plain, with its selected and root borders. Screen readers hear the same at every zoom.
- **Steady zoom.** The buttons and the reset keep the middle of the canvas in place, a pinch the point
  between the fingers (and it follows them when they move together). FT-150's visibility limit wins.
- **Defaults, not user decisions:** below 50% the buttons go in steps of 1.5×; lines and borders keep
  their 50% thickness on screen; in a canvas too short for a column the zoom controls are a row, or
  two by two where the side panel leaves too little width for that.
- **PR #99 review, fixed.** In a short window with the side panel open (600 × 360, or 640 × 360 with
  the relationship editor) the row of zoom controls was wider than the canvas, so *Fit* and the reset
  shrank to nothing. The controls now go two by two there, with a smaller margin, and every button
  stays at least 48 dp wide. A button also keeps the keyboard focus when the arrangement changes.
  Rendered through the whole screen at five window sizes, with the panel and with the editor, in
  English and Spanish; the new tests fail on the code before the fix.
- **PR #99, second review, fixed.** In a still shorter window (640 × 300 with the relationship editor)
  *Fit* left people under the zoom controls: the grid left almost no canvas free, and the visibility
  limit then moved the fitted tree 24 dp inward, under the buttons. The controls now always leave a
  strip of 32 dp, moving closer together if they must (in a canvas lower than 88 dp they can't), and
  a tree that is wholly in view is no longer moved. The rendered tests compare every card with every
  button after *Fit*, through the whole screen at eight window sizes and on 36 small canvases.
- **Verification.** `TreeFitTest` and `TreeZoomTest` (calculations) and `TreeFitRenderTest` (rendered:
  small, wide and tall trees, each control, a pinch, the visibility limit, *Fit* during a move to a
  person). Eight deliberate faults (among them the controls' corner, the middle, the fingers' point, the
  smallest zoom and what screen readers hear) each fail at least one test. Shared JVM (606), Wasm and JS (439 each) and Android host (450) tests and the
  Android debug build pass. On a disposable stack, Chrome: *Fit* on 23 and 59 people, +, reset, the
  wheel stopping at the fit level, hiding the panel, *Fit* from the keyboard. Android emulator (Pixel 9
  Pro XL): *Fit* at 11%, plain cards with their names still read out, +, and a two-finger pinch.
- **Not verified:** iOS (not compiled; no Mac) and a physical phone.

## 2026-12-28 — FT-149 Open the tree after accepting an invitation

Status: done; client only, no API or schema change.

- **Cause** (the story's lead, confirmed): accepting navigated to the tree, whose screen still held
  the refusal from before; an open tree screen was reused and only its branch view was loaded.
- **After accepting,** everything read of that tree before is dropped and it loads fresh, once: the
  screen, a late answer to an earlier request and, on the apps, the offline copy. Someone who went
  back to the tree, or to a person in it, before the answer came sees that page load again.
  Accepting isn't repeated if the load then fails: *Try again* only reads the tree.
- **A refused tree** (`403`/`404`) now offers *Try again* beside *Back to your trees*, also on a
  person page; it had only the way back. Opening a tree that couldn't be loaded loads it again;
  one already loaded isn't read again. Other refusals keep only their way back.
- **Unchanged:** the token stays out of routes and the state; no other tree is read.
- **PR #98 review, fixed.** (1) A refusal still on its way replaced a tree that *Try again* or
  opening it again had since loaded; only the latest load's answer is now taken, also for the
  branch view, the capabilities (a late one closed an open editor) and the tree list. (2) On the
  apps, a refusal or tree list asked for before joining deleted the joined tree's new offline copy;
  it now deletes nothing saved since. A refusal of the tree still deletes everything when one of
  its people was refused meanwhile. A saved tree list no longer deletes anything. (3) *Try again*
  on a page of one tree also read a failed tree, and failed photos, left behind; it now reads only
  what the page on screen shows. (4) A tree list asked for before joining, answered after the new
  one, was still saved over it, so *My trees* offline missed the joined tree; no saved answer is
  now replaced by one asked for earlier.
- **Verification.** Controller tests: accepting after a refusal (each read once, no other tree), a
  late refusal from before joining, a load that fails after accepting, going back to the tree or a
  person or away before the answer, and opening a refused or a loaded tree again. An offline test
  that a copy saved before joining is never shown and another tree's stays; a rendered test of the
  refusal pages; for the review, late refusals, capabilities, branch and tree list, and the requests
  *Try again* sends. Removing each part of the fix fails at least one of them. Shared JVM (580), Wasm
  and JS (429 each) and Android host (440) tests and the Android debug build pass. Chrome on a
  disposable stack with a second account: the tree refused (`403`, *Try again* too), the invitation
  accepted, then the tree, bundle and capabilities each read once (`200`) and the tree shown (before the
  review fixes; not repeated after them).
- **Not verified:** the apps on a device (the offline part is tested on the JVM); iOS not compiled
  (no Mac).

## 2026-12-27 — FT-151 Center the canvas on the chosen person

Status: done; client only, no API or schema change.

- **Centering.** *Center tree here*, the *Centered on* / *Side of* picker, *Side of [parent]*,
  *Show in tree* and a link that names a root person glide the canvas until that person is in the
  middle, at the current zoom. A branch view is rebuilt first. Pressing again after moving away
  centers again. A drag, the wheel or a finger stops it for good.
- **Into view only if hidden.** A relative chosen from the side panel's lists, and the person
  *Back to tree* returns from. A tapped card moves nothing; nor does someone the view doesn't draw.
- **Back to tree** lost the zoom and place, since the person page dropped them; they now last as
  long as the tree screen.
- **Phones.** The middle is that of the canvas above the person's sheet; a sheet pulled up over
  the tree returns to half height first.
- **PR #97 review, fixed.** (1) Choosing a relative from a sheet pulled all the way up left their
  card behind it; the sheet now returns to half height for that too. (2) In a short window (400 ×
  600) the half-height sheet covered the whole canvas and the person was centered behind it. When a
  card doesn't fit above the sheet, the toolbar (unusable behind it) gives way until it closes.
  (3) A relative chosen while a branch view had failed moved the next view opened. That request
  now ends with its selection, view or root. Four new tests fail on the code before the fixes.
- **Defaults, not user decisions:** the view chips leave the canvas where it is; browser Back or
  Forward to another root or view centers its root person, as it can't be told from a link.
- **Verification.** `CenterOnPersonTest` (rendered; the edges and the middle at three zooms, a
  zoom on the way, every way to stop it, and through the real app: panel shown and hidden, a
  branch view, *Back to tree*, the lists, a phone's sheet, windows 400 to 800 high) and eight controller tests, one or more
  per entry point. Ignoring the sheet, leaving it pulled up, or dropping the viewport with the
  screen each fails its test. Shared JVM (558), Wasm and JS (416 each)
  and Android host (427) tests and the Android debug build pass. Chrome walkthrough on a
  disposable stack with a 24-person tree: a link with a root, the reported case (twice, after
  dragging away), *Back to tree*, a parent out of sight, *Descendants* and *Show in tree*.
- **Not verified:** the phone layout outside the rendered tests (Chrome kept its window size; no
  Android phone), and iOS (not compiled; no Mac).

## 2026-12-27 — FT-150 Pan the tree by dragging and zoom with the wheel

Status: done; client only, no API or schema change.

- **Panning.** Dragging with the main mouse button from empty canvas, a line or a card moves
  the tree with the pointer in both directions; a press that moves less than 4 dp is still a
  click. A connection handle keeps its own drag (FT-116). The cursor is a grab hand over the
  canvas and a closed hand during a drag.
- **Wheel.** It zooms continuously between 50% and 150% at the pointer; Shift+wheel moves
  sideways. The event is always consumed, so the browser page neither scrolls nor zooms. The
  zoom buttons now go to the next step from an in-between zoom.
- **Room and limit.** A whole window of room on every side lets anyone reach the middle. Part of
  the drawn tree (a card or a line, not just the drawing's rectangle, whose corners are often
  empty) stays in view, also after the zoom buttons, a pinch or a resize. Touch scrolls as
  before; if it ends where nothing is drawn, the canvas moves back.
- **Found in the walkthrough and fixed:** the closed hand never showed, because its modifier was
  added during the press; it is now always present and only changes its icon.
- **PR #96 review, fixed.** (1) A diagonal line between partners on different rows counted as its
  bounding box, so the canvas could be panned to the empty space beside it; the line itself now
  decides. (2) The room was half a window, so zooming out after panning far ran out of scroll
  range and moved the zoom point while the tree was still in view; the room is now a whole
  window. A finger can therefore scroll farther past the tree before the canvas moves back.
  Three new tests fail on the code before the fixes.
- **PR #96 second review, fixed.** Showing the side panel again could leave the tree out of view:
  FT-129's handler put the remembered offset back after the visibility rule had corrected it. The
  handler (`holdOffsetAcrossResizes`) is gone; `TreeViewport.settle` now applies the visibility
  rule to the remembered offset at the new size, on both axes in one pass, and keeps it for when
  the panel hides again. Two new `SidePanelViewportTest` tests fail on the code before. Its
  `aScrollWhileHiddenIsKeptWhenThePanelComesBack` used an offset that showed no part of the tree;
  it now uses one that does.
- **Verification.** `TreeNavigationTest` (rendered: drag, click against drag, handle, other
  buttons, everyone to the middle at three zooms, the limits, wheel at a point and at both zoom
  limits, 120 small steps without drift, no in-between frame, one-person tree, touch),
  `TreeVisibilityTest` and `WheelUnitWebTest`; the FT-129 offset tests pass (one changed in the second review, above). With
  the visibility rule, the same-pass offset and the drag's consume checks removed in a
  throwaway copy, 8 of the new tests failed. `TreeCanvasTest`'s off-screen family check now
  counts the room. Shared JVM, Wasm, JS and Android host tests and the Android debug build pass.
  Chrome walkthrough on a disposable stack with a 134-person and a one-person tree: panning
  (also with the editor open and while picking), wheel zoom, cursors, the limit, and the wheel
  over the person search.
- **Not verified:** a physical trackpad (its small wheel steps were simulated in Chrome), Firefox
  and Safari, and iOS (not compiled; no Mac).

## 2026-12-27 — Bloodline view: two stories

Status: planning only; no application change.

- **Request (user, 2026-12-27).** A view like *Side* that shows only blood relationships.
- **Findings (code inspection).** *Side* follows every child link (`:core` `BranchResolution`)
  and adds partners. Since FT-112 each child records a relationship per parent, so biological
  links can be told apart without a schema change. `BranchDirection` also defines grants, so
  this view needs a rule of its own rather than a new direction there.
- **User decisions.** Every blood relative (biological ancestors on all sides and their
  biological descendants); Not specified links are left out with a notice; partners who aren't
  blood relatives are hidden; scheduled after the navigation stories as P2.
- **Backlog.** Added to E2: [FT-156](#ft-156--resolve-a-persons-blood-relatives) #27 (the rule and
  the server read) and [FT-157](#ft-157--bloodline-view-on-the-tree) #28 (the view). FT-031 and
  everything after it move down two places (#27–#42 → #29–#44). To do 23 → 25.
- **Verification:** board totals and order numbers counted from the rows and compared with each
  story's own line. Tracked in GitHub as
  [#93](https://github.com/jlvarona/family-tree/issues/93) and
  [#94](https://github.com/jlvarona/family-tree/issues/94).

## 2026-12-27 — E12 Moving around the tree: epic and stories

Status: planning only; no application change.

- **Report (user, 2026-12-27).** On the web there is no way to pan around the tree: someone
  outside the view is reachable only by zooming out, and *Center tree here* doesn't bring a
  person to the middle of the screen.
- **Findings (code inspection, not yet reproduced in a browser).** The canvas scrolls with the
  wheel (Shift+wheel sideways) but draws no scrollbars, and a mouse drag does nothing.
  `FamilyTreeController.centerOn` only changes the route's root person; nothing scrolls the
  canvas to them, and the whole-tree layout doesn't depend on the root, so there the button
  updates the *Centered on* picker, the root card's border and the person the next branch view
  opens on, but the canvas stays where it was. `BringIntoView` handles only a selected family or child's line. The
  scroll range ends at the content's edge, so a person near an edge couldn't be centered.
- **User decisions.** Drag pans and the wheel zooms at the pointer; centering keeps the zoom;
  the mini-map, keyboard panning, fit/steady zoom and finding a person each get a story. The
  two fixes go first as P1.
- **Backlog.** Added [E12](#e12--moving-around-the-tree) with FT-150 #18 and FT-151 #19 (P1,
  before FT-149 #20), then FT-152 #21, FT-153 #22, FT-154 #23 and FT-155 #24 (P2, before
  FT-118's reserved #25). No existing order changes. To do 17 → 23.
- **Verification:** board totals counted from the rows; story anchors checked. Tracked in GitHub as
  epic [#85](https://github.com/jlvarona/family-tree/issues/85) with one issue per story.

## 2026-12-26 — Prepare a dedicated Railway deployment

The user requested configuration, documentation and a PR only. No Railway project,
domain, database or bucket was created, and no hosted deployment was attempted.

- [Railway IaC and operator guide](../.railway/README.md) target a separate
  `family-tree` production project in the Mappy Roadmap workspace. The operator
  must supply the new UUID and public web/auth origins before planning. The
  definition rejects mismatched projects and environments.
- Added production images for Wasm/Caddy, Ktor and Keycloak with a user-free
  web realm. Each backend has a separate PostgreSQL 16 volume. Photo uploads
  use a private Railway bucket. Added a Ktor `/health/live` probe outside the
  public proxy. No schema or local development configuration changes.
- Local validation passed for the five offline IaC tests, TypeScript checks,
  Ktor `ApplicationTest`, both Gradle distributions and all three Docker builds.
  A disposable stack applied V1–V18, served Wasm and runtime settings, returned
  401 on unauthenticated `/api/v1/me` and kept the probe private. A temporary
  user completed Keycloak PKCE login with the expected issuer, audience and email.
  The hosted plan, bucket rules, upload round trip and backups remain unverified.
- PR #84 follow-up. The Windows [PowerShell preflight](../.railway/README.md#windows-powershell-preflight)
  finds the native CLI when only npm launchers are on `PATH`. Reproduced the
  SDK lookup failure with Railway 5.91.2 and Node 24.19.0, then verified the
  same offline evaluation returned all eight resources. All six checks passed
  on Windows, including missing-binary handling and repeated setup.

## 2026-12-13 — FT-122 Queue a new family with its child as one proposal

Status: **Done** on `claude/FT-122-combined-proposal`.

- **Problem.** FT-113's one-step save (a new family and a child's link to it) was refused
  with `403 NEEDS_APPROVAL_COMBINED` whenever either part needed approval, because a
  proposal held one write. A contributor outside the branch couldn't propose "a new family
  with this child" at all.
- **User decisions (2026-12-13, the recommendations).** Once approved, the two parts revert
  per part (the link, then the family), like a live one-step save; a graph changed since
  queuing refuses approval with the replayed write's usual error (`400` cycle, `404` gone,
  `409` conflict), as single proposals do. The backlog review's atomic-undo refinement was
  not adopted.
- **Server.** New proposal operation `CREATE_UNION_WITH_CHILD` (`:core` `ProposalOperation`,
  one `RECORD` field; V18 extends `change_proposal_operation_check`). `WriteScope.together`
  runs both parts inside one savepoint in `PROPOSE` mode, the child link checked against the
  new family even when the family part is pending (a reach or reveal found after a part
  marks the whole write pending instead of throwing), then rolls both back and stores one
  proposal (subjects: everyone either part touched; no `requestId` or confirmation stored).
  Approval replays `UnionService.createUnionWithChildIn` in `REVIEW` mode, so reviewer scope
  and the branch owner's proposer-exposure checks cover both parts and a refused part writes
  neither. Retries return the same proposal through `WriteRequests`.
- **Apps.** `FamilyTreeApi.createUnionWithChild` returns a `WriteResult`; a queued save closes
  the editor with **Submitted for approval** (`Notice.RelationshipQueued`) and draws nothing.
  The editor's combined-approval refusal (`EditorError.NEEDS_APPROVAL_COMBINED` and its
  string) is gone; `NEEDS_APPROVAL_COMBINED` remains for FT-132's mixed person saves. The
  proposals pane shows "Add a new family with a child" as **The new family** (partners, type,
  dates) and **The child** (the child and each parent's relationship), names from the tree
  through `ProposalContext`, so hidden people stay "Private" and no ID is shown. EN/ES.
- **Docs.** Decisions table row "Combined relationship proposals (FT-122)"; ARCHITECTURE
  (one-step save, proposals pane); relationship editing (editor states, API table); this
  log's board, story and database design (V18).
- **Tests.** Server (`OneStepFamilySaveTest`): a combined save queues once per request ID
  with nothing in the graph changed and no request ID stored, also when only the child is
  outside the branch; a branch owner approves it whole and each part then reverts; one that
  widens the proposer's reach is a `403` for a branch owner with neither part written, and the
  tree owner approves it; reject and withdraw leave the graph unchanged; a cycle made since
  queuing refuses approval with nothing written. Apps: the controller submits once and shows
  Submitted for approval; the HTTP client reads a `202` as queued; a rendered proposals-pane
  test with a hidden child.
- **Verification.** `gradlew :core:jvmTest :app:shared:jvmTest :app:shared:wasmJsTest
  :app:shared:testAndroidHostTest :server:test --continue`: core 153 (JVM), server 318
  (Testcontainers), shared JVM 507, Wasm browser 402, Android host 414; none failed or
  skipped. No live browser walkthrough of a contributor's combined save was done.

## 2026-12-12 — FT-112 and FT-142 Per-parent relationships, stored, edited and shown

Status: **Done** on `claude/FT-112-per-parent-relationships` (FT-142 built in the same change).

- **Problem.** FT-111 modelled a relationship per parent, but the database, API and apps still
  held one family-level relation, so Sofía still couldn't be Ana's biological child and Luis's
  stepchild in their family.
- **User decisions (2026-12-12).** Pull FT-142 (editor and display) into this change instead
  of an interim UI; **discard** existing child links rather than convert them (test data).
- **Schema (V17).** Deletes every `union_child` row, the change proposals that create, change
  or remove a child link and the retry records of child-link writes, and advances the graph
  generation of trees that had links; drops `union_child.relation`; adds `union_child_parent`
  (one row per recorded parent, cascading with its link, the parent a same-tree person).
- **Server.** Links, requests and proposals carry `parents: [{parentId, relation}]`.
  `RelationshipChecks.readParents` refuses a parent outside the family or listed twice (`400`
  `PARENT_OUTSIDE_FAMILY`); a union update removing or replacing a partner with a recorded
  relationship is a `409` `PARENT_RELATION_RECORDED`, checked after the branch checks on the
  stored partners. The biological-parent warning counts per parent and only for newly
  biological parents. Every child-link create and update reads the partners again under the
  relationships lock (a change since its branch checks is a `409`), so it can't record a
  relationship to a partner a concurrent change removed (PR #82 review). Merges move the retired
  parent's rows to the survivor, giving each changed link a fresh version and its own audit entry
  (PR #82 review), and merge two links
  of one family entry by entry (a contradiction is the usual `409`). A child-link audit entry
  from before V17 is not revertible (`ActivityRules.legacyChildLink`, `UNSUPPORTED`, `409` if
  forced). Privacy unchanged: entries go wherever the relation went.
- **Apps (FT-142).** The editor asks "Relationship to Ana" and "Relationship to Luis"
  separately (Biological, Adopted, Step, Foster, Not specified; none pre-selected), never asks
  about a parent hidden from the viewer (a new link records nothing to them, an edit keeps
  what was recorded), names each answer in the summary, and *Load the latest and review* keeps
  only the parents the user changed. Family details, *Families* lists, the person page, "Side of
  [parent]" (Not specified last), proposals and the tree show each parent's relationship; a
  child's line is dashed when any recorded relationship isn't biological and its label names the
  parent for a mixed link ("Step (Luis)"). EN/ES strings. The mobile offline bundle moved to the
  key `graph-v2/{tree}` so an older copy is never read.
- **Docs.** Decisions table row "Per-parent storage, migration and editor (FT-112, FT-142)";
  [relationship editing §10](design/relationship-editing.md#10-a-relationship-for-each-parent-ft-111-contract-milestone-b)
  (storage, editor, display); ARCHITECTURE; README (V17 deletes child links); database design.
- **Tests.** Server: `PerParentRelationshipsMigrationTest` (V17 on synthetic data: links,
  child-link proposals and retry records gone, people, families and other proposals kept,
  generation advanced, the new constraints), a blended family's mixed types, entries outside the
  family, a partner with recorded relationships refused and one without allowed, a queued
  partner change re-checked on approval, one parent's entry edited alone, merges moving and
  merging entries (a pre-merge link version is then stale), a relationship edit waiting for a
  concurrent partner removal and refused, a pre-V17 audit entry not revertible, and two new
  tenant foreign keys. Core:
  `ActivityRulesTest` (legacy child-link entries). Apps: editor tests for each parent asked
  separately, Not specified, hidden parents, per-parent rebase and a stepparent adding no
  biological parent; a rendered test of the "Step (Luis)" label and the dashed-line rule. Existing
  tests moved to the per-parent API.
- **Verification.** `gradlew :core:jvmTest :app:shared:jvmTest :app:shared:wasmJsTest
  :app:shared:testAndroidHostTest :server:test --continue`: core 153 (JVM), server 314
  (Testcontainers), shared JVM 505, Wasm browser 401, Android host 413; none failed or skipped.
  After the PR #82 review fixes (server only): `:server:test` 315, none failed.
  No live browser walkthrough of the editor was done; the rendered JVM UI tests cover the
  labels.
- **Not done here.** Whether an entry about a parent hidden from the viewer should be withheld
  stays open (today's exposure kept). Replacing a partner who has recorded relationships stays
  refused; the apps never change partners (no reparenting in Milestone A).

## 2026-12-12 — FT-111 Model each parent's relationship to a child

Status: **Done** on `claude/FT-111-per-parent-model` (the model and contract; persistence is FT-112).

- **Problem.** A child link held one family-level relation, so Sofía couldn't be biological
  to Ana and step to Luis in their family without losing that she is Pedro's biological child
  elsewhere, or making Luis a third biological parent.
- **User decisions (2026-12-12).** "Not specified" is an explicit choice (never pre-selected),
  stored as no entry: the child stays a member, that parent isn't biological. Replacing or
  removing a partner is refused while a child has a relationship recorded to them. The
  per-parent entries are fields of the child link (one version, audit entry, revert and
  proposal per change). FT-111 delivers `:core` and the contract only.
- **Model (`:core` `relationships/ParentRelations.kt`).** `ChildLink.parents` maps a parent's
  person ID to a `ChildRelation`; `relationships/Family.children` now holds a `ChildLink`
  per child. `Family.uniform` reads today's family-level records as the same relation to every
  partner, so `RelationshipChecks` (server) and `RelationshipEditor` (apps) behave exactly as
  before; `withChild` replaces their hand-built copies. `Family.withPartners` keeps the staying
  partners' entries and gives a newcomer none. `ParentRelations.read` refuses unknown
  relations, a parent listed twice and a parent outside the family; `toDtos` writes the API
  shape. `biologicalParentsOf` counts per parent (partners of the family only).
  `RelationshipRules.departingPartnerHasRelations` is the outgoing-partner rule, for FT-112 to
  wire into union updates (on today's records every partner has a relation, so wiring it now
  would refuse every partner change).
- **Contract.** `ParentRelationDto` and the error codes `PARENT_OUTSIDE_FAMILY` and
  `PARENT_RELATION_RECORDED` are defined, not yet sent. `PersonMerge.childLinksConflict`,
  `mergedChildLink` and `childLinkAfterParentMerge` give merge semantics. Traversal, side
  shortcuts, duplicate scoring, audit, revert, proposals, privacy, test-data treatment and the
  GEDCOM mapping are in [relationship editing §10](design/relationship-editing.md#10-a-relationship-for-each-parent-ft-111-contract-milestone-b);
  the decisions table has the row "Per-parent child relationships (FT-111)".
- **Tests.** `ParentRelationsTest` (13): the blended family (Sofía biological to Ana and Pedro,
  biological to Ana and step to Luis; Mateo with the opposite types), editing one parent's
  entry, one parent and several families, Not specified still a member, a new partner given
  nothing, a partner with entries refused (replaced or removed) and one without allowed,
  biological parents counted per parent (a third family adds only the biological partner),
  entries for outsiders never counted, self-parenting and role reversal through a step link,
  reading the API entries, Milestone A records, and both merge cases.
- **Verification.** `gradlew :core:allTests :server:test :app:shared:jvmTest
  :app:shared:testAndroidHostTest :app:shared:wasmJsTest --continue`: core 152 on JVM, JS
  browser and Wasm browser; server 308 (Testcontainers); shared JVM 500, Android host 409, Wasm
  browser 397; none failed or skipped, so the rewired server and editor checks behave as
  before. `:core:allTests` also tried `:core:compileTestKotlinIosSimulatorArm64`, which fails on
  `main` too: Kotlin/Native rejects the commas in backtick test names in `EditAuthorityTest` and
  `PersonVisibilityTest` (untouched here; CI has no iOS job). No browser check: nothing visible
  changed.
- **Not done here (by decision):** no schema, server, API or UI change; FT-112 persists the
  entries and switches the API, FT-142 the editor and display. Open: whether an entry about a
  parent hidden from the viewer should be withheld (today's exposure kept).

## 2026-12-12 — FT-147 Draw ended partnerships with dotted lines

Status: **Done** on `claude/FT-147-ended-partnership-lines`.

- **Problem.** Every saved partnership line looked the same, so a divorce followed by a
  remarriage showed two identical couples; only unsaved drafts and drags had a pattern.
- **Status rule (`tree/PartnershipStatus.kt`, pure).** `PartnershipStatuses.of(union, people)`:
  `ENDED` when an end date or end reason is recorded (the former `DIVORCED` type read through
  `UnionKinds`), `CURRENT` when neither is, `WITHHELD` when a partner is a placeholder
  (`redacted`) or not among the viewer's people, since `ViewerPolicy` then sends no ending.
  Never from union order, a later marriage, sex or age; each repeated partnership of a couple
  has its own.
- **Drawing (`ui/TreeCanvas.kt`).** `PlacedFamily.partnerLine` names the line between the two
  partners (still one of `lines`, so hit testing, selection and positions are unchanged). It
  alone takes the status: `ENDED` round grey dots (3 dp, 6 dp apart, still dots at the 50 %
  zoom step), `WITHHELD` the connector at 45 % opacity, `CURRENT` solid. The drop, the
  children's bar and child lines are untouched (descent is never ended), and the dots stay
  distinct from FT-121's 4/4 grey child dashes and the accent 8/6 draft dashes. A single
  parent's family has no partner line. PR #80 review: a couple's repeated partnerships each get
  their own partner line, 10 dp apart around the cards' middle (`REPEATED_PARTNER_GAP`; cards
  don't move, and the couple's dots stay within one target, so a tap still asks "Which one?"),
  so a current line never fills an ended one's gaps; and a selected or drop-target ended line is
  highlighted as larger accent dots (5 dp, 8 dp apart) instead of a solid bar.
- **Words (EN/ES).** The family line's name adds "Current" / "Actual", "Ended" / "Terminó" for
  an end date alone (an end reason already reads "Ended: divorce"), or "Ending not shown" /
  "Fin no visible". Statuses are computed in `TreeCanvas` from the bundle's people, so every
  view (whole tree, ancestors, descendants, side) and the offline copy (FT-022) use the same
  visible data; a save or revert redraws after the tree reloads.
- **User decisions (2026-12-12).** Withheld endings get their own lighter line and wording
  rather than solid "current"; no recorded ending is announced as "Current".
- **Tests.** `PartnershipStatusTest` (6: divorced then remarried with both families keeping the
  child, end reason or end date alone, the legacy type, repeated partnerships, hidden and
  unknown partners withholding even a sent reason, a single parent with no partner line);
  rendered `TreeCanvasTest` (3: each status named in English, the Spanish names, and pixels: an
  ended partner line has gaps and dots while a current one is solid, a withheld one solid but
  lighter, and the ended family's child line solid); PR #80 review (2: a couple's divorce and
  remarriage on separate lines with unmoved cards, the divorce dotted and the remarriage solid in
  either union order; a selected ended family keeping its gaps in the accent colour).
- **Verification.** `gradlew :app:shared:jvmTest :app:shared:testAndroidHostTest
  :app:shared:wasmJsTest` passed: shared JVM 500 (498 before the PR #80 review fixes), Android
  host 409, Wasm browser 397, none failed or skipped. Browser (Chrome, Windows, local stack, owner, Walkthrough EN test tree): Ana
  López with Pedro Gómez and with Luis Martín both drew solid; *Edit partnership* → Ended,
  Divorce (no end date) → saved: the Ana–Pedro line became dots on both sides of the couple's
  dot while Ana–Luis and both families' drops and children stayed solid; clicking the dot
  still opened its details with the highlight; at 150 % the dots are clear, at 50 % the line
  shows as faint dots (too small for the screenshot tool to count). *Activity* → Revert put
  the line back to solid, and the test record is as before (two audit entries remain).
- **Not checked:** the withheld style in a browser (the owner sees everyone; covered by the
  rendered test), a real screen reader, and the Android and iOS apps on a device (same shared
  canvas; Android host tests pass).

## 2026-12-12 — Review remaining story definitions and drafts

Reviewed all 33 unfinished stories (20 To do, 1 In progress, 12 Draft).
[The backlog review](backlog-review-2026-12-12.md) records readiness and refinements
for the current queue, proposed definitions and acceptance criteria for thirteen
scheduled placeholders, and a next step for each of the twelve drafts. It also
identifies inconsistent status/priority summaries, approved-but-unscheduled GEDCOM
scope, missing platform prerequisites and uncovered product scope.

Corrected the local epic-table/E9 summaries and README's mobile status, and aligned
FT-112's integration criteria and FT-149's Try again requirement with their existing
GitHub issues. GitHub issues were read but not edited.

**User decisions after review:** adopt explicit display-name selection, searchable
alternate names, birth/married/former/alias/other categories, unknown/overlapping dates
and existing contributor/proposal rules. Optional partnership links remain undecided.
Defer native desktop and the existing-realm theme rollout; record Mac availability
as the blocker for FT-118/FT-126. Queue FT-031 → FT-127 → FT-128 at #27–#29,
after the relationship milestone and before billing; later slots shift by three.
Keep later placeholder work unready and prioritize the current queue. Name-history
implementation remains unscheduled; parent-model answers are still pending.

This review changes no application behavior or priorities. Unanswered choices remain
proposals. Validation: documentation and current GitHub issue/PR metadata review;
no application tests run. No open draft PRs were found; the draft review concerns
backlog stories. FT-145 PR #78 remains open and was not code-reviewed in this audit.

## 2026-12-12 — FT-145 Put a calendar icon and a format example inside the date field

Status: **Done** on `claude/FT-145-date-field-icon`.

- **Before.** `ui/DateInput` (every date field: Add person, *New person…*, Edit person,
  the relationship editor's start and end dates) had a separate *Calendar* text button
  under the field and no example in it; Material's text field shows a placeholder only
  while the field is focused, as its label sits inside an empty one.
- **Change.** The field now holds a `TextFieldState` (what the user types goes to
  `onChange`; a change from outside — tidied on leaving the field, another format, a picked
  day — is written back), so it can use `TextFieldLabelPosition.Attached(alwaysMinimize =
  true)`: the label stays above the field and an empty field shows a gray example,
  `1971-03-13` written in the effective format and app language (03/13/1971, 13/03/1971,
  1971-03-13, "13 Mar 1971" / "13 mar 1971"), refreshed when the format changes. It is a
  placeholder, never the field's text or value. The examples under the field (and the
  uncertainty wording, validation messages and notes) are unchanged, so guidance stays
  after typing. A trailing calendar `IconButton` (a project vector drawable,
  `drawable/calendar.xml`; no icon library added) replaces the text button: named
  "Calendar"/"Calendario" (the existing strings), with the open/closed state, expand and
  collapse actions for screen readers, keyboard operation and a 48 dp target. For a range
  or period it is disabled with the existing explanation, as before.
- **Tests.** `DateInputTest` (rendered): the example for each format, refreshed on a
  format change and never a value; the Spanish example and icon name; a value (partial or
  unreadable) hides the example and keeps the guidance, clearing shows it again; the icon
  opens and closes the calendar with its state, expand/collapse actions and 48 dp target,
  and the old text link is gone; a range disables it with the explanation; at 280 dp and
  200 % text the icon stays inside the field and the label and example show. The FT-131
  and FT-144 calendar tests now open the calendar through the icon; Enter and Space on the
  focused icon open and close it.
- **Verification.** `gradlew :app:shared:jvmTest :app:shared:testAndroidHostTest
  :app:shared:wasmJsTest` passed: shared JVM 489, Android host 403, Wasm browser 391, none
  failed or skipped. Browser (Chrome, Windows, local stack, Add person on a test tree,
  cancelled; nothing saved): the label above the field, 03/13/1971 in gray in the empty
  field (Automatic, en-US) under it, the icon inside the field; clicking it opened and
  closed the calendar, and typed text replaced the example with the examples still below.
- **Finding (not from this story).** In that Chrome session, Enter and Space did not
  activate any button reached with Tab from a text field: the new icon, the *Sex* menu and,
  on a `main` build in a separate worktree, the old *Calendar* link alike (Escape did
  nothing either). It is older than FT-145 and needs its own investigation; the rendered
  test shows the icon itself handles both keys.

## 2026-12-12 — FT-143 Open the side panel when a tree target is selected

Status: **Done** on `claude/FT-143-panel-on-selection`.

- **Cause.** FT-129's `TreeScreen.sidebarCollapsed` was cleared only by *Show panel*, a
  flow starting, a pick on the tree and a Back that left a draft open. `selectPerson` and
  `selectFamily` changed the selection under a hidden panel, so after *Hide panel* a
  chosen card or family stayed out of sight (E11 report).
- **Fix.** Both now clear the flag whenever they select something: a person, a family
  junction or a child's line, by pointer, keyboard or screen reader on the canvas, from the
  selected person's *Families* list (`openFamilyDetails`) or relatives list, and also the
  target already selected. Deselecting (empty canvas, the phone sheet dismissed, `null`),
  Back unwinding the family and then the person, an unknown family and a selection
  refused while a removal is being sent change nothing about the panel. A confirmation
  asked on a family is dropped for another target, as before, and nothing is removed.
  With a hidden draft a selection shows the panel with that draft unchanged (it keeps the
  panel's place, as in FT-129), never replacing or saving it; pick-on-tree rules are
  unchanged. Focus stays where the user chose (only *Hide/Show* move it), and the viewport,
  selection and phone sheets behave as before (phones have no side panel).
- **Tests.** `FamilyTreeControllerTest` (FT-143 section): each target kind and the list
  entry point show the panel; reselecting does; deselecting, Back and an unknown family
  don't; a removal being sent keeps selection and panel; an asked removal is dropped for
  another target; a hidden draft is shown unchanged with no write. A new
  `removalGate` in the fake API holds a removal in flight. `WideSidePanelTest`
  (rendered, 1280 × 800): hide the panel, click a card, it returns with that person;
  hide again, activate a family target as the keyboard or a screen reader does, it returns
  with the family; deselecting leaves it hidden. The five "shows the panel" tests fail
  without the fix.
- **Verification.** `gradlew :app:shared:jvmTest :app:shared:testAndroidHostTest
  :app:shared:wasmJsTest` passed: shared JVM 482, Android host 403, Wasm browser 391, none
  failed or skipped. Browser (Chrome, Windows, local stack, a test tree; nothing written):
  with the panel hidden each time, a pointer click on a card brought it back with that person,
  as did clicking the already-selected card again and pressing Enter on a card focused with
  Tab (focus stayed on the card), and a click on a family junction brought back its family
  details; a click on empty canvas and Escape clearing the selection left it hidden. Not
  checked: a child's line in the browser (rendered and controller tests cover it), Android
  and iOS (no side panel there; sheets unchanged).

## 2026-12-11 — FT-146 Restore photo display and verify the media path end to end

Status: **Done** on `claude/FT-146-photo-display`.

- **Cause (reproduced, proven).** The client and the store were fine; the server signed
  with the wrong key. Photos work when the server is started from the shell holding the
  store's `AWS_ACCESS_KEY_ID` / `AWS_SECRET_ACCESS_KEY` (README), and fail completely
  otherwise: the AWS SDK's default chain then fell back to a `~/.aws` profile (on this
  machine a 2017 file with another account's key). Every presigned upload and image was
  signed with that key; the store logged `InvalidAccessKeyId` and answered `403`, and the
  person page said "The photo couldn't be loaded" (uploads: "couldn't be sent"). Nothing
  said so at startup, and a real AWS key ID was sent to the local store. A plain
  `.\gradlew.bat :server:run` from a new terminal or an IDE hits it.
- **Ruled out, with evidence (Chrome, local stack, 2026-12-11).** With matching keys:
  two existing photos (768×768 and a 1440×1920 phone JPEG) loaded (`…/download` 200,
  store 200) and displayed; a new synthetic PNG went through picker → presign → `PUT` →
  finalize → attach → download → display and survived a reload. The picker ran inside
  the click's user activation. Bucket CORS answered the page's origin
  (`http://localhost:3000`) and kept its rules across a store restart; another origin
  (`http://127.0.0.1:3000`) is refused, as configured.
- **Fix (user decision: shared `.env`).** The server takes `AWS_ACCESS_KEY_ID`,
  `AWS_SECRET_ACCESS_KEY` and `MEDIA_S3_BUCKET` from the git-ignored `.env` Docker
  Compose already reads for the store (a variable set in the environment wins), so both
  use one key pair from any shell. `:server:run` names the file (`family_tree.dotEnv`)
  and `config/LocalDotEnv` reads it with Compose's rules: inline comments, single and
  double quotes (also followed by a comment), `export`, `KEY: value`, a later line
  winning. A value Compose would rewrite (a backslash, or `$` outside single quotes) is
  not used and the startup warning names it, so the server never signs with a value the
  store doesn't have (PR #76 review: the first loader kept comments and quotes). As in
  Compose, a quote after an even number of backslashes ends a quoted value, so a skipped
  entry such as a Windows path ending in `\\"` never hides the lines after it (second review). A leading UTF-8 byte order mark is
  dropped, as Compose does, so a file saved with one keeps its first variable (third review). `S3ObjectStore.credentialsFor`: with an explicit
  endpoint only the environment's key pair (or the SDK's JVM system properties), never a
  profile or instance role; Amazon S3 keeps the default chain. `S3ObjectStore.checkAccess`
  (`HeadBucket`) runs at startup for a local store and `main` logs one `PhotoStorage`
  warning (no key pair, refused, bucket missing, not answering) naming the fix, without
  stopping; the `MEDIA_S3_CREATE_BUCKET` bootstrap runs only when the store accepts the
  server (it used to stop startup with an exception). Direct presigned transfers, the
  private bucket and redaction are unchanged; no bytes go through the API.
- **Tests.** `LocalDotEnvTest`: synthetic entries (comments, quotes, `export`, spacing,
  multi-line, CRLF) read as Compose reads them, compared with `docker compose config`
  itself (skipped only without the Docker CLI), with escaped-quote and escaped-backslash
  entries placed before them, and a file saved with a byte order mark and the access key
  on its first line (read from disk, compared with Compose); values Compose rewrites and lines it rejects give nothing; the environment wins. `MediaCredentialsTest` (no containers; a temporary profile through the SDK's
  system properties): a local endpoint never resolves the profile's key, the key pair it
  is given (or `.env`'s, after the process's own) is used, and Amazon S3 still finds the profile. `MediaRoutesTest` (SeaweedFS
  container): the startup check reports OK, REFUSED for another account's key (whose
  presigned link the store answers with `403`, the failing layer), BUCKET_MISSING,
  UNREACHABLE and NO_CREDENTIALS, and its messages carry no credential values. Existing:
  the FT-008 round trip, `GrantPrivacyTest` (photos download only for readers who see the
  person), FT-134's photo retry.
- **Verification.** `gradlew :server:test` passed (308 tests after the review fixes, none failed or skipped). Browser (Chrome, Windows, local stack: SeaweedFS 4.54,
  Keycloak 26.7.1; server started from a shell without the key pair): before the fix the
  synthetic photo's link got `403` and the page showed the message with *Try again*;
  with the fix and no `.env`, the startup warning "no credentials" and `503` with *Try
  again*, the page usable; with `.env`, no warning, *Try again* showed the photo, a new
  synthetic JPEG uploaded and displayed, a reload kept it, and an existing photo loaded
  (`200`/`200`). `docker compose --profile media config` reads the same values from
  `.env`. After the review fix, `:server:run` with a temporarily annotated `.env` (a
  comment after the key, the secret in double quotes with a comment) started without a
  warning, so the store accepted the key; `.env` was restored. Not checked: Android and iOS (they use the same server-signed links; iOS needs
  a Mac), a hidden person in the browser (covered by `GrantPrivacyTest`).

## 2026-12-11 — FT-144 Keep typed dates and the calendar on the same day and month

Status: **Done** on `claude/FT-144-typed-date-calendar`.

- **Cause (reproduced in Chrome).** The typed date was never wrong: `DateEntry` reads `03/13/1971`
  in month/day/year as `1971-03-13`, and the calendar's grid and selection (UTC days, from
  `IsoDates.epochDay`) were March 13. Only its words were not. Compose Material3 1.12's web
  `PlatformDateFormat` formats the month heading and each day's name with
  `Date.toLocaleDateString` in the browser's own time zone, from the UTC midnight the calendar
  model works in, so anywhere behind UTC (the Americas) UTC midnight on 1 March 1971 is still
  28 February: the heading read "February 1971" over March's grid with the 13 selected, and every
  day's screen-reader name was the day before. Android (java.time) and iOS (`NSDateFormatter` set to
  UTC) format in UTC and were not affected; the calendar never changed the stored value.
- **Fix.** `ui/CalendarFormatter.kt` `calendarDateFormatter()` (expect/actual), passed by
  `DateInput` to its `DatePicker`: Material's own `DatePickerDefaults.dateFormatter()` on Android,
  iOS and desktop, which format in UTC already; on the web a formatter that writes the same labels
  as Material's web formatter (`toLocaleDateString` with the options of its default skeletons
  `yMMMM`, `yMMMd`, `yMMMMEEEEd`) with `timeZone: 'UTC'`, the zone of the calendar's days, so the
  browser's zone never takes part. Wording, language and grid are Material's, unchanged. (The first
  version handed Material an instant at noon of that day in the browser's zone; PR #75's review
  showed that a zone that skipped a whole day has no such instant: Pacific/Apia has no 30 December
  2011 and Pacific/Kiritimati no 31 December 1994, which became the next day.)
- **Tests.** `webTest` `CalendarFormatterWebTest` (headless Chrome, Wasm and JS): the reported date's
  heading and day name, January/December, the leap day, 1969-12-31 and 1901, years 1000 and 2100,
  Spanish labels and the abbreviated date failed in this machine's UTC−7 zone before the fix
  ("Expected <March 1971>, actual <February 1971>"). Skipped days (30 December 2011, 31 December
  1994), March 1971 and Spanish under the browser zones Pacific/Apia, Pacific/Kiritimati,
  America/Phoenix, Pacific/Pago_Pago and UTC: Chrome on Windows ignores `TZ`, so the test makes
  `toLocaleDateString` default to that zone, as a browser there would (a guard test checks that the
  override takes effect); the noon-instant version failed it ("Pacific/Apia. Expected <Friday,
  December 30, 2011>, actual <Saturday, December 31, 2011>"). `DateInputTest` (rendered, JVM): the exact input through opening, closing, leaving the
  field and reopening (March 1971, the 13 selected, value unchanged), typing key by key while the
  calendar is open, boundary days, picking another day. `DateEntryTest`: the reported text both
  ways, never swapped in day/month/year, and epoch-day round trips across the boundaries and
  before 1970.
- **Verification.** `gradlew :core:jvmTest :app:shared:jvmTest :app:shared:wasmJsBrowserTest`
  passed (475 shared JVM and 383 Wasm tests, no failures); `:app:shared:jsBrowserTest` for the new
  web test passed. After the review fix: `:app:shared:jvmTest` (475), `:app:shared:wasmJsBrowserTest`
  (385) and `:app:shared:jsBrowserTest` for `CalendarFormatterWebTest` (6) passed, and
  `:app:shared:compileAndroidMain` compiled. Browser check (Chrome in America/Phoenix, UTC−7, local stack, account format
  Automatic → month/day/year, 2026-12-11): the browser itself formats UTC 1 March 1971 as "February
  1971" the way Material did; in *Add person* typing `03/13/1971` and opening the calendar showed
  "March 1971" with the 13 selected, unchanged after closing, leaving the field and reopening;
  picking the 31 wrote `03/31/1971`; `01/01/1971` opened on "January 1971" (Friday 1 selected) and
  the previous month read "December 1970" (starting Tuesday). Not checked in the browser: Spanish
  (the web test covers its labels) and saving a person, as the fix doesn't touch the stored value
  and no test tree was free to write to.

## 2026-12-06 — FT-148 End the Keycloak session when signing out on the web

Status: **Done** on `claude/FT-148-web-signout` (device checks pending, below).

- **Cause (confirmed by a failing test).** *Sign out* is pressed inside the Account panel, an
  FT-116 Back layer whose history entry is the marked `…?open=1` copy of the route. Signing out
  cleared the state, so the history sync saw nothing open and removed its own entry with
  `history.back()`, after `SessionManager.signOut` had already started `location.assign` to
  Keycloak's end-session URL. A later Back cancels that navigation in the browser, so the page
  stayed on the app's sign-in screen with the Keycloak session alive, and the next *Sign in* went
  through silently. The same happened from any open layer (a selected person, a draft…).
- **Fix.** `FamilyTreeController.signOut` now calls `leaveOpenEntries` before anything else
  changes: it forgets the page's open entries and only unmarks the current one in place
  (`replaceUrl`, i.e. `history.replaceState`), so the history sync has nothing to go Back for
  and the end-session navigation is the last thing the page does. The plain entry under the
  replaced one stays (one repeated Back after signing in again). FT-116's leave warning is still
  switched off first; open-marker behaviour while signed in is unchanged.
- **No ID token.** `SessionManager.signOut` treats an empty ID token like a missing one (a saved
  app session can hold one when a refresh returned none) and, instead of a logout that can't name
  the session, signs out locally with `SignedOutReason.PROVIDER_SESSION_MAY_REMAIN`; the sign-in
  screen says the account service's sign-in may still be active, that closing the browser may not
  end it (browsers can restore session cookies, and Keycloak's Remember Me keeps a persistent one),
  and to sign out on the account service's own page or clear the browser's data for it (EN/ES
  `signed_out_provider_session_may_remain`; wording changed in PR review). Nothing of the session stays in sessionStorage, as
  before (pending request and active flag removed).
- **Android and iOS (code inspection).** The apps don't unwind with history
  (`unwindsWithHistory` is false), so `syncHistory` never runs there and nothing can cancel the
  logout: `AndroidBridge.navigate` opens it in a Custom Tab and `IosBridge.navigate` in a
  non-ephemeral `ASWebAuthenticationSession` sheet, both with `id_token_hint`, and the saved
  session is cleared first. Not affected; not yet checked on a device (FT-125/FT-126 cover the
  themed sign-in walkthroughs there).
- **Tests.** `FamilyTreeControllerTest`: signing out from the Account panel and from a changed
  relationship draft unmarks the entry before the session leaves, issues no `history.back()`,
  and leaves the leave prompt off; both fail without the fix (2 of 3 selected tests failed).
  `SessionManagerTest.signOutWithoutAnIdTokenSaysTheProviderSessionMayRemain`: no navigation,
  the reason, the saved session cleared.
- **Verification.** `gradlew :app:shared:jvmTest --tests "*FamilyTreeControllerTest" --tests
  "*SessionManagerTest"` passed; full `:app:shared:jvmTest :app:shared:wasmJsTest` passed (471 JVM and 379 Wasm tests, no failures). Browser
  check (Chrome, local stack: `:server:run`, Wasm dev server, Keycloak 26.7.1, 2026-12-06): signed
  in as `dev@example.com`, opened *Walkthrough EN*, opened the Account panel (address
  `…?open=1`) and pressed *Sign out*: the page went to Keycloak's end-session URL with
  `client_id` and `id_token_hint` and showed "You are logged out"; back on the app, *Sign in*
  showed Keycloak's credentials form instead of signing in silently. Repeated the same sign-out,
  then signed in as the local test account `member@example.com` in the same browser: the header
  showed that account and only the tree it was invited to.

## 2026-12-06 — FT-122 approved and scheduled

Status: planning only; no application or schema change.

- The user approved FT-122's scope and delegated its placement in the work order.
- FT-122 moves from `Draft` to `To do`, P2, order #24, tracked by [#72](https://github.com/jlvarona/family-tree/issues/72).
- Schedule it after FT-111 #21 → FT-112 #22 → FT-142 #23 so composite proposals use the
  parent-specific model and editor, and before FT-121's Milestone B walkthrough so the
  contributor's combined-save path can be verified there.
- FT-118 moves to #25, FT-121 to #26 and FT-030 to #27; the existing unused #27 slot
  absorbs the insertion, so FT-032 #28 and all later orders stay unchanged.
- Board: To do 24 → 25, Draft 13 → 12. FT-122's original atomic approval, privacy,
  audit/revert and retry requirements remain in scope. README setup and current
  architecture are unchanged because no behavior is implemented here.
- Verification: board totals and unique execution orders checked; story status,
  scheduling decision and GitHub issue agree. No application tests required.

## 2026-12-05 — E11 scheduled

Status: planning only; no application change.

- The user approved the recommended sequence (2026-12-05): the E11 drafts and the reused E8
  prerequisites move to `To do` as FT-148 #14 (sign-out, P1), FT-144 #15 (typed dates, P1),
  FT-146 #16 (photos, P1), FT-143 #17, FT-145 #18, FT-147 #19, FT-149 #20, then FT-111 #21 →
  FT-112 #22 → FT-142 #23 (per-parent relationships, which also unblock FT-121's Milestone B).
  Existing orders from #24 on are unchanged; priorities are unchanged.
- Board: To do 14 → 24, Draft 23 → 13; each story's tag line and its GitHub issue status updated.
- Verification: board totals counted from the rows.

## 2026-12-05 — E11 Sign-out and invitation stories from the FT-121 walkthrough

Status: planning only; no application change.

- The user asked (2026-12-05) to add the two problems the FT-121 walkthrough found outside the
  relationship editor to the backlog. Added to E11 as `Draft` stories with GitHub issues:
  FT-148 ([#68](https://github.com/jlvarona/family-tree/issues/68), P1: web sign-out doesn't end
  the Keycloak session, so the next sign-in is silent as the same user) and FT-149
  ([#69](https://github.com/jlvarona/family-tree/issues/69), P2: accepting an invitation after
  the tree answered `403` keeps showing the refusal). Each records the observation, an
  unconfirmed lead from code inspection, acceptance criteria and verification.
- Board: Draft 21 → 23; no order numbers (drafts await the user's review).
- Verification: board totals counted from the rows; story anchors and issue links checked.

## 2026-12-05 — FT-121 Milestone A walkthrough (web), two fixes

Status: **In progress** on `claude/FT-121-milestone-a-walkthrough`. Milestone A's walkthrough
is done on the web (below) and on Android (the user's run on a device, 2026-12-05: "Android
seems to work fine"; scenario-by-scenario results and the language used weren't itemized);
iOS (FT-118, needs a Mac) is **deferred, not passed**. The story stays in progress for
Milestone B's walkthrough. The user
asked to run Android themselves, defer iOS, fix both defects in this story, and enable sharing
for S16/S20 (2026-12-04/05).

**How it was walked.** Chrome on the local stack (Wasm dev server, `:server:run`, Keycloak
26.7.1), 2560×1351 viewport, on two seeded trees ("Walkthrough EN": Ana, Luis, Carlos, Elena,
Pedro, Sofía, Tomás, Rosa; "Recorrido ES", the same people), as the owner, and for S16/S20 as a
second local test account invited as CONTRIBUTOR on Carlos's descendants with partners, later
changed to VIEWER (`INVITATIONS_ENABLED=true`). Spanish was walked by setting the page's
`navigator.language` to `es-ES` (the UI follows `Locale.current` without a reload). Offline was
simulated by making the page's `fetch` reject `/api/` calls. Results by scenario of
[§7](design/relationship-editing.md#7-walkthrough-scenarios-ft-121-release-checks):

| Scenario | Web (EN) | Notes |
| --- | --- | --- |
| S1 partnership only | Pass | Partnership 1975, not ended; dashed "Draft" preview, then saved. |
| S2 child of two parents | Pass (EN, ES) | *Pick on tree* banner; *New person…* with "about 1985" / "hacia 1985". |
| S3 one parent | Pass | "Family of Pedro Gómez"; no invented second parent. |
| S4 adoptive family | **Fail → fixed** | Saved as Adopted with no biological-parent warning, but the line was solid and unlabelled; now dashed and labelled (below). |
| S5 foster family | Not walked separately | Same path as S4; the same fix applies (rendered test covers STEP/FOSTER). |
| S6 repeated partnership | Pass | Existing-partnership note, Marriage 2015 saved, "Which family?", "Which one did you mean?" on the shared dot. |
| S7 off-canvas person | Pass | "Not in this view: …"; drawn once the view includes them. |
| S8 duplicate while typing | Pass | "Already in the tree? Use Pedro Gómez" once the given name is complete; draft kept. |
| S9 full sibling | Pass | Joins the siblings' family. |
| S10 half-sibling | Pass (EN, ES) | Choosing the full siblings' other parent is blocked; Ana + Pedro family created, not Ana + Luis. |
| S11 drag between people | Pass | Both directions ask the same named question; cancelling a drop-filled draft asks nothing. |
| S12 drop on a family | Pass | "Add a child to the family of …", partner preselected. |
| S13 drop on empty canvas | Pass | *New person as …* menu → short form with life dates → editor with both people. |
| S14 duplicate link | Pass | Refused with *View relationship*. |
| S15 cycle | Pass | Refused with the ancestor message. |
| S16 contributor outside the branch | Pass | Partnership: "Submitted for approval…", not drawn. Child with a new family: refused ("…Ask the tree owner to record the family first. Nothing was saved."). |
| S17 offline save | Pass | Draft kept, one request; *Try again* saved once (API: one union). |
| S18 Back / Escape / discard | Pass | Discard question, Escape, browser Back, search Back. The `beforeunload` prompt was not exercised (a native dialog blocks automation; FT-116 tests cover it). |
| S19 unlink and remove | Pass (EN, ES) | Removal confirmations, offline keeps them, a partnership with children is refused; nobody deleted. |
| S20 viewer | Pass | No Add person, Connect to…, edit buttons or handles; "You can view this family but not change it." |
| S21 conflict | **Fail → fixed** | *Load the latest and review* then Save erased another writer's start date (lost update); fixed below. |
| S22 ended / divorce without a date | Pass | Ended with nothing filled saves reason Unknown; clearing a divorce's date keeps the divorce. |

Card dates (FT-133) showed throughout, and *Link child* is gone from every screen.

- **Fix, S21 (lost update):** `RelationshipEditor.rebase` kept every field of an edited
  partnership and sent it at the new version, so a value another writer saved meanwhile was
  overwritten with the user's stale copy. The draft now remembers the values it loaded
  (`loadedPartnership`, `loadedRelation`); *Load the latest and review* keeps only fields the
  user changed (dates compared by stored value) and takes the rest, and `wasEnded`, from the
  latest record, and a second conflict compares with what was just loaded (as
  `PersonEditor.rebase` since PR #55). A child's relation follows the same rule. PR #67 review:
  the ending (*Ended*, end date, end reason) is kept or taken as one unit, so a changed end date
  is never hidden by another writer's *Not ended* and dropped from the save.
- **Fix, S4/S5 (contract §4):** adopted, step and foster child lines are drawn dashed (4 dp on,
  4 dp off, the connector colour, unlike the accent-coloured 8/6 draft dashes) with the relation
  written beside the line above the child's card ("Adopted" / "Adopción"); birth lines stay solid.
  The label is hidden from screen readers, which already hear the relation in the line's own name.
  PR #67 review: a child's lines all end at one point, so each child gets one label listing its
  distinct relations in family order ("Adopted · Foster"), never one label painted over another.
  FT-147's dotted ended partnerships will need a third, distinguishable pattern.
- **Docs:** README (proposals paragraph, the FT-005 manual check, the iOS checklist) and
  ARCHITECTURE no longer describe *Link child*; a stale strings.xml comment is renamed.
- **Tests added:** `RelationshipEditorTest` (7: another writer's untouched change kept, the
  user's changed date kept over the latest, a latest ending taken, a child's relation, a changed
  end date kept against a latest *Not ended*, a cleared ending kept against a latest end date, an
  untouched ending taken whole); rendered `TreeCanvasTest` (2: the adoptive line labelled with no
  label on a birth line; an adoptive and a foster family share one "Adopted · Foster" label).
- **Verified:** `./gradlew :app:shared:jvmTest --tests '*RelationshipEditorTest' --tests
  '*TreeCanvasTest' --tests '*FamilyTreeControllerTest'` passed (30, 5, 173), then
  `./gradlew :app:shared:jvmTest :app:shared:testAndroidHostTest :app:shared:wasmJsTest` passed
  (shared JVM 464, Android host 391, Wasm browser 373); after the PR #67 review fixes, the same
  run passed with shared JVM 468, Android host 394, Wasm browser 376. The Wasm dev build showed the new line
  style in the browser. Not run: server tests (no server change), the iOS build (no Mac).

**Remaining limitations (for the user's review):**

- **Android:** walked by the user on a device with the checklist in the PR and reported
  working; no per-scenario notes were recorded, so Android has no itemized evidence here.
- **iOS (FT-118):** deferred, needs a Mac; not passed.
- Where a child's birth and adoptive lines run down the same column, the overlapping part still
  looks solid; the label carries the relation there.
- Not fixed, observed outside the editor's rules: web *Sign out* returned to the app's sign-in
  screen without ending the Keycloak session, so the next *Sign in* was silent as the same user
  (seen twice); accepting an invitation after the tree had already answered `403` kept that
  cached refusal until the tree was opened again from *My trees*. Now E11 drafts
  [FT-148](#ft-148--end-the-keycloak-session-when-signing-out-on-the-web) and
  [FT-149](#ft-149--open-the-tree-after-accepting-an-invitation-even-after-an-earlier-refusal).
- Minor observations: the search field isn't focused when the search view opens; the summary
  doesn't mention dates; the duplicate check suggests matches on surname and sex alone; the
  pick banner for a sibling's other parent names the existing sibling; the "Draft" tag can sit
  over a card's name; the selected-person panel's *Parents* list is unlabelled with adoptive
  parents first; two families of the same couple share one dot (told apart by "Which one?");
  *View relationship* from a duplicate refusal drops the draft; the first characters typed
  right after a form opens were lost once.
- **Next:** Milestone A is closed apart from iOS; Milestone B's walkthrough stays in this story.

## 2026-12-04 — E11 Dotted lines for ended partnerships

Status: planning only; no rendering or relationship data changed.

- Added FT-147 ([#66](https://github.com/jlvarona/family-tree/issues/66)) to E11:
  ended partnerships use dotted connectors and current partnerships stay solid,
  including divorce followed by remarriage. Use the existing recorded ending
  status; do not infer an ending from the most recent partnership.
- Keep child lines and parentage intact, distinguish dotted saved connections
  from dashed drafts, preserve selection and respect hidden relationship metadata.
- Code inspection: saved layout segments currently render solid, with no ending
  style; draft and drag previews alone receive a dash effect.
- Verification: story/epic links, board totals and documentation diff checked.
  No application tests run for this planning change.

## 2026-12-04 — E11 Test data may be discarded

Status: planning clarification on `codex/E11-correction-stories`; no data erased
and no application/schema change.

- The user confirmed all existing data is test data and may be erased if erroneous
  or incompatible. This supersedes the earlier preserve-and-review policy.
- Simplified FT-111, FT-112 and FT-142: no legacy preservation, backfill or
  legacy-review UI is required. A test-data reset/discard approach is sufficient.
  Parent-specific correctness, tenant isolation and the new-Flyway-migration rule
  remain requirements for the implementation.
- Updated the epic, affected stories, decision table, relationship contract and
  review PR. Story counts, priorities and implementation status are unchanged.
- Verification: checked documentation and remote issue consistency plus
  `git diff --check`. No application tests required for this documentation change.

## 2026-12-04 — E11 Reported corrections and verification plan

Status: planning only on `codex/E11-correction-stories`; no application or schema
change. The user finished collecting corrections and requested an epic and stories.

- Added E11 and five Draft stories, FT-142–FT-146, covering per-parent UI, panel
  reopening, calendar accuracy, date-field controls/examples and photo display.
  E11 reuses the existing E8 FT-111/FT-112 model/migration stories.
- Published [E11 #57](https://github.com/jlvarona/family-tree/issues/57) with
  seven linked stories (#58–#64); FT-111/FT-112 retain their existing repository IDs.
- Initially recorded a preserve-and-review policy for old family-level types;
  the later test-data clarification below supersedes that policy.
- Code inspection confirms the shared child type, selection leaving the collapsed
  state untouched, and the separate calendar button without a placeholder.
  The wrong-month and photo reports still need reproduction; their stories specify
  evidence and regression checks rather than claiming a cause.
- Reviewed affected documentation: decisions and backlog updated; current architecture,
  database reference and README setup remain accurate because no behavior changed.
- Verification: documentation diff, story IDs, dependencies, links and board totals.
  No application tests run for this planning change; no live browser verification claimed.

## 2026-12-04 — FT-133 Toggle responsive life dates on tree cards

Status: **Done** (story complete; awaiting the user's review) on
`claude/FT-133-card-dates`. The user asked for FT-133 next (2026-12-04), after FT-132 merged.

- **Data projection (no request per card):** the whole-tree bundle `GET …/graph` gains
  `lifeEvents` (`:core` `LifeEventDto`: id, person, type, date; no places or notes), every
  BIRTH and DEATH event of the people the caller can see, read in the bundle's own
  `REPEATABLE READ` snapshot with one tree-scoped query (`EventRepository.listLifeEventsByTree`,
  on the existing `event_tree_id_idx`); a hidden person's are never read into the response.
  The mobile offline cache keeps the bundle as the server sent it, so it holds no more. No
  migration.
- **Interpretation:** `state/CardDates` builds each visible card's dates with the person page's
  own `PersonProfile.timeline` and `lifeFacts` (so the FT-132 rule: several different recorded
  dates show "b. dates differ", never one of them), and nothing for a placeholder whatever was
  received.
- **Display:** the card's second line shows "b. …  ·  d. …" (es "n." / "f.") in the account's
  date format; when that doesn't fit the card's width (measured), the years
  (`:core` `DateDisplay.formatYears`: "about", ranges and periods kept with years; "before"/"after"
  a day or month kept as written, since "before 1901" would exclude early 1901), then an
  ellipsis. Screen readers hear "Born … . Died …" in full words. With no recorded date, or with
  dates turned off, the line is Living/Deceased/Private as before. Cards keep their size, so
  the layout, selection, handles and the viewport don't move when dates change or are toggled.
- **Toggle:** *Show dates* (a checkbox-like chip after the view chips, phone and wide layouts),
  on by default, applies to every view and is remembered on that browser (`localStorage`
  through new `BrowserBridge.preferenceGet`/`preferenceSet`; the apps keep it in their
  persistent stores) across sign-outs; it loads nothing and saves nothing on the server
  (`AppState.showCardDates`, `FamilyTreeController.setCardDates`).
- **Tests added:** `:core` `DateDisplayTest` (years keep every qualifier); server
  `AuthenticatedAccessTest` (the owner's bundle carries both life events without notes; a
  member's carries the deceased person's death and none of the hidden people's dates);
  `CardDatesTest` (3: recorded dates, conflicts, hidden person); a controller test (default on,
  remembered, kept through sign-out, no request); rendered `CardDatesRenderTest` (3: full dates
  and spoken words, years on narrow cards with "about" kept, long names, no date on a
  placeholder, *Show dates* hides in place and is remembered).
- **Verified:** `./gradlew :core:jvmTest :core:jsTest :core:wasmJsTest :server:test
  :app:shared:jvmTest :app:shared:testAndroidHostTest :app:shared:jsBrowserTest
  :app:shared:wasmJsTest :app:shared:compileKotlinJs :app:androidApp:assembleDebug
  :app:desktopApp:compileKotlin` passed: core 138 on JVM, JS and Wasm, server 297, shared JVM
  459, Android host 387, JS and Wasm browser 369; the JS compile, Android debug build and
  desktop compile.
- **Not run:** browser checks of the toggle's persistence across reloads and of zoom levels
  against the real stack; the iOS build (no Mac).
- **Next:** E9 is complete; the remaining backlog is on the status board.

## 2026-12-04 — FT-132 Capture optional birth and death dates

Status: **Done** (story complete; awaiting the user's review) on
`claude/FT-132-life-dates`. The user asked for FT-132 next (2026-12-04).

- **Decisions (user, 2026-12-04; decisions table, "Life dates (FT-132)"):** the save unit is
  one atomic request (every changed part queued as its own proposal, all or none, when it
  needs approval); a full Edit person form; only a certain birth-after-death blocks a save.
- **`:core`:** `life/LifeDates` (`outOfOrder`, `problems`, `recorded`), shared by server and
  clients; `CreatePersonRequest` gains `birthDate`, `deathDate`, `requestId`; new
  `LifeEventChange`, `SavePersonRequest`, `SavePersonResponse`; error codes
  `LIFE_DATES_OUT_OF_ORDER` and `DEATH_RECORDED`.
- **Server:**
  - `POST …/people` saves the optional dates as the new person's BIRTH/DEATH events in the
    same transaction (`EventService.createForNewPerson`), and is retry-safe.
  - `PUT …/people/{personId}/with-life-dates` (`PersonService.savePersonOutcome`): the person
    and one change per kind of life event (create, new date, clear, remove at its version)
    through the existing `…In` bodies; unchanged parts skipped; `LifeDates.problems` enforced;
    queued part by part with proposals on (`202`), a live/queued mix refused (`403`
    `NEEDS_APPROVAL_COMBINED`); retry-safe.
  - **V16** (`V16__person_save_requests.sql`): `write_request` operations `CREATE_PERSON` and
    `SAVE_PERSON`, `person_id`, `proposal_ids uuid[]`; person delete and merge clear
    `person_id` (`WriteRequests.forgetPerson`).
- **Client:** birth and (when not living) death date inputs on Add person and the
  relationship editor's *New person…* (`LifeDateInputs`), with a request ID reused only for
  the same retry; **Edit person** on the person page (`ui/PersonEditorPane.kt`,
  `state/PersonEditor.kt`, `AppState.personEditor`): names, sex, living with a privacy note,
  life story, recorded dates (one edited, several listed for the user to choose, none → a new
  one), explicit removal of the recorded death when marking someone living, *Load the latest*
  after a conflict keeping typed values, discard question on Back/Escape/Cancel, the web
  leave prompt, closed on route change or lost edit access. Applied saves refresh the person,
  timeline, family and tree; queued saves say so and change nothing. The person page header
  says when recorded birth or death dates differ instead of showing the first one.
- **Tests added:** `:core` `LifeDatesTest` (4); server `PersonLifeDatesTest` (9: create with
  dates and without, contributor's new person, refused creates writing nothing, create retry /
  reuse / already applied, one-unit save with one audit per record, unchanged save, stale
  person, cleared date keeps the event, rollback on stale event / another person's event /
  invalid or out-of-order date, living with a recorded death, an existing inconsistency not
  blocking, out-of-branch save refused with sharing off and queued part by part with it on,
  replayed and approved, in-branch contributor save live and retry-safe, request ID reuse);
  shared `PersonEditorTest` (7), six controller tests (create dates and request IDs, applied,
  queued, failed save retry, conflict reload, Back/discard/route change), rendered
  `ui/PersonEditorPaneTest` (2: several births chosen by the user; living change note and
  explicit death removal).
- **Verified:** `./gradlew :core:jvmTest :core:jsTest :core:wasmJsTest :server:test
  :app:shared:jvmTest :app:shared:testAndroidHostTest :app:shared:jsBrowserTest
  :app:shared:wasmJsTest :app:shared:compileKotlinJs :app:androidApp:assembleDebug
  :app:desktopApp:compileKotlin` passed: core 137 on JVM, JS and Wasm, server 294, shared JVM
  450, Android host 381, JS and Wasm browser 363; the JS compile, the Android debug build and
  the desktop compile.
- **Not run:** browser walkthroughs of Add person and Edit person in both languages against
  the shared server and Keycloak; the iOS build (no Mac).
- **Review fixes (PR #55, 2026-12-04):** a repeated create is projected through the caller's
  current `ViewerPolicy` (it returned later private edits); a hidden person's stored dates no
  longer take part in the save's checks (a guessed date could probe a private birth); person
  saves lock the person row `FOR NO KEY UPDATE` before reading the events (two concurrent saves
  could store a birth after the death); *Load the latest* refreshes every field and date the
  user didn't change (it could clear a newly recorded birth and undo another editor's change).
  Second round (re-review of `df067a2`): a hidden person's person part is never skipped as
  unchanged (a matching name guess answered 200 and a wrong one 202); a date kept by *Load the
  latest* whose event was removed, or where a birth or death was recorded meanwhile, no longer
  moves to the remaining event: the field asks the user to choose and Save waits
  (`LifeField.orphaned`, `BIRTH_EVENT_REMOVED`/`DEATH_EVENT_REMOVED`).
  Regression tests: server `PersonLifeDatesTest` (now 12: replayed create after an owner's
  private edit, hidden-date and hidden-name probes, concurrent birth/death saves held on a row
  lock), `PersonEditorTest` (now 9: a remote birth and sex change while the name was edited; an
  edited birth removed remotely while another survives).
- **Limits:** a person with several recorded deaths can't be marked living from this form;
  only the dates of life events are edited here (places and notes are kept); the tree cards'
  dates are FT-133.
- **Next:** FT-133 (life dates on tree cards).

## 2026-12-04 — FT-131 Locale-aware date picker and keyboard entry

Status: **Done** (story complete; awaiting the user's review) on
`claude/FT-131-date-input`. The user asked for FT-131 next (2026-12-04).

- **`:core` `format/DateEntry`** reads typed text in the person's `DateFormat` (FT-141) and
  the app's language into the stored ISO / EDTF value (FT-140), and writes a value back as
  editable text.
  - **Single dates** in the format's order: 12/03/1901, 03/12/1901, 1901-03-12, 12 Mar
    1901. Separators can be `/ . -` or spaces, and a day or month may have one digit. A
    four-digit year first is read in every format.
  - **Uncertainty** uses the words dates are shown with (`DateLabels`): "about" / "hacia",
    "before" / "antes de", "after" / "después de", "between … and …" / "entre … y …", a
    period "1880–1885" or "1880 - 1885", "from …" / "desde …", "until …" / "hasta …",
    "from … to …" / "de … a …" (new label `date_period_words`), and BC with its label.
    FT-140's written forms still read.
  - **Never a guess:** an impossible day is `IMPOSSIBLE` (13/03/1901 in month/day/year is
    never 13 March), a range whose start is after its end is `REVERSED`, anything else is
    `UNREADABLE`, and nothing missing is filled in.
  - **One spelling:** `text` uses `DateDisplay`'s words with zero-padded numbers, so the
    text shown in a field reads back to the same value, for every form in every format and
    both languages.
  - **Template regexes** are built by escaping only syntax characters: JavaScript's
    unicode-mode regexes refuse `\Q…\E` and other escaped characters.
  - `IsoDates.epochDay` / `dayAt` convert a calendar's selection.
- **`ui/DateInput`**, reusable:
  - **Field:** keyboard entry with the person's format examples as its hint ("For example
    12/03/1901, about 1890, between 1880 and 1885 or 1880–1885.", in the format and
    language).
  - **Typing:** never rewritten under the caret. A valid date is tidied into its written
    form when the field loses focus, so caret, deletion and paste are never disturbed. A
    format change redraws an untouched date, its value unchanged.
  - **Errors:** localized under the field, and announced.
  - **Calendar:** **Calendar** (its open state in its semantics) shows Material 3's
    `DatePicker` inline, not in a dialog. Its year grid gives rapid year navigation over
    1000–2100; earlier dates are typed. Each day is a button named in full.
    - A partial date opens on its month with no day chosen, so nothing is filled in.
    - Picking a day keeps the qualifier: "about Mar 1901" becomes "about 12/03/1901".
    - Ranges and periods are typed, and the calendar says so.
- **Editor:**
  - The relationship start and end dates use `DateInput`. `PartnershipFields` holds a
    `DateFieldValue` (typed text, ISO value, problem), so the state stays pure: reading
    needs the person's format and words, which the UI has.
  - `EditorAction.SetStartDate(text)` still reads FT-140's written forms for callers
    without a format.
  - An edited partnership opens with its stored values shown in the person's format.
- **Strings (EN/ES):** `date_period_words`, `date_input_hint`, `date_error_unreadable`,
  `date_error_impossible`, `date_error_reversed`, `date_calendar`, `date_calendar_open`,
  `date_calendar_closed`, `date_calendar_ranges`.
- **Tests added:**
  - `:core` `DateEntryTest` (6), on JVM, JS and Wasm:
    - the formats' orders, and the same digits read differently per format;
    - a four-digit year first read everywhere;
    - month names in English and Spanish;
    - every qualifier in both languages, mixed-precision ranges and BC;
    - impossible, reversed and unreadable input (leap days included);
    - every form in every format and language read back from its written text.
  - `RelationshipEditorTest`: the date input's report is what Save sends; an impossible
    date blocks Save; an end date doesn't count once "not ended"; an edited partnership
    keeps its stored values.
  - Rendered `ui/DateInputTest` (6):
    - "1/3/1901" read and tidied to 01/03/1901 only on leaving the field;
    - month/day/year 13/03/1901 refused in words, plus unreadable and reversed messages;
    - a format change redrawing 12/03/1901 → 03/12/1901 → 12 Mar 1901 with the value kept;
    - Spanish "hacia 1890", "de 1880 a 1885", "entre 1880 y 1885";
    - the calendar on "about Mar 1901" picking Tuesday, March 12, 1901 and keeping
      "about";
    - a range turning the calendar off.
- **Verified:** `./gradlew :core:jvmTest :core:jsTest :core:wasmJsTest :server:test
  :app:shared:jvmTest :app:shared:testAndroidHostTest :app:shared:jsBrowserTest
  :app:shared:wasmJsTest :app:shared:compileKotlinJs :app:androidApp:assembleDebug
  :app:desktopApp:compileKotlin` passed: core 131 on JVM, JS and Wasm, server 285, shared
  JVM 431, Android host 368, JS and Wasm browser 350; the JS compile, the Android debug
  build and the desktop compile.
- **Not run:** the browser walkthroughs (keyboard, paste, calendar and screen reader in both
  languages), which need the shared server and Keycloak; the iOS build (no Mac).
- **PR #54 review fixes:**
  - **Signed years:** a leading minus was taken as a separator, so `-0044/2/5` became AD
    44. A signed year is now an ISO year, written first in any format, and keeps its sign.
    A sign and an era together (`-44 BC`) or a doubled sign is unreadable, never the
    positive year.
  - **BC leap days:** a BC date was checked against its AD year before conversion, so
    `29/02/45 BC` (ISO year -44, a leap year) was refused and the round trip broke. The
    era and sign now apply to the year before the date is checked, and there is no year
    0 BC.
  - **Calendar:** an open calendar didn't follow a year typed in the field. It now moves
    to a valid typed date, selecting a day only for an exact date, and has a **Go to year**
    field (1000–2100; earlier dates are typed) for direct historical-year entry.
  - **Tests:** `DateEntryTest` (8) adds signed years with flexible separators and
    incomplete edits, and BC leap days in every format and language; `ui/DateInputTest`
    (8) adds typing 1800 while the calendar shows March 1901 (it moves to January 1800,
    and the picked day is in 1800), and Go to year 1750.
  - Re-verified: core 133 on JVM, JS and Wasm; shared JVM 433; Android host 368; JS and
    Wasm browser 350; the JS compile, the Android debug build and the desktop compile.
- **PR #54 second review fix (calendar selection):** when the field was cleared (or became
  unreadable or out of the calendar's years), the open calendar kept its old selection, so
  picking that same day changed nothing and the field stayed empty. Such a field now clears
  the calendar's selection, leaving the month shown, and a programmatic sync never counts as
  a user's pick. `ui/DateInputTest` (10) adds clear-then-reselect and unreadable-then-reselect;
  both fail without the fix. Re-verified: shared JVM 435, Android host 368, JS and Wasm
  browser 350, the JS compile.
- **Next:** FT-132 (optional birth and death dates, with this input), then FT-133.

## 2026-12-04 — FT-141 Choose a preferred date format on the account

Status: **Done** (story complete; awaiting the user's review) on
`claude/FT-141-date-format`. The user asked for FT-141 next (2026-12-04).

- **`:core`:**
  - `format/DateFormats` holds `DateFormat` (`AUTO`, `DAY_MONTH_YEAR`, `MONTH_DAY_YEAR`,
    `YEAR_MONTH_DAY`, `MONTH_NAME`) and `effective(preference, language, region)`:
    - a chosen format wins;
    - `AUTO` follows the region: month/day/year for the US and its territories and the
      Philippines; year-month-day for CN, JP, KR, KP, TW, HU, LT, MN, SE and CA; any other
      region (or an unknown one) day/month/year, the most common order;
    - with no region, Spanish is day/month/year and anything else names the month, which
      can't be misread.
  - `DateDisplay.format` takes the format: 12/03/1901, 03/12/1901, 1901-03-12 or 12 Mar 1901;
    a month alone 03/1901, 1901-03 or Mar 1901; BC with its label. The qualifiers stay
    words in every format.
  - `AccountDto.dateFormat` (default `AUTO`, so an older offline copy reads),
    `Account.dateFormat` and `UpdateDateFormatRequest`.
- **Server:**
  - **V15:** `account.date_format` (checked, default `AUTO`) and `account_audit`. The
    account's own changes can't go in the tree-scoped `audit_log`, as an account belongs
    to no tree, so this new append-only table records them.
  - **`PUT /api/v1/me/date-format`:** the caller's own account only, as the route names
    no account.
    - An unknown format is a `400`.
    - `AccountRepository.updateDateFormat` locks the row, updates it and writes the audit
      in one transaction. Setting the format it already has writes nothing.
  - **`GET /api/v1/me`:** returns the format.
- **Client:**
  - `FamilyTreeController.setDateFormat` applies the change at once (the account in state
    changes before the answer) and sends it, one change at a time. A failure brings the
    previous format back with a localized message (`AppState.dateFormatError`). A late
    answer after sign-out changes nothing.
  - `ui/Dates.kt` `LocalDateFormat` is provided at the app root from the account and the
    platform locale (`Locale.current` language and region), so every `shownDate` follows
    it without reloading.
- **Account menu (`ui/AccountPanel.kt`):**
  - The header's **Account** button (its state, open or closed, in its semantics) opens an
    in-page panel under the header. It is a panel rather than a popup, so the web's
    accessibility tree follows it.
  - The panel shows the email, then **Date format** as a radio group. Each choice shows the
    sample date 12 March 1901 written that way, and Automatic shows the format the locale
    gives.
  - A note says only the display changes; then the error, **Sign out** (here even when the
    account couldn't be loaded) and **Close**.
  - English and Spanish.
- **Entry:** keyboard entry in the format is FT-131's; the editor still reads the written
  forms of FT-140 until then.
- **Tests added:**
  - `:core`: `DateFormatsTest` (4: en-US, en-GB, es-MX, es-ES, es-US, JP, an unknown
    region; no region; a chosen format winning; strict names) and `DateDisplayTest` (each
    format's order for days, months, years, qualifiers, ranges and BC).
  - Server `AccountIdentityTest` (2):
    - read with the account, changed only on the caller's account, audited once per real
      change, back to `AUTO`;
    - unknown formats `400` with nothing written, and no token `401`.
  - `FamilyTreeControllerTest` (3): applied at once, then confirmed, one at a time, and
    nothing sent for the same value; a failed save undone with its message, then retried;
    a late answer after sign-out.
  - Rendered `ui/AccountPanelTest` (2), through the real app:
    - en-US Automatic shows 03/12/1901 on the family line, and choosing *Month by name*
      rewrites it at once to 12 Mar 1901;
    - the panel in Spanish, where Automatic means 12/03/1901 in es-ES.
- **Verified:** `./gradlew :core:jvmTest :core:jsTest :core:wasmJsTest :server:test
  :app:shared:jvmTest :app:shared:testAndroidHostTest :app:shared:wasmJsTest
  :app:shared:jsBrowserTest :app:shared:compileKotlinJs :app:androidApp:assembleDebug
  :app:desktopApp:compileKotlin` passed: core 123 on JVM, JS and Wasm, server 285, shared JVM
  417, Android host 362, JS and Wasm browser 344; the JS compile, the Android debug build
  and the desktop compile.
- **Not run:** a browser walkthrough (keyboard and screen reader in the panel, several
  browser locales), which needs the shared server and Keycloak; the iOS build (no Mac).
- **PR #53 review fixes:**
  - **Short heights:** the panel had no scrolling, so at 640×360 dp Sign out (moved here
    from the header) fell off screen. The panel now drops over the page, no taller than
    the page: its choices scroll and Sign out and Close stay at its bottom.
  - **Back and Escape:** the panel's state lived in the UI, so Escape and Back unwound the
    controller's layers under it (an editor closed, the panel stayed). It is now
    `AppState.accountPanelOpen`, the top layer of `closeTopPane` (`Layer.ACCOUNT`, with its
    browser history entry), so it closes first and nothing under it changes. Focus returns
    to **Account**.
  - **Locale:** Automatic chose the order from the region alone, so `es-US` was
    month/day/year, against CLDR's `d/M/y`. Language and region now decide together:
    year-first languages (zh, ja, ko, hu, lt, mn) and regions (CN, JP, KR, KP, TW, HU, LT,
    MN, SE, CA); month/day/year only for English and Filipino in the US, its territories
    and the Philippines; day/month/year elsewhere. This follows CLDR's short patterns,
    since common code can't read the platform's own.
  - **Tests:** `DateFormatsTest` (es-US day/month/year, fil-PH, en-CA, fr-CA, zh-US),
    `FamilyTreeControllerTest` (2: the panel as the top layer for Back over an editor, and
    browser Back closing it first), and rendered `ui/AccountPanelTest` (4: at 640×360 Sign
    out and Close displayed while the choices scroll; Escape closing the panel before the
    editor under it and returning focus to Account, then alone).
  - Re-verified: core 123 on JVM, JS and Wasm; shared JVM 421; Android host 364; JS and
    Wasm browser 346; the JS compile, the Android debug build and the desktop compile.
- **PR #53 second review fixes:**
  - **Automatic reads the platform's pattern.** The region-only rule remained for CA, JP,
    SE and so on, so `es-CA` was year-month-day, while the browser and CLDR give `12/3/1901`.
    `ui/PlatformDateOrder` (expect/actual) now reads the platform's own short date pattern
    for the full locale: `java.text` on the JVM and Android, `Intl.DateTimeFormat` on the
    web, and `NSDateFormatter` on iOS (written, not compiled here). `DateFormats.orderOfPattern`
    turns that pattern into an order, and it decides Automatic.
  - **Fallback mapping:** used only without a platform order, it no longer forces any
    region's order on every language. Year-first applies to zh, ja, ko, hu, lt, mn and sv,
    plus en-CA, fr-CA and en-SE; month/day/year to English and Filipino in the US,
    territories and PH; day/month/year to any other locale with a region (`es-CA`, `es-JP`,
    `en-LT`).
  - **Kotlin/JS bug:** Kotlin/JS reprints `js("…")` code and lost the grouping of
    `new Intl.DateTimeFormat(…).formatToParts(…)…`. The adapter now uses plain statements on
    both web targets.
  - **Stale account read:** a refresh's slow `/me`, read before a date-format change,
    arrived after the save and set the old format back. An account read begun before a
    change, or while one is saving, now keeps the format chosen since.
  - **Tests:**
    - `DateFormatsTest`: es-CA, es-JP and en-LT day/month/year; sv-SE and sv-FI;
      the platform order winning; patterns and quoted text read.
    - Common `ui/PlatformDateOrderTest` on the JVM, Android host, JS and Wasm: en-US
      month/day/year; en-GB, es-US, es-CA and es-ES day/month/year; ja-JP year-month-day.
    - `FamilyTreeControllerTest`: a slow read begun before the change doesn't undo it,
      and choosing Automatic afterwards is sent.
  - Re-verified: core 125 on JVM, JS and Wasm; shared JVM 423; Android host 366; JS and
    Wasm browser 348; the JS compile, the Android debug build and the desktop compile.
- **PR #53 third review fix (read during a save):** a `/me` begun while the date-format
  save was pending captured the already-advanced change counter, and arrived after the save
  finished, so it looked current and set the old format back. The counter now advances
  again when a change ends (saved or failed), so such a read is stale too and keeps the
  chosen format; a read begun after the save settles is taken as it is. New test in
  `FamilyTreeControllerTest` (fails without the fix: `AUTO` instead of `MONTH_NAME`).
  Re-verified: shared JVM 424, Android host 367, JS and Wasm browser 349.
- **Next:** FT-131 (date picker and keyboard entry in the chosen format).

## 2026-12-04 — FT-140 Store dates as ISO 8601 and validate them in the API

Status: **Done** (story complete; awaiting the user's review) on
`claude/FT-140-iso-dates`. The user asked for FT-140 next (2026-12-04); decisions in the
decisions table, "Dates: storage, validation and format".

- **`:core`:**
  - `format/IsoDates` parses and validates the stored forms and computes the sortable
    bounds: exact, month and year (`1901-03-12`, `1901-03`, `1901`, `-0044`), about (`1890~`,
    ±2 years as before), before `[..x]`, after `[x..]`, between `[a..b]` (one date in the
    range), and periods `a/b`, `a/..`, `../b` (something that lasted, never confused with a
    range). Each date has exactly one spelling, so a stored value is its own canonical form.
    Impossible days, reversed ranges and dates outside PostgreSQL's `date` range are invalid.
  - `format/DateText` reads the old written forms ("12 Mar 1901", "abt 1890", "bet 1880 and
    1885", English or Spanish month abbreviations, plus "from … to …") into ISO and writes
    ISO back in that form. It is used for compatibility (migration, revert snapshots) and
    as the editor's interim entry syntax until FT-131.
  - `format/DateDisplay` shows a stored date in words with `DateLabels` supplied by the
    client from its resources ("about 1890", "between 1880 and 1885", "1880–1885",
    "45 BC"); never the raw value, never an invented part.
  - `GedcomDateParser` is removed. `GedcomDate.value` and `GedcomDateDto.value` replace
    `displayText`; the DTO still reads the old name (`@JsonNames`), so audit snapshots and
    offline copies decode.
  - `ApiErrorCodes.INVALID_DATE` and `PROPOSAL_DATE_UNREADABLE`.
- **Server:**
  - `graph/DateFields` validates every date field: union start and end (create, update, the
    one-step save), event date, source date. Anything else is a `400` `INVALID_DATE` naming
    the field, before anything is written or queued. Blank is no date, as before.
  - Responses carry the ISO value and its bounds.
  - **Migration `V14__IsoDates` (Kotlin, the same `:core` conversion):**
    - stored union, event and source dates become ISO with bounds recomputed, versions
      kept; unreadable ones are cleared (user decision: test data);
    - pending proposals' date keys are converted, an unreadable one left as it was;
    - decided proposals and audit snapshots are untouched.
  - **Revert:** reads snapshot dates through `DateText`. A snapshot date it can't read makes
    the entry `UNSUPPORTED` (`ActivityRules.unreadableDate`: no *Revert*, a `409` if
    forced).
  - **Approval:** a proposal whose payload date isn't valid is a `409`
    `PROPOSAL_DATE_UNREADABLE`, and the proposal is kept unchanged.
- **Clients:**
  - Every place a date is shown goes through `ui/Dates.kt` `shownDate` (`DateDisplay` with
    EN/ES `date_*` labels): the person page's header, timeline, family list and sources,
    the family line in the editor and the family details, and proposed and referenced dates
    in the proposals panel.
  - The relationship editor shows an edited date in the written form (`DateText.entryText`)
    and sends what is typed as ISO (`DateText.toIso`).
  - A date it can't read marks its field and blocks Save (`EditorProblem.INVALID_DATE`,
    localized); the hint lists the forms, including ranges and periods.
- **Web-only bugs caught by the JS tests:** JavaScript regexes with the unicode flag refuse
  a bare `]`, and support no inline `(?i)` flag. Both are fixed: every `]` is escaped, and
  `RegexOption.IGNORE_CASE` is used instead (the latter came over from the old parser).
- **Tests added:**
  - `:core`: `IsoDatesTest` (7: every form round-trips, bounds per precision and qualifier,
    range versus period, refused forms, leap days, historical years and storage limits),
    `DateTextTest` (4: old forms converted with the same meaning, ISO passes through,
    unreadable stays null, entry text round-trips), `DateDisplayTest` (3: words in EN and
    ES, BC years, legacy and unreadable values).
  - Server, invalid dates: a route test sending five unreadable dates to all seven date
    fields (`400` `INVALID_DATE` naming the field, nothing written or audited), blank
    clearing a date, and all eleven forms accepted. The storage-limit test now uses
    `-4713-11-24` and `9999-12-31`, and refuses the day before the first.
  - Server, saved history: `IsoDatesMigrationTest` (V14 over sample rows, proposals and an
    audit snapshot); revert of a pre-ISO snapshot (converted) and of an unreadable one
    (unavailable, nothing changed); a proposal with an unreadable date refused before
    queuing, and one left unconvertible by the migration refused on approval and kept.
  - Client: `RelationshipEditorTest` (typed forms sent as ISO, unreadable forms blocking
    Save, an edited partnership prefilled in the written form and saved unchanged),
    `HttpFamilyTreeApiTest` (the new `value` and the old `displayText` both decode), and
    rendered `ui/DateDisplayRenderTest` (EN and ES words, no ISO text on screen).
- **Verified:** `./gradlew :core:jvmTest :core:jsTest :core:wasmJsTest :server:test
  :app:shared:jvmTest :app:shared:testAndroidHostTest :app:shared:wasmJsTest
  :app:shared:jsBrowserTest :app:shared:compileKotlinJs :app:androidApp:assembleDebug
  :app:desktopApp:compileKotlin` passed: core 116 on JVM, JS and Wasm (123 before, with the
  old parser's 21 tests replaced by 14), server 283, shared JVM 412, Android host 359, Wasm
  browser 341, JS browser 341; the JS compile, the Android debug build and the desktop
  compile.
- **Not run:** the migration against a real (non-test) database, and a browser walkthrough
  of the editor and person page, which needs the shared server and Keycloak. The iOS build
  (no Mac).
- **PR #52 review fixes (parser):**
  - A period end that was written but isn't a possible date (`1901-02-29/1902`) was taken
    as an open end and stored as `../1902`. Now a period end is open only when written
    `..`; anything else must be a valid date, or the whole value is invalid (`400`, and the
    old "from … to" form isn't read either).
  - Order meant both bounds in order, which refused windows that can be in order
    (`1901-03/1901`) and made V14 clear readable old dates such as "bet Mar 1901 and
    1901". Order now means the window isn't reversed: the start's earliest day is not after
    the end's latest.
  - EDTF set ranges need both ends at the same precision (set rule 7). `[1880-05..1881-02-28]`
    is now refused at the API, while periods may still mix precisions.
    `IsoDates.between` turns an old mixed-precision "between" into a conforming range with
    the same window by widening the coarser end at its own edge ("bet Mar 1901 and 1901" →
    `[1901-03..1901-12]`).
  - The range regex is renamed so it no longer shares the new function's name.
  - Tests: `IsoDatesTest` (9) adds invalid period ends on either side, mixed-precision
    ranges refused, overlapping windows in order, and the widening; `DateTextTest` adds
    mixed-precision "between" and invalid ends through "from … to" and "bet"; and
    `IsoDatesMigrationTest` adds a "bet Mar 1901 and 1901" row kept as
    `[1901-03..1901-12]` with its window.
  - Re-verified: core 118 on JVM, JS and Wasm; server 283; shared JVM 412; Android host
    359; JS and Wasm browser 341.
- **Next:** FT-141 (date-format preference), then FT-131 (picker and entry).

## 2026-12-04 — FT-130 Scroll relationship forms with fixed actions

Status: **Done** (story complete; awaiting the user's review) on
`claude/FT-130-scroll-forms`. The user asked for FT-130 next (2026-12-04).

- **The defect, reproduced:** the editor was one scrolling block, heading and Save/Cancel
  included, at the end of everything. At 1024×600 and 1280×720 (and at 200% zoom) Save
  and Cancel weren't on screen until the whole form was scrolled. The new rendered tests
  fail on the previous layout ("Save … is not displayed").
- **`ui/EditorFrame.kt` `EditorFrame`**, used by every editor view:
  - the heading (or ← Back and the search field) stays at the top, and the actions
    (Save/Cancel, *Save person*, *Keep editing*/*Discard*) at the bottom, under a divider;
  - the body between them scrolls on its own. A footer never covers a field, the summary
    or an error, and long labels wrap in the footer rather than leaving the window;
  - the frame takes only the height it needs, up to its container;
  - below a frame height of 320 dp (a short window, a large zoom) the heading scrolls with
    the questions, so the actions keep their place. At 200% of 1280×720 the app's own
    header and toolbar leave the editor about that much;
  - `VerticalScrollIndicator` (expect/actual) draws Compose's `VerticalScrollbar` on
    desktop and the web (`jvmMain`, `webMain`), and nothing on the phone apps. It is sized
    to the body, so it never stretches the frame.
- **Views:** `RelationshipEditorPane` no longer scrolls itself.
  - The form, search, new person and the discard question each fill the frame's header,
    body and footer slots.
  - One scrolling region per view: search results and the new-person form scroll in the
    same body, with no nested scroll areas.
- **Into view:**
  - Save marks a new attempt (`RevealFirstMissing`). The first question still marked
    *Required* claims it and scrolls into view (`Modifier.revealWhenMissing` on each
    `Section`), then a blocking problem or the biological-parents warning if no question
    is missing.
  - Other errors from a save (offline, changed, refused) scroll into view when they
    appear (`revealOnChange`). The "complete the marked choices" message doesn't, so it
    never scrolls past the first missing question.
  - Keyboard focus already scrolls a focused field into view inside the scrolling body.
- **Unchanged:** values (controller state) while scrolling, resizing or showing errors;
  Save disabled while saving; validation and proposals.
- **Phone sheet:** unchanged. The pane still fills the sheet so its half and full heights
  measure as before (letting it wrap broke the sheet's anchors), and the footer is
  reachable at full height. All of `ui/EditorSheetTest` passes unchanged.
- **Tests added:** rendered `jvmTest` `ui/EditorFrameTest` (3), through the real tree screen:
  - at 1024×600 the add-child form's Save and Cancel are displayed, and Save brings the
    first *Required* question into view between the heading and the unmoved actions;
  - at 1280×720 an ended partnership's last choice scrolls clear above the actions;
  - at 640×360 dp (1280×720 at 200%) in Spanish, *Guardar*/*Cancelar* are displayed, and
    the first *Obligatorio* comes into view after Save.

  All three fail with the previous editor layout. The 200% case also fails without the
  short-frame rule.
- **Verified:** `./gradlew :app:shared:jvmTest :app:shared:testAndroidHostTest
  :app:shared:wasmJsTest :app:shared:jsBrowserTest :app:shared:compileKotlinJs
  :app:androidApp:assembleDebug :app:desktopApp:compileKotlin` passed: shared JVM 405 (402
  before), Android host 356, Wasm browser 338, JS browser 338; the JS compile, the Android
  debug build and the desktop compile.
- **Not run:**
  - The story's browser walkthroughs (1280×720, 1024×600, 200% zoom, phone-width web with
    the keyboard open, both languages) need the server and Keycloak, which are shared with
    another project here; the rendered tests cover the same sizes.
  - The iOS build (no Mac).
- **PR #50 review fixes (reveals at 200%):**
  - *Save person* without a name scrolled to the error after all the fields, and pressing
    it again triggered nothing new. It now asks for a reveal like Save, and the *Given
    names* field is the one revealed, on every attempt. The trailing error scrolls into
    view only for failures with no particular field.
  - A missing question revealed its whole group, which can be taller than a short frame,
    so its *Required* marker could stay out of view. The reveal now targets the legend and
    the marker only.
  - `ui/EditorFrameTest` (5) adds, at 640×360 dp: Save pressed again after scrolling
    below the first missing question shows its marker; *Save person* without a name shows
    *Given names*, twice from the bottom of the form. Both fail without the fix.
    Re-verified: shared JVM 407, Android host 356, Wasm browser 338, JS browser 338, the
    JS compile and the Android debug build.
- **Next:** FT-131 → FT-132 → FT-133, or FT-118 and FT-121 from the scheduled board.

## 2026-12-04 — FT-134 Recover from web failures without exposing internals

Status: **Done** (story complete; awaiting the user's review) on
`claude/FT-134-failure-recovery`. The user asked for FT-134 next (2026-12-04).

- **Root cause found in code (the reported person-page failure).** Ktor 3.6's JS and Wasm
  engines report a refused `fetch` ("Failed to fetch") as `kotlin.Error("Fail to fetch", …)`
  or `JsError`, both `Throwable`s and not `Exception`s (checked in the engines' sources,
  `compatibility/Utils.kt` and `browser/BrowserFetch.kt`). Every transport catch in the
  client caught only `Exception`, so on the web a network failure escaped them. It ended as
  an uncaught coroutine failure, which the browser and the development server overlay show
  with the Ktor and coroutine stack trace. The operation never finished: a photo stayed
  "loading", and a page or a save could stay waiting.
  - **Why only some people, every time:** only a person with a profile photo makes the
    direct request to photo storage (the presigned `GET`, `HttpMediaTransfer.download`).
    The local store is opt-in (`docker compose --profile media up -d s3`), and its browser
    CORS rules are added only when the server creates the bucket
    (`MEDIA_S3_CREATE_BUCKET`, `MEDIA_S3_CORS_ORIGINS`). A store that isn't running, or
    doesn't name the page's origin, fails that one request for exactly the people with a
    photo, on every opening; retrying can't help. People without a photo never make it.
  - **Confirmed by the user (2026-12-04):** the person whose page fails has a profile
    photo. The cause is established from the code and the engine sources and reproduced
    with synthetic fixtures (a person with a photo whose store refuses the fetch, and a
    control without one). It hasn't been run against the user's own data or stack: why
    their store refused the fetch (not running, or no CORS rule for the page's origin) is
    still to be seen there. The same escape applied to every API and Keycloak request
    whenever the network failed, so any such failure would also have shown this trace.
- **Fixed at the transport:** `HttpFamilyTreeApi` (request, response decoding, error
  code), `HttpMediaTransfer` (upload, download, body), `SessionManager.requestTokens`
  (request, body) and the web app's `config.json` load now catch `Throwable` after
  rethrowing cancellation. A refused fetch becomes `ApiFailure.UNAVAILABLE` with no cause
  kept (it may quote signed URLs), honouring the API's contract that only `ApiException`
  comes out. The person page then shows "The photo couldn't be loaded." with
  **Try again** under the avatar, and the rest of the page loads.
- **At the owning operation:** the controller's `load` maps anything outside the contract
  to that read's own `Loadable.Failed(SERVER)`, with its section's Try again, never a crash.
  Cancellation still propagates.
- **Last resort:** the session's coroutines carry a `CoroutineExceptionHandler`. A failure
  no operation handled sets `AppState.unexpectedFailure`, and `FamilyTreeApp` shows the
  standard localized banner "Something went wrong. Try again in a moment." with
  **Try again** (`recoverFromUnexpectedFailure`: what is shown is read again) and
  **Dismiss**. Nothing of the failure is kept, logged or shown, following the client's
  rule that causes may quote URLs, tokens or personal data. It goes with the session.
- **Page failures:** `FailurePane` (the standard page: localized message, never the error's
  text) now announces itself and offers a way back. A person page goes back to its tree
  (or, when the tree itself failed, to the tree list); a tree goes back to the tree list.
  *Try again* restores the page without a tab reload, as before. A missing or forbidden
  record offers only the way back.
- **Writes and other surfaces, checked:**
  - Writes keep their inline, localized errors and drafts (relationship editor, removal,
    photo upload, add person, merge, proposals, activity). Retry stays the user's: request
    IDs keep relationship creates retry-safe, and nothing replays a save by itself.
  - Session expiry and the mobile offline cache are unchanged; their failures were
    already `ApiException`s. A refused Keycloak refresh is now "unavailable" and keeps
    the session, as a `503` did.
  - Production builds have no development overlay, and with these catches nothing
    reaches the browser's uncaught-error path.
- **Strings (EN/ES):** `back_to_trees`, `error_unexpected`.
- **Tests added:**
  - `client/HttpFamilyTreeApiTest` (2) and `auth/SessionManagerTest` (1): an engine
    throwing `kotlin.Error("Fail to fetch …")` is `UNAVAILABLE` for the API and photo
    storage (no cause, no URL or engine text), and a refused Keycloak refresh keeps the
    session. All three fail without the fix.
  - `FamilyTreeControllerTest` (4): a person with an unreachable photo and a control
    person open reliably three times each, and Try again fetches the photo once storage
    is back; a read failing outside the contract is that section's `SERVER` failure and
    Try again reads it again; a failure no operation handles shows the standard message,
    which Try again clears while reading again; the message goes with the session.
  - Rendered `jvmTest` `ui/FailureRecoveryTest` (2): Try again and the way back,
    announced, with no engine text, URL or exception on the page; a missing record offers
    only the way back.
- **Verified:** `./gradlew :core:jvmTest :app:shared:jvmTest :app:shared:testAndroidHostTest
  :app:shared:wasmJsTest :app:shared:jsBrowserTest :app:shared:compileKotlinJs
  :app:androidApp:assembleDebug :app:desktopApp:compileKotlin` passed: core 123, shared JVM
  401 (392 before), Android host 355, Wasm browser 337, JS browser 337; the JS compile, the
  Android debug build and the desktop compile.
- **Not run:**
  - The browser checks against a production build with the server unreachable and then
    restored, and the user's two example people. They need the server, Keycloak and photo
    storage, and this machine's Postgres and Keycloak are shared with another project.
  - Recommended check: open the failing person with photo storage stopped (*The photo
    couldn't be loaded.*, no trace), then started with `MEDIA_S3_CORS_ORIGINS` naming the
    page's origin (the photo loads after Try again).
- **PR #49 review fix (writes stay usable):** the last resort cleared its banner on
  *Try again* but left the failed write's busy state set. For example, a removal stayed
  "Removing…" with no way to keep or retry it. Every write in the controller now handles
  any non-cancellation failure itself (`asApiFailure`: an API error as it is, anything else
  `SERVER`). The operation clears its busy flag and shows its localized inline error,
  keeping its draft and request ID, and nothing is resent until the user chooses to; the
  last resort is left for failures outside every operation. Tests: the removal scenario
  now asserts the confirmation is usable after the failure (Keep it closes it, Remove
  again succeeds, one send each); a relationship save failing outside the contract keeps
  the draft and reuses its request ID on the user's second Save; the last resort is
  driven through its handler, cleared by Try again (reading again) and by sign-out. Both
  write tests fail without the fix. Re-verified: shared JVM 402, Android host 356, Wasm
  browser 338, JS browser 338, the JS compile and the Android debug build.
- **Next:** FT-130, then FT-131 → FT-133, or FT-118 and FT-121 from the scheduled board.

## 2026-12-04 — FT-129 Collapse and resume the web tree sidebar

Status: **Done** (story complete; awaiting the user's review) on
`claude/FT-129-collapse-sidebar`. The user asked for FT-129 to be implemented next
(2026-12-04), ahead of the suggested E9 sequence; the E9 and E10 drafts are committed
on the same branch, unchanged, as their own commit.

- **State** (`TreeScreen.sidebarCollapsed`; `FamilyTreeController.hideSidebar` /
  `showSidebar`): the flag belongs to the tree screen, so it survives a view change and a
  visit to a person page and back, and goes with another tree, the screen and the session.
  Hiding never saves or discards. The draft, its errors and its step are already controller
  state (`AppState.editor`), so showing the panel brings back exactly what was there.
- **Protections kept:**
  - Back and Escape unwind as before (`closeTopPane`). When the draft stays open after the
    step (a nested view back to the form, or the discard question), the panel is shown
    again, so the question is never answered unseen. An unchanged draft just closes and the
    panel stays hidden.
  - Browser Back follows the same order, and a hidden changed draft keeps the leave prompt.
    A hidden panel is not a layer, so it adds no history entry and isn't something Back
    closes.
  - Leaving the tree and signing out drop a hidden draft as before.
- **One flow at a time:** asking for another flow while a draft is hidden
  (`openRelationshipEditor`, and so a drop or a shortcut) never replaces it. It shows the
  hidden draft (*Resume editing*), where Cancel offers the usual discard question. A flow
  started with the panel hidden and no draft shows the panel, since the editor lives there.
  A person picked on the tree returns to a visible form.
- **UI** (`ui/SidePanel.kt`):
  - `SidePanelLayout` puts **Hide panel ›** at the top of the panel. Hidden, the panel
    becomes a narrow rail with a **‹** button labelled *Show panel*, and the canvas takes
    the width with its zoom and scrolling unchanged (nothing refits).
  - `ResumeEditingBanner` shows above the tree while a draft is hidden ("Your relationship
    draft is hidden. Nothing was saved or discarded." with **Resume editing**).
  - Only the user's own toggles move the focus: to *Show panel* after hiding, to
    *Hide panel* after showing or resuming. They also announce "Side panel hidden" /
    "Side panel shown" through `LocalAnnouncer`, and both buttons carry the state in
    their semantics.
  - The panel opening for a flow, or after Back, leaves the focus where FT-116 puts it.
  - Phones have no side panel: the sheets are unchanged and ignore the flag.
- **Strings (EN/ES):** `sidebar_hide`, `sidebar_show`, `sidebar_hidden`, `sidebar_shown`,
  `resume_editing`, `resume_editing_hint`.
- **Tests added:**
  - `FamilyTreeControllerTest` (9): hiding keeps the selection and a changed draft's
    values, errors and step; another flow shows a hidden draft and doesn't replace it; a
    flow started while hidden shows the panel; Back with a hidden changed draft shows the
    discard question; Back with an unchanged one closes it and the panel stays hidden; a
    pick on the tree returns to a visible form; browser Back and the leave prompt with a
    hidden draft; leaving the tree and signing out drop it; the flag survives a view
    change and is not a Back layer.
  - Rendered `jvmTest` `ui/SidePanelTest` (3): focus moves and announcements on hide and
    show; no focus move or announcement for a change the user didn't make; *Resume
    editing*.
  - `ui/WideSidePanelTest` (2): through the real tree screen at 1280 dp, a hidden draft
    resumed unchanged, and the selected-person panel hidden and shown with its selection.
- **Verified:** `./gradlew :core:jvmTest :app:shared:jvmTest :app:shared:testAndroidHostTest
  :app:shared:wasmJsTest :app:shared:compileKotlinJs :app:androidApp:assembleDebug
  :app:desktopApp:compileKotlin` passed: core 123, shared JVM 388 (374 before), Android host
  348, Wasm browser 330; the JS compile, the Android debug build and the desktop compile.
  **Not run:** the story's browser walkthrough (keyboard, pointer, tree navigation, resize,
  hidden drafts, screen reader), which needs the server and Keycloak; this machine's
  Postgres and Keycloak are shared with another project.
- **PR #48 review fix (viewport):** keeping the same `TreeViewport` wasn't enough. A scroll
  state clamps its offset when the canvas grows, so after scrolling near the right edge,
  hiding and showing the panel returned to another part of the tree (5567 → 5195 in the
  test). `ScrollState.holdOffsetAcrossResizes` (`ui/TreeCanvas.kt`, both axes, restarted on
  zoom) remembers the offset the user chose, ignores a clamp to the end of a smaller range,
  and scrolls back to it as far as the new range allows whenever the range changes. Rendered
  `jvmTest` `ui/SidePanelViewportTest` (2) uses the real `TreeCanvas` in `SidePanelLayout`:
  an offset near the right edge comes back after hide and show (fails without the fix), and
  a scroll made while hidden is kept. Re-verified: shared JVM 390, Android host 348, Wasm
  browser 330, the JS compile and the Android debug build.
- **PR #48 second review fix (viewport kept off screen):** the chosen offset lived in the
  canvas's collector, so it was lost when the canvas left the screen while clamped
  (Activity, Proposals, a merge or the add-person form replace it). It now lives in the
  screen's `TreeViewport` (`wantedOffset`, with the zoom it belongs to). After a new zoom,
  the offset shown, after the zoom's own re-measure, is the choice until the user scrolls;
  the previous commit restored an offset from before the zoom. `ui/SidePanelViewportTest`
  (4) adds the canvas leaving and returning while the panel is hidden (5567 → 5195 before
  the fix), and an offset from another zoom not being restored (also failing before).
  Re-verified: shared JVM 392, Android host 348, Wasm browser 330, the JS compile and the
  Android debug build.
- **Next:** the remaining E9 stories (suggested FT-134, FT-130, then FT-131 → FT-133), or
  FT-118 and FT-121 from the scheduled board.

## 2026-12-03 — FT-117 Android: tap-to-connect and Back navigation

Status: **Done** (story complete; awaiting the user's review) on
`claude/FT-117-android-tap-back`.

- **Decided by the user (2026-12-03):** on phone widths the relationship editor is a bottom
  sheet over the tree (design doc §5), not a full-screen pane. It is shared code, so iPhone
  (FT-118) and phone-width web get it too.
- **Phone sheet** (`ui/RelationshipEditorView.kt` `RelationshipEditorSheet`, used by
  `TreeScreenView` and `PersonPage` below 600 dp): opens half way with the tree and the
  draft's dashed preview visible above, expands to full height for search and a new person,
  pads for the keyboard. Back, a swipe down and the scrim go through `closeTopPane` (§6): a
  nested view returns to the form, an unchanged draft closes, and a changed one brings the
  sheet back with the discard question; *Keep editing* returns the whole draft. While
  picking on the tree it gives way to the banner. Wider windows keep the side panel (tree)
  and the pane over the page (person page).
- **Source identified:** the pick-on-tree banner names whose relationship it is ("Connecting
  Sofía: tap a person on the tree to choose them."; "Choosing Sofía's other parent: …"),
  with **Cancel** on it. Strings `editor_pick_banner_for`, `editor_pick_banner_other_parent`
  (EN/ES) replace `editor_pick_banner`.
- **Predictive Back** (`FamilyTreeController.hasOpenLayer`, `AndroidBridge.canGoBack`,
  `FamilyTreeAndroid.backAvailable`, `MainActivity`): the target SDK is 37, so predictive Back
  is on, but the activity's Back callback was always enabled and the system never showed
  back-to-home. It is now enabled only while something is open or an earlier route exists
  (collected while the activity is started); otherwise Android's own Back leaves the app.
- **Touch targets:** the connection handle (wider layouts, so tablets) has a 48 dp touch area
  around a 28 dp circle; drags start only there, so one-finger scrolling and pinch zoom never
  connect anyone.
- **Already in place, checked:** the tap path (person → *Add relationship* → tap or search →
  Save) with 24 dp+ targets and no long press; the draft in the ViewModel's controller
  survives rotation and resizing, and `saving` keeps a save in flight from being sent twice;
  a recreated process starts without the draft; sign-out and leaving the tree drop it;
  offline, Save fails with the editor's offline message and keeps the draft (FT-022's
  read-only rule: writes go only to the server); TalkBack reads FT-115's named targets, the
  editor's direction question, and its live-region problems and results.
- **Tests added:** rendered `jvmTest` `ui/EditorSheetTest` (4: the sheet over the tree, an
  unchanged draft closes on a swipe, a changed one asks and *Keep editing* keeps everything,
  the banner names the source and Cancel returns to the sheet) on a new `ui/AppHarness` (the
  real controller with a minimal session and a reflection fake of the API); a controller test
  for `hasOpenLayer`.
- **Verified:** `./gradlew :core:jvmTest :app:shared:jvmTest :app:shared:testAndroidHostTest
  :app:shared:wasmJsTest :app:shared:compileKotlinJs :app:androidApp:assembleDebug
  :app:desktopApp:compileKotlin` passed: core 123, shared JVM 371 (366 before), Android host
  339, Wasm browser 321; the JS compile, the Android debug build and the desktop
  compile. **Not run:** emulator or device walkthroughs (TalkBack, Back and predictive Back,
  rotation, keyboard, tablet resize, failed requests, process death while editing or saving).
  They need the server and Keycloak running; AVDs exist here (Pixel 9 Pro XL).
- **PR #46 review fixes (sheet):** Material3's own sheet Back only collapsed an expanded
  sheet (`settleToDismiss` → `partialExpand`, without `onDismissRequest`), so Back from search
  or the new-person form, or an expanded changed form, didn't unwind the editor. The sheet's
  Back handling is now off (`shouldDismissOnBackPress = false`) and a common `BackHandler`
  inside it calls `closeTopPane` (new catalog entry `compose-uiBackhandler`). A sheet created
  with the draft already in search or a new person (after a rotation) ended half way, as the
  sheet's own first show won over `expand()`; full height now waits for that show to settle.
  Tests in `ui/EditorSheetTest` (7): Back from an expanded search and an expanded changed form
  (both fail without the fix), and a draft already in a new person opening full height; Back
  is sent through the navigation-event dispatcher as a platform does (test-only catalog entry
  `navigationevent-compose`). Re-verified: shared JVM 374, Android host 339, Wasm browser 321,
  the JS compile and the Android debug build.
- **Next:** FT-118 (iOS), then FT-121.

## 2026-12-03 — FT-116 Web: pointer, keyboard, touch, and browser navigation

Status: **Done** (story complete; awaiting the user's review) on
`claude/FT-116-web-navigation`.

- **Decided by the user (2026-12-03):**
  - The web editor stays in the side panel's place on wider windows (FT-115), not an
    anchored popover: it never clips and keeps the draft preview visible. Design doc §5
    updated.
  - Browser Back follows §6 in full, deselecting too: one marked history entry while
    anything is open or selected.
  - A changed draft makes the browser ask before a reload or tab close.
- **Connection handle** (`ui/TreeCanvas.kt` `ConnectHandles`, wired by `TreeScreenView`
  on wider layouts for editors while no flow is open): a round **+** on the top-right corner
  of the selected, hovered or focused card (none on private placeholders), a named button
  after its card in the tab order. Pressing it opens *Connect to…*; dragging draws a dashed
  line, outlines the person or family under the pointer, shows a drop hint, and on release
  calls FT-115's `drop` through the hit index (overlaps ask "Which one?"; the source itself
  does nothing). Phones keep the tap path; scrolling, zoom and selection are unchanged.
- **Browser Back / Forward** (`FamilyTreeController.topLayer`, `syncHistory`,
  `onLocationChanged`; `Route.withOpenMarker`; `BrowserBridge.unwindsWithHistory` /
  `historyBack`): `closeTopPane` now reads one layer order shared with the history sync.
  On the web, while that order has something open, the current entry is a marked copy of
  the route (`…?open=1`) on top of the plain one: Back removes it and closes one step (the
  discard question and Back-keeps-editing included), and an entry is added again while
  something remains; closing on screen removes it (`history.back()`), so Back never needs
  an extra press; Forward to a left entry and a reload of a marked address only unmark it,
  so nothing reopens and no save is replayed. The apps' Back is unchanged.
- **Escape** (`escapeCloses` at the app root) unwinds like Back and never leaves the screen.
- **Leave prompt** (`BrowserBridge.setLeaveWarning`, one `beforeunload` listener): on while
  the draft has changes; cleared before signing out.
- **Focus return** (`TreeViewport.returnFocusTo`): when the editor or drop menu closes, the
  card the flow started from takes the keyboard focus.
- **Screen readers on the web:** Compose 1.12's DOM mirror carries names, roles and click
  actions but not live regions, so every live-region text (notices, editor problems and
  errors, the pick-on-tree prompt, the drop menu, removal messages) also goes through
  `Modifier.announced` / `LocalAnnouncer` to `BrowserBridge.announce`, a hidden polite
  `aria-live` element on the web (a no-op on the apps, whose live regions work).
- **Layout:** the editor and family details scroll, and the app root already pads for the
  on-screen keyboard (`safeDrawing`); popups are Compose's own, kept in the window.
- **Strings (EN/ES):** `connect_handle_label`, `connect_drag_hint`.
- **Tests added:** 8 controller tests with a browser history in `FakeBridge` (Back
  deselects before leaving; the discard question and Back keeps editing, Forward replays
  nothing, no save; closing on screen removes the entry; Forward to a left entry; a reloaded
  marked address; leaving for a person page and back; sign-out clears the leave prompt; the
  apps add no entries); `RouteTest` marker; rendered `jvmTest` `ui/ConnectHandleTest` (10:
  selected handle opens *Connect to…*, hover shows it, none for viewers or placeholders,
  drags to a person, a family and empty canvas, back on the source, the drop hint, focus
  return) and an announcer check in `ui/PersonPageFamilyTest`.
- **Verified:** `./gradlew :core:jvmTest :app:shared:jvmTest :app:shared:testAndroidHostTest
  :app:shared:wasmJsTest :app:shared:compileKotlinJs :app:androidApp:assembleDebug
  :app:desktopApp:compileKotlin` passed: core 123, shared JVM 363 (343 before), Android
  host 337, Wasm browser 319; the JS compile, the Android debug build and the desktop
  compile. No server change, so `:server:test` wasn't rerun. **Not run:** the browser
  end-to-end walkthrough (mouse, keyboard, narrow touch simulation, a real screen reader,
  Back/Forward in Chrome, Firefox and Safari) against a running stack, and the iOS build.
- **PR #45 review fixes:** Escape reaches the app even after a mouse click opened a flow
  and removed the control clicked (the handle), as a click moves no focus on the web:
  `EscapeRoot` keeps the keyboard focus on the app root whenever nothing inside holds it
  (web only; focused controls, fields and menus still get keys first). Focus returns to
  the card that started the flow, recorded as `RelationshipDraft.origin` (the person dropped
  on a family is the child, not the draft's first partner; role swaps keep it), not
  `first`. Tests: `ui/EscapeRootTest` (with the failing case as a control) and an origin
  test in `RelationshipEditorTest`. Re-verified: shared JVM 366, Android host 338, Wasm
  browser 320, the JS compile and the Android debug build.
- **Known limits:** the drag works with a mouse or a finger on the handle, but phone widths
  show no handles by design; live regions on the web rely on the hidden announcer, since
  the Compose DOM mirror doesn't carry them; the leave prompt's text is the browser's own.
- **Next:** FT-117 (Android), FT-118 (iOS), then FT-121.

## 2026-12-03 — FT-120 Inspect, edit and remove existing relationships

Status: **Done** (story complete; awaiting the user's review) on
`claude/FT-120-relationship-details`.

- **Decided by the user (2026-12-03):**
  - Partners stay fixed in Milestone A: *Edit partnership* changes type, dates and ending
    only; there is no partner replacement or reparenting, so no child is ever moved to
    another adult. A wrong partner is corrected by removing the children from the family,
    removing the partnership and creating the right one.
  - The server's "still referenced" `409` on a delete now carries
    `ApiErrorCodes.RECORD_REFERENCED`, so clients tell it from a stale version.
- **Server** (`errors/ApiErrors.kt` `referenced()`, used by every delete's reference check
  and by `RecordDeletion.guarded`): the code above; no other server change. The delete
  routes, their proposals (`DELETE_UNION`, `DELETE_CHILD`), audit and FT-016 revert were
  already there (FT-001, FT-014, FT-016).
- **Family details** (`state/FamilyDetails.kt`, `ui/FamilyDetailsPane.kt`; contract §4):
  selecting a couple's dot, a family line or a child's line now opens the family's details
  in the side panel's place (a sheet on a phone): partners, type, dates and ending as the
  server sends them, the children with each one's relation written out (the selected
  child's line marked in words), and for editors **Edit partnership**, **Add a child**,
  **Remove partnership** and per child **Change** and **Remove from family**, which open
  FT-114's edits or a removal. Actions touching a person hidden from the viewer aren't
  offered (an edit could overwrite dates the viewer can't see); viewers see the same facts
  read-only. Without a line: a *Families* list in the selected-person panel and the person
  page's family card, each with **Details** (named for screen readers); on a person page the
  details open over the page.
- **Removals** (`FamilyTreeController.askRemoval` / `confirmRemoval` / `cancelRemoval`,
  `AppState.removal`; API `deleteUnion` / `deleteChild`): an inline confirmation names the
  connection ("Remove Sofía from Ana and Luis's family? Sofía stays in the tree; only this
  link is removed."), sent at the version read. A partnership with children opens refused,
  naming them, and sends nothing; a `RECORD_REFERENCED` answer says events or sources still
  refer to it; another `409` reads the tree again. Offline keeps the confirmation and changes
  nothing (*Remove* tries again). Queued: "Submitted for approval. Nothing changes on the
  tree until…", nothing redrawn. Applied: "Removed. Everyone involved stays in the tree.";
  a removed child leaves the family's details open, a removed partnership closes them. Back
  closes the confirmation, then the details, then the person (§6); losing edit access, a
  route change or the editor opening closes a confirmation; nothing is sent on Back.
- **Existing connections:** the editor's existing-partnership note and its duplicate-child
  refusal offer *View relationship*, which leaves the (unsaved) draft for that family's
  details; a repeated partnership still saves as a new family on an explicit Save.
- **Tests added:** server: `VersionedDeleteTest` asserts the code on every referenced `409`
  and none on stale ones; `ChangeProposalTest` queues an out-of-branch child-link and family
  removal (`202`, nothing deleted; an approved unlink keeps all three people) and checks the
  owner's live refusal code; `ActivityTest` reverts a child-link removal. Shared:
  `FamilyDetailsTest` (details, repeated and one-parent families, hidden children, removal
  starts, error mapping); 13 controller tests (details from a line and a list, removal
  applied / queued / offline / referenced / stale, refused partnership, Back order, viewers
  and lost access, editing from the details, *View relationship*, the person page, leaving
  the screen); rendered `jvmTest` `ui/FamilyDetailsPaneTest` (editor and viewer actions, the
  hidden child, the confirmation text, the refusal naming children).
- **Verified:** `./gradlew :core:jvmTest :app:shared:jvmTest :app:shared:testAndroidHostTest
  :app:shared:wasmJsTest :app:shared:compileKotlinJs :app:androidApp:assembleDebug
  :app:desktopApp:compileKotlin` passed: core 123, shared JVM 339 (316 before), Android host
  328, Wasm browser 310; the JS compile, the Android debug build and the desktop compile.
  `:server:test` passed: 278 tests, none skipped (Docker, Testcontainers). Not run: the iOS build (no Mac) or a manual check in the running apps.
- **PR #44 review fixes (person page):** the page's notice now shows above the family
  details (`FamilyDetailsOverPage`), so a queued removal, a removed child and an edit
  returning to the details are announced instead of hidden behind them; the family card
  lists the person's *Families* even with no relatives to link, so a one-parent family left
  without children can still be opened and removed, and "No family links recorded yet." shows
  only when there is no family at all. Rendered `jvmTest` `ui/PersonPageFamilyTest` (4) covers
  both. Re-verified: shared JVM 343, Android host 328, Wasm browser 310, the JS compile.
- **Next:** FT-116, FT-117 and FT-118 (each exercises FT-120), then FT-121.

## 2026-12-03 — FT-115 Family connectors, relationship selection and draft previews

Status: **Done** (story complete; awaiting the user's review) on
`claude/FT-115-family-connectors`.

- **Decided by the user (2026-12-03):**
  - Selecting a couple's dot or a family line only highlights it (and names it for screen
    readers); the panel is unchanged until FT-120's family details.
  - FT-115 builds the drop logic only: hit testing and the controller's drop entry
    point, tested without UI. The visible handle and the drag gesture are FT-116–FT-118.
  - A drop on empty canvas opens the editor at its existing *New person* view (same
    duplicate check), then shows both people.
  - After a save the zoom and scroll stay, the new family is selected, and the tree
    scrolls only if that family is off screen.
- **Families as drawn** (`tree/TreeLayoutEngine.kt`): `TreeLayout.families` gives each
  family (`PlacedFamily`) its union ID, partners, the couple's dot (the middle of the
  partner line, or below a single parent's card), its own lines, and one
  `PlacedChildLink` per child with that child's relation. The drawn segments are
  unchanged, so the picture is the same; links skipped for loops have no target.
- **Hit testing** (`tree/TreeHitTest.kt`, `TreeHitIndex`): in layout units, so it works
  after zoom and scrolling. Dots and lines are hit within 12 dp on screen at any zoom
  (24 dp targets); cards inside their bounds; a card wins over a dot, a dot over a
  child's line, a child's line over the family's other lines; overlapping targets of
  the winning kind are all returned (`CanvasHit.Ambiguous`) and the canvas asks "Which
  one did you mean?". A grid index keeps each query to one cell.
- **Canvas** (`ui/TreeCanvas.kt`): each couple's dot and each child's line is a focusable
  target named for screen readers ("Family of Ana and Luis: Marriage · 1998–2012",
  "Sofía: Adopted, family of Ana and Luis": each child's line names its own relation, so
  nothing implies one type for both parents). These targets answer only the keyboard
  (Enter, Space, with a focus ring) and screen readers; every tap a card doesn't take,
  on a dot or a line too, goes through the hit index, so a repeated partnership's dots
  or a child's overlapping lines always ask "Which one?" (review fix). The
  selected family or child's line is drawn thicker with a ring on the dot (not colour
  alone). Zoom and scroll live in `TreeViewport`, kept per tree screen, so they survive
  the editor pane and the reload after a save; a newly selected family is scrolled into
  view only when hidden, on both axes at once, after the canvas has a size (review fix: the
  first version cancelled its own scrolling).
- **Draft preview** (`tree/DraftShapes.kt`, `RelationshipEditor.draftShape`): once both
  people are known and nothing blocks Save, the draft is drawn dashed with a "Draft" tag:
  between two people, from an existing family's dot to the child, or between the parents
  of a new family and down to the child. Edits and refused drafts draw nothing; queued
  and rejected saves are never drawn, and a refresh shows only what the server has.
  Someone not in the current view isn't drawn; the editor says "Not in this view: …" and
  the view doesn't change. On wide screens the editor now takes the side panel's place
  so the tree and the preview stay visible; on phones it is still a full pane.
- **Selection and drops** (`FamilyTreeController`): `selectFamily` (highlight only; the
  selected person stays; Back clears the family before the person), `drop(source,
  target)`: on a person, *Connect to…* with both; on a family's dot or line, *Add a child
  to the family of …* with the dropped person as the child (`EditorStart.AddChildTo`,
  family and other parent preselected; still to choose when they are a partner of it);
  on empty canvas, the *New person as [name]'s partner / child / parent* choices
  (`TreeScreen.dropMenu`, closed by Back first), then `EditorStart.NewPersonAs`. While
  picking the other parent on the tree, tapping a family of the parent fills the other
  parent and the family. An applied save selects its family; a queued one selects
  nothing. Discarding a draft that created a person says that person stays in the tree.
- **Tests added:** `FamilyTargetsTest` (family records, one-parent and repeated families,
  a child in two families, loops, hit testing at 50 %, 100 % and 150 %, priorities,
  overlaps, a 1,000-person tree, draft drawings and people outside the view);
  `RelationshipEditorTest` (the family start, the new-person start, draft shapes);
  controller tests for each drop, the drop menu and Back, family highlighting, picking a
  family for the other parent, the saved family selected and a queued save not drawn.
  After review, the first rendered tests (`jvmTest` `ui/TreeCanvasTest`, Compose UI test on
  the desktop JVM; `compose-uiTest` in the catalog): a tap on a repeated partnership's dot
  and on a child's overlapping lines asks "Which one?" and chooses nothing, the screen
  reader's click picks the focused family, and an off-screen family is scrolled into view
  on both axes. Three of the four fail on the first version's canvas.
- **Verified:** `./gradlew :core:jvmTest :app:shared:jvmTest :app:shared:testAndroidHostTest
  :app:shared:wasmJsTest :app:shared:compileKotlinJs :app:androidApp:assembleDebug
  :app:desktopApp:compileKotlin` passed: core 123, shared JVM 316 (312 before the review
  fixes), Android host 309, Wasm browser 291; the JS compile, the Android debug build and the desktop compile. Not run: the
  iOS build (no Mac) or a manual check in the running apps; pointer and touch checks are
  FT-116–FT-118's, as the story says.
- **Next:** FT-120, inspect, edit and remove existing relationships.

## 2026-12-03 — FT-123 Brand the hosted Keycloak sign-in pages

Status: **Done** (reviewed; user authorized merge after test isolation) on
`codex/FT-123-keycloak-login-theme`.

- Added `ops/keycloak/themes/family-tree`: the app's green-and-cream palette, a local
  family-tree mark/favicon, responsive form styling, visible keyboard focus and
  English/Spanish headings and footer. System fonts and local assets only.
- Inherits `keycloak.v2` forms and authentication scripts; only the supported footer
  extension is templated. Keycloak retains password visibility, credential validation,
  MFA and recovery flows when enabled by the realm. No authentication policy changes.
- Docker Compose mounts the theme read-only. A fresh realm import selects it and
  enables English/Spanish (English default). Existing realms need installation and
  theme/localization selection; README documents setup, editing, caching and rollback
  without replacing existing users or realm data.
- Platform behavior: the same hosted theme appears on web, Android Custom Tabs and
  the iOS authentication sheet. Mobile browser controls and the native welcome screen
  are unchanged; no client rebuild is needed to change the hosted theme.
- Verification: the live, opt-in `KeycloakBrowserTokenTest` installs the theme in a
  disposable Keycloak 26.0, checks both languages and theme assets, invalid-password
  feedback, and the existing PKCE token/API audience regression cases. Browser review
  covers English/Spanish, a 360 px phone viewport and the password visibility toggle;
  the theme also renders on a separate disposable Keycloak 26.7.1. The existing
  Keycloak belonging to another project was not modified. No schema change.
- **Documentation review (2026-12-03, PR #42):** expanded FT-123 below into a full
  user story with acceptance criteria and evidence. FT-124 (existing-realm rollout),
  FT-125 (Android validation) and FT-126 (iOS validation) are separate draft stories
  for review, not completed deployment/device work. README and architecture link to
  these boundaries; a browser viewport check is not an Android or iOS device test.
  Documentation-only follow-up: verified unique story IDs, status-board totals and
  all seven new story links; `git diff --check` passed. Application code is unchanged.
- **Review follow-up (2026-12-03, PR #42):** the user authorized the proposed review
  solutions. Pinned light status/neutral colors and alert/control states even when
  Keycloak applies its OS-driven dark class. The inherited templates/scripts remain.
  Added an opt-in Chromium regression matrix (EN/ES, 360/1280 px, light/dark), with
  computed text contrast, component-color parity, focus, hover, disabled, overflow
  and password-visibility checks. Alert fixtures check styling, not optional flows.
  A dedicated CI matrix runs the live tests on Keycloak 26.0 and 26.7.1 for relevant
  changes or manual dispatch. Browser dependencies are in the version catalog and
  installed explicitly; normal server tests need no browser.
  **Verified:** the new rendered-text check fails against the original CSS at
  **2.641:1** in dark preference. With the fix, all **5 tests pass on each version**
  (`26.0` / `26.7.1`), including eight browser scenarios per version; actual error
  text measures **5.789:1** on white. Reviewed phone/desktop error screenshots.
  The desktop screenshot exposed inherited two-column side padding squeezing the
  card; the theme now clears it and the browser test asserts a usable card width.
  Compose configuration, whitespace, story totals/IDs and documentation links pass.
- Rebased on merged FT-114 (PR #41), preserving both session entries and reconciling
  the board to **Done 46 · To do 20 · Draft 7**. The delivery/validation decision now
  names the date and user requests. FT-124–FT-126 remain unperformed draft follow-ups.
- **Test isolation follow-up (2026-12-03):** user requested the reviewer's separate
  test setup before merge. Moved the live suite to `server/src/keycloakTest` and the
  explicit `:server:keycloakTest` task; Playwright is only on that source set's
  classpath. Normal server tests/check neither resolve its driver bundle nor discover
  the suite. Removed the assumption-based opt-in flags; explicit execution runs all
  five checks and always regenerates evidence. CI now checks non-skipped execution
  and eight screenshots and uploads HTML/JUnit/screenshots for 14 days (including
  available failure evidence). README commands and architecture are updated.
  **Verified:** normal core/server tests and the dedicated five-test Keycloak suite
  pass; the isolated suite passes on both supported Keycloak versions. Gradle's
  dependency insight finds no Playwright on `testRuntimeClasspath`, and the normal
  `:server:check` task graph excludes browser compilation/execution. The CI evidence
  verifier passes locally (five tests, zero skipped, all eight screenshots).

---

## 2026-12-03 — FT-114 Shared relationship editor and person chooser

Status: **Done** (story complete; awaiting the user's review) on
`claude/FT-114-relationship-editor`.

- **Decided by the user (2026-12-03):**
  - The old *Link child* form is removed in this story.
  - The editor handles edits of existing relationships (a partnership's type, dates and
    ending; a child's relationship to a family); FT-120 adds the buttons that open them.
  - A new person typed in the editor is checked for duplicates while typing (`:core`
    `DuplicatePersonScorer` against the people the user can see) and again by the
    server after it is saved.
  - From a person page the editor opens on that page; *Pick on tree* is offered on the
    tree screen only.
- **One editor** (`state/RelationshipEditor.kt`, pure; FT-110 contract §2–§6):
  `EditorStart` (Connect to…, Add partner / parent / child / sibling, and the two edits),
  a `RelationshipDraft` in `AppState.editor`, `EditorAction`s applied by
  `RelationshipEditor.reduce`, and `RelationshipEditor.check`, which decides what is
  missing, what blocks Save (same person, a parent twice, a cycle, a duplicate link, an
  end date before the start, no recorded parents for *Add sibling*), the third
  biological parent warning, the plain summary and the `SavePlan` sent.
  - Connect to… asks the named direction with nothing preselected; a swap action
    exchanges parent and child.
  - Partnerships: type and *Has this relationship ended?* have no default; *Ended* with
    nothing filled saves the reason Unknown; *Not ended* on a record that had an end says
    Save removes it. Existing partnerships of the pair are listed.
  - Parenthood: the parent's partners are listed first for the other parent, then
    search, pick on tree, a new person or *Unspecified*; several families of the pair
    need a choice; a new family is recorded with type Unknown through FT-113's one-step
    save; the relationship has no default and applies to both parents.
  - *Add sibling* (`:core` `relationships/FamilyChoices`): both parents (the sibling's
    family) or one (the shared parent, then the other parent), never the family with
    the other second parent; "they are full siblings" when it is the sibling's own
    family; no recorded parents offers *Add parent*.
  - Choosers never offer people already in the draft or private placeholders; picking
    one on the tree is refused with a message.
- **Controller** (`FamilyTreeController`): `openRelationshipEditor`, `editRelationship`,
  `saveRelationship(confirm)`, `createPersonInEditor`, `reloadForReview`, `editorBack`,
  `cancelRelationshipEditor`, `discardRelationshipDraft`.
  - Saves keep FT-113's request IDs per save plan, so a retry after a lost response
    (including a confirmed one) replays it; the draft, its IDs and confirmation are
    dropped when the session ends, the tree is left, or edit access is lost.
  - Back unwinds §6's order through `closeTopPane` (Android Back, the iOS edge swipe):
    nested view, then the discard question for a changed draft; nothing saves on Back.
  - Applied: the editor closes with "Saved." and the screen reloads. Queued:
    "Submitted for approval…". Offline: *Try again*. Conflict: *Load the latest and
    review* reads the tree again and keeps every choice.
  - A late answer for another draft, tree or session is dropped.
  - The API client gains `updateUnion` and `updateChild` (existing routes).
- **Review fixes (PR #41):**
  - Replacing the parent (*Add parent*, or Connect to… after the direction) asks for the
    other parent and the family again, and Connect to… asks the direction again; choices
    made for the previous parent are never sent.
  - *Load the latest and review* reads through the cache-aware load: an answer from the
    mobile offline copy (or none) changes nothing on screen and keeps the conflict open
    with "You're offline. Loading the latest version needs a connection…"
    (`EditorError.CHANGED_OFFLINE`); only a server answer resolves it.
  - One flow at a time: while a draft is open (also while picking on the tree) the
    toolbar keeps only the views, and Merge, the proposals and the activity don't open;
    an open pane keeps the editor from opening. Back always unwinds what is shown.
  - Leaving the tree screen while picking (a person page of the same tree) returns the
    draft to its form, so Save works there; the panel hides *Open page* while picking.
- **UI** (`ui/RelationshipEditorView.kt`): one pane over the tree screen or the person
  page, fieldsets with legends, missing choices marked in text, live-region results;
  the toolbar's *Link child* became *Connect to…* (from the selected person), and the
  selected-person panel and the person page's family card have the shortcuts. Platform
  presentation (anchored popover, sheets, browser Back, drag) stays with FT-115–FT-118.
- **Tests added:** `:core` `FamilyChoicesTest`; `RelationshipEditorTest` (scenarios S1–S4,
  S6, S8–S10, S14, S15, S22, the warning on a relation change, choosers); controller
  tests for saving, queuing, missing choices, request-ID retries and confirmed retries,
  drafts across sessions, an outstanding save when leaving the tree, server refusals,
  Back and discard, picking on the tree, creating a person (and offline), conflicts and
  the person page. The old *Link child* tests were replaced by these. Review fixes add a
  replaced-parent reducer test, one-flow-at-a-time and Back precedence, and an
  `OfflineControllerTest` for reviewing a conflict offline with the real offline cache.
- **Verified after the review fixes:** `./gradlew :core:jvmTest :app:shared:jvmTest
  :app:shared:testAndroidHostTest :app:shared:wasmJsTest :app:shared:compileKotlinJs`
  passed: core 123, shared JVM 291, Android host 288, Wasm browser 270; after the second
  review: core 123, shared JVM 292, Android host 289, Wasm browser 271.
- **Verified:** `./gradlew :core:jvmTest :app:shared:jvmTest :app:shared:testAndroidHostTest
  :app:shared:wasmJsTest :app:shared:compileKotlinJs :app:androidApp:assembleDebug` passed: core 123, shared JVM 288,
  Android host 286, Wasm browser 268; JS compile and the Android debug build. Not run: the iOS build (no Mac) or a manual check in the running
  apps.
- **Next:** FT-115, family connectors, relationship selection and draft previews.

## 2026-12-02 — FT-113 Save a new family and child link in one step

Status: **Done** (story complete; awaiting the user's review) on
`claude/FT-113-one-step-family-save`.

- **Decided by the user (2026-12-02, the recommendations):**
  - The partner vocabulary migration ships here.
  - Today's *Link child* form switches to the one-step save and request IDs now.
  - Request IDs are kept 7 days.
  - A one-step save that would need approval is a `403` with a reason code.
  - The server asks to confirm a third biological parent.
- **One-step save.** `POST …/unions/with-child` (`CreateUnionWithChildRequest`) creates
  a family and links the child in one READ COMMITTED transaction through the existing
  `createUnionIn` and `addChildIn` bodies, so it has the same locks, checks, generation
  advance and one audit entry per record (each reverts as before). A failure rolls both
  back. When either part would be queued, the whole save is refused (`403`,
  `NEEDS_APPROVAL_COMBINED`) and nothing is written or queued; with the sharing gate off,
  the usual `403`s.
- **Retry-safe creates.** Union create, child-link create and the one-step save take an
  optional `requestId`; `WriteRequests` claims it after `WriteAccess.begin`
  (`on conflict do nothing`, so a concurrent delivery waits for the first) and records
  the union, link or proposal it produced in the same transaction. A repeated delivery
  returns the same records with no new audit entry; another body is `409
  REQUEST_ID_REUSED`; records removed since are `409 REQUEST_ALREADY_APPLIED`. Deleting a
  child link or a family clears the results of the requests that created it (review fix),
  so an old request never replays a link made again later for the same family and child,
  or a restored record. Only the ID
  tells a retry apart, so the same pair can still marry twice. Proposals don't store the
  ID or the confirmation (`ProposalPayloads.NOT_STORED`).
- **Relationship rules** (`:core` `relationships/RelationshipRules`, checked by
  `RelationshipChecks` under a new per-tree `GraphWriteLock.relationships` lock):
  - The child as one of the family's partners, or the same partner twice: `400 SAME_PERSON`.
  - A child who is already a parent or ancestor of a partner: `400 RELATIONSHIP_CYCLE`.
    This also applies to union updates that change partners. Before this story the
    server accepted cycles.
  - A duplicate link: `409 DUPLICATE_CHILD_LINK`.
  - A link or relation change giving a child more than two distinct biological parents:
    `409 TOO_MANY_BIOLOGICAL_PARENTS` until resent with `confirmBiologicalParents`.
    A union update that changes partners is checked the same way for each of the
    family's biological children (review fix). Approving a proposal or reverting a
    change counts as confirmed.
  - Error responses carry `code` (`ApiErrorCodes`).
- **Partner vocabulary (V13).**
  - `UnionType` is `MARRIED`/`PARTNERS`/`UNKNOWN`, with a nullable
    `union_record.end_reason` (`UNKNOWN`, `DIVORCE`, `SEPARATION`, `DEATH`).
  - Former `DIVORCED` rows became `MARRIED` + `DIVORCE`, with their end date and version
    unchanged.
  - `UnionKinds` still reads `DIVORCED` that way for old proposals, audit snapshots and
    offline answers.
  - `UnionDto.endReason` is always encoded and is hidden with the dates for a hidden
    partner.
  - A proposal's `UNION_TYPE` field covers the type and the end reason.
- **Clients.**
  - *Link child* saves a new union with its child in one step: the `createdUnionId`
    workaround and the "union queued, child not linked" notice are gone.
  - Each confirmation has a request ID, reused when the same values are saved again.
    A plain Save of values already confirmed with **This is correct** resends that
    confirmed submission with its ID (review fix), so a retry after a lost response
    never saves twice. The remembered submission is dropped when the session ends or another account
    signs in (second review), so a confirmation never carries into a later session.
  - `ApiException.code` drives the new form errors and the **This is correct** button.
  - A new union defaults to Unknown.
  - Labels read Marriage, Partnership, Unknown and "Ended: divorce" (person page,
    proposals); "Birth" reads "Biological".
- **Tests added:**
  - `OneStepFamilySaveTest` (14 route tests against PostgreSQL):
    - success, with audit and revert;
    - rollback after a cross-tree child, a cycle, the same person, and an unconfirmed
      third biological parent;
    - a repeated delivery for all three creates;
    - four simultaneous deliveries;
    - a second partnership for the same pair;
    - a reused ID, a malformed ID, and a refused request retried;
    - outside the branch: a partnership queued once, the one-step save refused with
      nothing written;
    - sharing off;
    - grant removal;
    - cycles, duplicates and the biological-parent warning on the existing routes;
    - union partner changes, including a third biological parent (confirmed, approved
      as a proposal, reverted);
    - an old request after its link was deleted and made again (link create and the
      one-step save), and replay after a relation edit;
    - end reasons and their privacy.
  - `UnionEndReasonMigrationTest`.
  - `:core` `RelationshipRulesTest`.
  - Controller tests: the one-step save, request ID reuse, the needs-approval and
    confirmation flows, a plain Save after a lost confirmed save (and not across a
    sign-out or an account change), and error codes.
  - An API client test.
  - Updated tests: `DIVORCED` inputs now assert `MARRIED` + `DIVORCE`; the cyclic-data
    grant test writes its cycle through the repository.
- **Verified:**
  - `./gradlew :core:jvmTest :app:shared:jvmTest :app:shared:testAndroidHostTest
    :app:shared:compileKotlinWasmJs :app:shared:compileKotlinJs` passed.
  - `./gradlew :server:test :app:shared:wasmJsTest` passed: 275 server tests (1 skipped), shared JVM 265, Android host 263.
  - After the review fixes: `./gradlew :server:test :core:jvmTest :app:shared:jvmTest
    :app:shared:testAndroidHostTest :app:shared:wasmJsTest` passed: 278 server tests
    (1 skipped), core 120, shared JVM 266, Android host 264, and the Wasm tests.
  - After the second review: `./gradlew :app:shared:jvmTest :app:shared:testAndroidHostTest
    :app:shared:wasmJsTest` passed: shared JVM 267, Android host 265 (no server changes).
  - Not run: the iOS build (no Mac) or a manual check in the running apps.
- **Next:** FT-114, the shared relationship editor and person chooser.

## 2026-12-02 — E8 Milestone A approved and ordered

Status: planning only; no application, API, database or platform behavior changed.

- **Decided by the user:** order E8 Milestone A ahead of FT-030 (Stripe), following
  FT-110's contract ([`docs/design/relationship-editing.md`](design/relationship-editing.md)).
- **Board:** FT-113 #18, FT-114 #19, FT-115 #20, FT-120 #21, FT-116 #22, FT-117 #23,
  FT-118 #24, FT-121 #25 (its Milestone A walkthrough), all `To do`. FT-030 onward move
  from #18–#31 to #26–#39. Milestone B (FT-111, FT-112), FT-122 and the standalone FT-119
  stay `Draft`. Totals: Done 43 · To do 22 · Draft 4.
- **Next:** FT-113, the one-step family-and-child save with request-ID retries for every
  create, plus the partner-type migration recommended there by FT-110.

## 2026-12-02 — FT-110 Relationship editing contract and prototype

Status: **Done** (story complete; approved by the user for merge) on
`claude/FT-110-relationship-editing-contract`. Planning only: no application, API,
database or platform behavior changed.

- **Decided by the user** (the recommendations; decisions table, "Relationship editing
  contract (FT-110)"):
  - partner types Marriage / Partnership / Unknown plus an optional end reason;
  - the child's relationship has no default and is labelled Biological / Adopted / Step / Foster;
  - the prototype lives in the repo and as a private published page;
  - only FT-110 approved now (ordered #17, ahead of FT-030); the other Milestone A
    stories stay Draft until the contract is reviewed.
- **Contract:** [`docs/design/relationship-editing.md`](design/relationship-editing.md).
  It covers:
  - entry points;
  - the editor's fields and EN/ES labels;
  - the explicit direction question;
  - the other-parent chooser and the *Add sibling* both/one flow;
  - validation messages;
  - preview and save states (applied, submitted for approval, refused, offline, conflict);
  - a request sketch for FT-113;
  - family details and removal (FT-120);
  - presentation per surface;
  - one Back/Cancel/dismissal state-transition table for every platform;
  - an accessibility checklist;
  - walkthrough scenarios S1–S22 for FT-121;
  - follow-ups, including the partner vocabulary migration, recommended for FT-113.
- **Prototype:** `docs/prototypes/relationship-editing/index.html`, also published as a
  private page (https://claude.ai/artifact/9UZowzJAEnVdhgc9i1hPX9).
  - One self-contained page styled with the app's palette.
  - A device switcher (web desktop, tablet, Android phone, iPhone) with each platform's
    Back controls.
  - Simulated access (owner, contributor outside the branch, viewer), offline and a conflict.
  - EN/ES labels, the scenario list with steps, and a log of the requests the app would send.
- **Board:** FT-110 `In progress` at #17; FT-030 onward moved down one place (#18–#31).
- **Verification:**
  - The prototype's script passes `node --check`.
  - A Node harness drives its own `resolve`/`save`/`back` logic with a stubbed DOM.
    33 checks pass, covering S1–S4, S6, S9, S10, S12, S14–S17, S19, S21, the
    biological-parent warning, the parentless-sibling block and the Back unwinding order.
  - The visual and interactive review is the user's walkthrough of the published page.
- **PR #38 review fixes** (all four accepted; contract and prototype updated, page
  republished at the same link):
  - *The same adult in both parent slots.* Choosers (search, *Pick on tree*, the
    partner list, duplicate suggestions) leave out everyone already in the draft.
    `resolve` also refuses a repeated parent ("Ana is already chosen as a parent."),
    whatever the entry point.
  - *Offline and access on every change.* Person creation inside the flow and both
    removals go through the same guard as relationship save, using the current
    connection and access. Offline keeps the typed person or the open confirmation,
    with a clear message. Switching to Viewer closes confirmations, and confirming
    anyway is refused.
  - *The biological-parent warning on edits.* One calculation (distinct biological
    parents after the change) serves new links and changed links; FT-120 checks it.
  - *A known ending with an unknown date.* Whether a relationship ended is now its own
    choice; when ended, the end date is optional and the reason defaults to Unknown
    (the separate *Not recorded* option is gone, user decision). The reason shows
    without a date. Migrated `DIVORCED` records keep their end date as stored,
    including none. New scenario S22; the base tree gains a date-less legacy divorce
    (Luis + Rosa).
  - Verification: 13 new harness checks, 12 of which failed before the fixes (the
    13th, clearing a known end date, passed only because the reason was kept while
    hidden). With the original 33 updated for the required "ended" question, all
    46 pass.

## 2026-12-02 — E8 visual relationship editing: epic and stories drafted

Status: **Draft — awaiting the user's story review.** Planning only; no application,
API, database, or platform behavior was changed by this entry.

- The user accepted the proposed direction: connect people visually, explain the
  relationship in a contextual editor, and provide an equivalent action without
  dragging. Children attach to a family connection; each parent's relationship to
  the child can have a different type.
- Added [E8 — Intuitive relationship editing](#e8--intuitive-relationship-editing-draft)
  and FT-110 through FT-121 below, with acceptance criteria, dependencies, examples,
  platform navigation differences, verification, and review decisions.
- The stories are drafts for the user to revise, not authorization to implement
  them. Their suggested priority is P2; existing delivery order is unchanged.
- Verification: documentation links, story IDs, board counts, dependencies, and
  Markdown diff checked. No application tests are required for this planning edit.
- **Revised after review (user decisions, 2026-12-02):**
  - E8 ships in two milestones: **A**, the new workflow on the current model (FT-110,
    FT-113, FT-114, FT-115, FT-120, FT-116–FT-118, FT-121), and **B**, a relationship
    type for each parent (FT-111, FT-112, then per-parent fields).
  - FT-113 narrowed to saving a new family and child link in one transaction, with
    safe retries; a combined save that needs approval is refused until the new
    **FT-122** queues it as one proposal.
  - FT-119 (native desktop host) moved out of E8 as a standalone story.
  - Added *Add partner / parent / child / sibling* shortcuts (*Add sibling* is a family
    link, not a new relationship type), drag into empty canvas to create a person,
    and an explicit `:core` validation list (self-links, cycles, duplicate links, a
    warning for more than two biological parents).
  - Partner vocabulary is decided in FT-110, with a recommendation (Marriage /
    Partnership / Unknown plus an end reason). FT-121 is a short walkthrough per
    milestone. When approved, Milestone A is ordered ahead of FT-030.
  - Board: Draft 13 (FT-122 added; FT-119 still a draft, outside E8).
  - PR #37 review: *Add sibling* asks whether both parents or one are shared, so a
    half-sibling with a different (or unspecified) second parent goes to the right
    family (FT-110, FT-114, FT-121); FT-113's request-ID retry protection covers
    partnership-only and child-link creation too, told apart from an intentional
    repeated partnership by the request ID, never by the partner pair.

## 2026-12-02 — FT-023 Camera upload

Status: **Done** (story complete) on `claude/FT-023-camera-upload`.

- **Why.** Phase 3: on a phone, the quickest way to add someone's photo is to take it (or
  photograph an old print) right there.
- **Decided by the user** (decisions table, "Camera upload (FT-023)"; the recommendations):
  - shrink on the device to at most 2048 px, JPEG quality 85;
  - never saved to the gallery or Photos;
  - profile photos only (no citation-scan upload screen exists yet);
  - the web unchanged.
- **Common (`app/shared`).**
  - `BrowserBridge.canTakePhoto` / `takePhoto`, with no camera by default.
  - `FamilyTreeController.takePhoto` reuses `onPhotoPicked`, so the type, size and readability checks, the presigned upload, finalize, attach and retry are FT-008's.
  - `PersonPage` shows *Take photo* (EN/ES) beside *Add photo* only when the platform has a camera.
  - `auth/CameraPhoto` holds the target sizes and Android's decoder subsampling.
- **Android.**
  - `MainActivity` registers `ActivityResultContracts.TakePicture`. The system camera app writes into a file of the shot's own in `cache/camera/` (`CameraCapture`), shared through a `FileProvider` (`${applicationId}.camera`, `res/xml/camera_paths.xml`).
  - The app has no CAMERA permission; declaring one would make `ACTION_IMAGE_CAPTURE` fail until granted. `<queries>` for `IMAGE_CAPTURE` lets `canTakePhoto` find the camera app on Android 11+.
  - `downscaleCameraPhoto` decodes subsampled, applies the Exif orientation, scales and re-encodes. A shot's file is deleted after the shot, a cancel or a failure; a new shot removes files no shot owns (a stopped process's leftover).
  - `androidx.core` is now an explicit `androidMain` dependency.
- **iOS.** `IosCamera`: `UIImagePickerController` in camera mode, offered only when the camera source is available (not the simulator). The image is redrawn at the target size off the main thread (drawing applies the orientation) and sent as JPEG. `NSCameraUsageDescription` is in `Info.plist` and both `InfoPlist.strings`. Not compiled, like the rest of iOS (FT-021).
- **Verification.**
  - `:app:shared:jvmTest` 262 (+10): `CameraPhotoTest` (5: scaling, never enlarging, thin images, subsampling) and 5 controller tests (camera upload through the same flow, no camera, cancel, unreadable and too large, non-owner).
  - `:app:shared:testAndroidHostTest` 248 (+15, including `CameraCaptureTest` 5 at first: encoded and deleted, over the cap unread, undecodable unreadable, nothing written, leftovers removed; 250 after the first review fix, 257 after the second, 260 after the third).
  - `:app:shared:wasmJsTest` 242 pass, and `:app:androidApp:assembleDebug` builds. The merged manifest has no CAMERA permission.
  - On the emulator (virtual-scene back camera): *Take photo* opened the system camera with no permission prompt. The accepted shot was uploaded and shown as the profile photo, and `cache/camera` was empty afterwards.
- **Review fix (PR #36).** *A second shot could lose its file.* All shots shared `capture.jpg`, and reading one deleted every file in the folder. Tapping *Take photo* again while the first shot was still being encoded let the first shot's clean-up delete the second's file (or the second's preparation delete the first's). Now each shot owns a uniquely named file from `newTarget` until `read(file)`/`discard(file)` deletes just that file. `newTarget` removes only files no shot owns, behind a lock, as reading runs on IO. `CameraCaptureTest` (7) adds an overlapping-shot test (the first shot's encoding held by a latch while a second file is created and written) and a test that a new shot keeps owned files. Both fail with the old whole-folder clean-up put back. Verified again: `jvmTest` 262, `testAndroidHostTest` 250, `assembleDebug`, and an emulator shot (uploaded and finalized, `cache/camera` empty afterwards).
- **Review fix 2 (PR #36).** *A photo could stay behind after the process was recreated.* If Android stops the app while the camera is open, the recreated process gets the camera's result with no shot waiting. The first fix simply returned there, so the photo stayed in `cache/camera` until the next shot, even after sign-out.
  - The request handling moved from `AndroidBridge` into `CameraShots`, which needs no `Context` so it is tested on the JVM.
  - A result no shot waits for is never uploaded and runs `CameraCapture.discardUnowned()`. That deletes the files no shot owns, but never a file a shot still being read owns.
  - `FamilyTreeAndroid.start` runs the same clean-up once, for a result that never comes back.
  - `CameraShotsTest` (7): a saved or cancelled result delivered to a recreated process deletes the earlier photo and uploads nothing; a stray result while this process's shot is still being read (latch-held) keeps that shot's file; start-up clean-up; the saved, cancelled and camera-can't-open paths. The three tests about results no shot waits for fail with the first fix's early return put back.
  - Verified: `jvmTest` 262, `testAndroidHostTest` 257, `assembleDebug`. On the emulator: started a shot, stopped the app's process with `am kill` while the camera was open, accepted the photo. Android recreated the process (new pid) to deliver the result; `cache/camera` was empty, nothing was uploaded, and the app was still signed in.
- **Review fix 3 (PR #36).** *A result could take the next shot.* The second fix read and cleared the waiting shot inside the IO block, while *Take photo* replaces it on the main thread. A shot started before that block ran was taken by the earlier result: its file was read and deleted or discarded, the photo went to its callback, and the earlier shot's file stayed owned with nothing to release it.
  - `CameraShots.claim(saved)` now takes the waiting shot on the main thread. `FamilyTreeAndroid.onPhotoTaken` calls it (`AndroidBridge.claimPhoto`) directly in the activity-result callback, before any coroutine.
  - The returned claim (`Read`, `Discard` or `Unclaimed`) holds only the captured shot. Its `process()` does that shot's file work on IO, and the photo is handed to the page on the main thread.
  - `deliver` is gone, so the steps can't run in the wrong order.
  - `CameraShotsTest` (10) adds tests that pause before the IO step starts (claim, then a second shot written, then process):
    - a saved result goes to its own shot, the second shot keeps its file and later gets its own result;
    - a cancel deletes only its own file;
    - the clean-up of a result no shot waited for keeps the new shot's file.
  - All three fail with the claim deferred into `process()`.
  - Verified: `jvmTest` 262, `testAndroidHostTest` 260, `assembleDebug`. On the emulator, a normal shot was uploaded and finalized, and a shot with the process stopped by `am kill` was deleted without an upload. `cache/camera` was empty after both, and there was no crash.
- **Follow-up.** A camera for citation scans, once there is a citation-creation screen. The iOS camera needs a check on a real iPhone.

## 2026-12-02 — FT-022 Offline cache (SQLDelight)

Status: **Done** (story complete) on `claude/FT-022-offline-cache`.

- **Why.** Phase 3: mobile users open their family tree where the network is poor (visits,
  cemeteries, archives). What they've already seen should stay readable.
- **Decided by the user** (decisions table, "Offline cache (FT-022)"; the recommendations):
  - read-only (no queued edits);
  - everything viewed, refreshed when read again (no background download);
  - profile photos within 50 MB, least recently used out first;
  - the platform's file encryption, no SQLCipher;
  - no expiry while signed in, with a banner showing when the data shown was saved.
- **Cache (`app/shared` commonMain, `cache/`).**
  - `CachingFamilyTreeApi` wraps the API client for the reads the app shows. A successful answer is saved as the server sent it, so redaction is kept. An `UNAVAILABLE` failure returns the saved answer.
  - `OfflineCache` holds the SQLDelight database (`Offline.sq`: `cached_response` keyed by account and request, `cached_photo` with a byte cap). It runs on an IO dispatcher behind a mutex, and its own failures never fail a request.
  - Account rules:
    - the controller calls `onSignedIn(subject)` before anything loads (other accounts' rows deleted);
    - `onSignedOut()` on every `SignedOut` (all deleted);
    - a write from an ended session is skipped.
  - Lost access: a `403`/`404` never falls back. It deletes that answer, or the whole tree for its record, bundle or capabilities. A tree missing from the tree list is deleted too.
  - `loadPhoto` keeps profile photos through `OfflineCache.photo`.
- **UI.** `AppState.offlineSince` drives a banner under the header ("Offline: showing what was saved on {date} (UTC)", English and Spanish). Its *Try again* button is `FamilyTreeController.refresh`, which reads the account, the tree list and the open screen again; `retry` only refetches failures.
- **Platforms.**
  - Android: `AndroidSqliteDriver` (app-private, backup off).
  - iOS: `NativeSqliteDriver` in the Caches directory (not backed up). Not compiled, like the rest of iOS (FT-021).
  - Web and desktop: no cache.
- **Build.** SQLDelight 2.4.1: the plugin, runtime and drivers in the version catalog. The schema is in `src/commonMain/sqldelight`, generating `OfflineDatabase` in `com.moxietech.family_tree.cache.db`.
- **Review fixes (PR #35).**
  - *A late answer could restore a forgotten tree.* Each tree has a generation in `OfflineCache`. It is noted before a request and advanced by every deletion of the tree's data: a `403`/`404`, a tree missing from the list, or sign-out. A save or photo save only goes through if its generation is still current, checked under the cache's lock.
  - *The banner went on any successful read.* `OfflineCache.offlineSince` is gone. The controller's `load` helper puts a `CacheOrigin` in the load's coroutine context, and the cache reports a saved-copy answer to it, so each value becomes `Loadable.Ready(savedAt = …)`. `AppState.offlineSince` is now the oldest `savedAt` among what the current route shows. The banner therefore stays while any shown data is the saved copy, whatever order the answers arrive in, and follows the screen. Follow-up: the person page's citation lists were read outside `load` and so never marked. They now go through it too, still showing an empty list for a `404`.
  - *Citation scans were kept.* `loadPhoto` takes `keepOffline`: true for profile photos, false for scans (`showScan`, and a retry of an open scan), which stay online-only.
- **Verification.**
  - `:app:shared:jvmTest` (252 after the review fixes): `OfflineCacheTest` (15, against in-memory SQLite) and `OfflineControllerTest` (5). Since the review they also cover answers and photos arriving after a tree was forgotten or left the list, the banner with mixed saved and fresh answers in both orders and across screens, the banner when only the citations come from the saved copy (checked to fail without the fix), and scans not kept while profile photos are. Altogether they cover:
    - fallback and the banner time;
    - no session;
    - failures that don't fall back;
    - `404`/`403` forgetting;
    - unlisted trees;
    - sign-out, another account, and a late answer after sign-out;
    - the photo cap and eviction order;
    - the caching API;
    - the controller's banner, *Try again* and sign-out.
  - `:app:shared:wasmJsTest` (232) and `:app:shared:testAndroidHostTest` (233) pass, and `:app:androidApp:assembleDebug` builds.
  - On the emulator: signed in and opened a tree. With the API forward removed and the app restarted, the tree list and the tree came from the cache with the banner. With the forward restored, *Try again* cleared the banner.
- **Follow-up.** Queued offline edits, if wanted, as their own story. Background download of whole trees.

## 2026-12-01 — Phone toolbar fix (FT-020 follow-up)

Status: fix on `claude/compact-toolbar`; no story of its own.

- **Problem.** The user found it in the Android device check: on a phone the tree toolbar
  was one sideways-scrolling row. The view chips and the "Centered on" picker filled the
  width, so *Add person*, *Link child* and the other actions sat past the screen edge, with
  nothing showing that the row scrolls. There seemed to be no way to add people after the
  first. iOS uses the same layout.
- **Fix.** Below 600 dp (`LocalCompact`) `TreeScreenView`'s toolbar has three rows:
  - the views, scrolling sideways;
  - the chosen person;
  - the actions in a wrapping `FlowRow`, always on screen.

  Desktop and tablets keep the single row. The parts are now `ViewChips`, `RootPicker` and
  `ToolbarActions`, shared by both layouts.
- **Verification.** `:app:shared:jvmTest` and `:app:shared:testAndroidHostTest` pass.
  `:app:androidApp:assembleDebug` builds, and the app is installed on the emulator for the
  user's check.

## 2026-12-01 — FT-021 iOS Compose screens

Status: **Done** (story complete) on `claude/FT-021-ios-screens`; the shared tests pass,
but the iOS code was written on Windows and **has not been compiled or run** (see
Verification).

- **Why.** Phase 3's second platform: the iOS app still showed the starter screen, while
  every screen and the Android glue's design were ready to reuse.
- **Decided by the user** (decisions table, "iOS client (FT-021)"): the sign-in in an
  `ASWebAuthenticationSession` sheet; a separate public Keycloak client `family-tree-ios`;
  the session kept in the Keychain; no macOS CI job for now; done when the shared tests
  pass, with the build and the simulator check pending.
- **Shared with Android (common `auth/`).** `NativeAppConfig` (was `AndroidAppConfig`, now
  also matching the redirect), `SecretSessionStore` over a platform `SecretValues` (was
  `AndroidSessionStore`; Android's `SecureStore` implements `SecretValues`), and
  `readPicked` over a `PickedSource` that reads with a cap (was Android-only). Android
  behaves the same; its tests for these moved to `NativeAppTest`.
- **iOS glue (`app/shared` iosMain, `ios/`).**
  - `IosBridge`:
    - `AppHistory` for URLs;
    - the `Keychain` (generic passwords, `AfterFirstUnlockThisDeviceOnly`) for what the web keeps in sessionStorage;
    - `SecRandomCopyBytes`, and CommonCrypto SHA-256;
    - Keycloak in an `ASWebAuthenticationSession` sheet: its redirect goes to `AppHistory.deliverRedirect` plus `SessionManager.start`; a closed sheet goes to `abandonRedirect`;
    - `PHPickerViewController` for photos: a JPEG or PNG is read as it is; any other image (HEIC) is converted to JPEG, only when the original is within the cap.
  - `FamilyTreeIos` (one per process): the session with `SecretSessionStore` over the Keychain, Ktor Darwin clients, the controller, and the settings from `Info.plist`. The first launch after an install clears the Keychain service, because items outlive an uninstall.
  - `FamilyTreeIosApp`: the edge-swipe back gesture (`BackHandler`, then `closeTopPane`, then a route back). `MainViewController()` mounts it.
- **Xcode project.** `Config.xcconfig` holds the `FT_*` settings (defaults: the local
  stack; `#include? "Config.local.xcconfig"`, git-ignored). `Info.plist` gains the settings
  keys, `CFBundleDisplayName`, `CFBundleLocalizations` and `NSAllowsLocalNetworking`.
  `en.lproj` and `es.lproj` `InfoPlist.strings` give the app name ("Family Tree",
  "Árbol familiar"), and `es` is added to the known regions. The Ktor Darwin engine is in
  the version catalog.
- **Keycloak.** `ops/keycloak/realm-export.json` adds `family-tree-ios`: public,
  standard flow, PKCE S256, the custom-scheme redirect, and the `family-tree-server`
  audience mapper.
- **Verification.**
  - `:app:shared:jvmTest` (232 tests) and `:app:shared:wasmJsTest` (232 in the browser) pass; the new `NativeAppTest` covers settings, redirect matching, the picked-file rules (failures, oversized, unsupported or unsized, content larger than reported) and the stored session.
  - `:app:shared:testAndroidHostTest` (233) passes, and `:app:androidApp:assembleDebug` builds.
  - **Not compiled:** Kotlin/Native iOS targets build only on macOS. The interop calls (Keychain, CommonCrypto, AuthenticationServices, PhotosUI, UIKit) and `BackHandler` were checked against the Compose 1.12.2 sources in the Gradle cache where possible, but not compiled. `:app:shared:iosSimulatorArm64Test`, the Xcode build and the README's "Running the iOS app" manual check are pending until someone runs them on a Mac.
- **Follow-up.**
  - The phone toolbar hides *Add person* and *Link child* past the screen edge (found in the Android device check). The fix is a separate small PR.
  - A macOS CI job when it's wanted.

## 2026-12-01 — FT-020 Android Compose screens

Status: **Done** (story complete) on `claude/FT-020-android-screens`; automated checks
pass, and the README manual check passed on an emulator after the merge (see Verification).

- **Why.** Phase 3 starts with Android; the app module still showed the starter screen
  while every screen already lived in shared code behind the web's `BrowserBridge`.
- **Decided by the user** (decisions table, "Android client (FT-020)"): reuse the shared
  PKCE sign-in in a Custom Tab; keep the session encrypted across restarts; parity with
  the web; invitation links stay web links.
- **Shared code.** `SessionStore`/`StoredSession` and an optional store on
  `SessionManager` (restore by refreshing, save on every install, clear on every end,
  offline restore keeps the session without an access token; `abandonRedirect` for a
  cancelled sign-in); `navigation/AppHistory` (URLs and history for apps);
  `FamilyTreeController.closeTopPane` (Back closes a pane, then deselects); phone layouts
  below 600 dp (`ui/Layout.kt` `LocalCompact` and `screenPadding`, safe-drawing insets,
  a bottom sheet for the selected person, a shorter header, tighter margins on every
  screen and pane) and two-finger pinch zoom on the tree canvas.
- **Android** (`app/shared` androidMain `android/`): `SecureStore` (Keystore AES-256-GCM),
  `AndroidSessionStore`, `AndroidBridge` (history, encrypted storage, Custom Tabs,
  `SecureRandom`/`MessageDigest`, photo picker reads within the cap), `FamilyTreeAndroid`
  (wiring, redirect delivery, cancelled sign-in, Back) and `FamilyTreeAndroidApp`.
  `app/androidApp`: `MainActivity` plus a ViewModel; manifest with `INTERNET`, backup off,
  single-task activity with the redirect intent filter, network security config
  (cleartext to loopback and the emulator host in debug only); `BuildConfig` settings from
  `familyTree.android.*` Gradle properties; localized app name. Catalog: Ktor OkHttp
  engine, `androidx.browser` 1.8.0.
- **Keycloak.** `ops/keycloak/realm-export.json` adds the public client
  `family-tree-android` (PKCE S256, custom-scheme redirect, the API audience mapper). The
  server needed no change: it checks the issuer and audience, not the client.
- **Tests added.** `SessionManagerTest` (an app saves the refresh token but never the
  access token and sign-out forgets it; a saved session restores by refreshing with no
  redirect and saves the rotated token; refused or expired saved sessions sign out and are
  forgotten; offline at start stays signed in and reports unavailable, then recovers;
  nothing saved shows sign-in; an abandoned redirect), `AppHistoryTest`,
  `FamilyTreeControllerTest` (Back order), `LayoutTest` (compact widths, pinch bounds),
  Android host `AndroidGlueTest` (only the registered redirect is a callback; picked bytes
  capped).
- **Review fixes (PR #31).** Two P2 findings from the user's review (the first reproduced
  with a gated regression test); both now have permanent tests:
  - A second resume (screen off and on, a recreated activity) while a delivered callback's
    code was being exchanged called `abandonRedirect` and threw away a successful sign-in.
    `SessionManager.completeCallback` now leaves `Redirecting` for `Starting` as soon as it
    takes the pending request, and only waiting for the browser can be abandoned
    (`SessionManagerTest`: another resume during the exchange still signs in).
  - A picked photo whose provider failed (an unreadable URI, a cloud file that can't be
    downloaded) threw out of the picker's coroutine and could crash the app. The read is
    now `readPicked` over a small `PickedSource`, which turns any provider or read failure
    into `PickedFile.readFailed` (cancellation still propagates), with a last-resort catch
    around it; the controller reports `PhotoError.UNREADABLE` ("This photo couldn't be
    read…", English and Spanish) and sends nothing (`AndroidGlueTest`: failures opening,
    reading and sizing; `FamilyTreeControllerTest`: an unreadable pick).
- **Verification.** `:app:shared:jvmTest` (224 tests), `:app:shared:wasmJsTest` (224 in
  the browser) and `:app:shared:testAndroidHostTest` (229) pass after the review fixes;
  `:app:androidApp:assembleDebug` builds with no warnings in the new code. **Device check
  (after the merge, by the user):** all six steps of the README's "Running the Android
  app" manual check pass on a Pixel 9 Pro XL emulator (API 37, Google Play image) against
  the local stack: Custom Tab sign-in and cancel, canvas scroll and pinch zoom, the
  bottom sheet, Back, restart and airplane mode, a photo picked from Downloads uploaded
  and shown, and sign-out. Two setup gaps found on the way are now in the README: a
  `family-tree-android` client added by hand needs the `family-tree-server` audience
  mapper (otherwise every token gets a `401` and the app shows "Your session has
  expired"), and photos need the store running and `adb reverse tcp:8333`. No code
  changes were needed.
- **Follow-up.** FT-021 (iOS) can reuse the phone layouts, `AppHistory` and the session
  store; FT-022 (offline cache) and FT-023 (camera) build on this app.

## 2026-12-01 — FT-062 source types

Status: **Done** (story complete) on `claude/FT-062-source-types`.

- **Why.** Which citation source types to support was the concept's last "Still open"
  item about citations; the seven modeled since FT-091 were a placeholder list.
- **Decided by the user** (decisions table, "Source types (FT-062)"): keep the seven
  unchanged and add notarial records (protocolos notariales), military records,
  immigration and travel records, and cemetery records.
- **Built.** `:core` `SourceType` gains `NOTARIAL_RECORD`, `MILITARY_RECORD`,
  `IMMIGRATION_RECORD` and `CEMETERY_RECORD` before `OTHER`. V12 replaces V1's inline
  check (named `source_type_check` by PostgreSQL) with a named constraint listing all
  eleven; existing rows are untouched. The web client's label mapping is now exhaustive
  over `SourceType` (an unknown name from a newer server still reads "Other source"),
  with English and Spanish labels for the new types. The source routes already validate
  types with `SourceType.valueOf`, so they accept the new names with no other change.
- **Tests added.** `SourceTypesMigrationTest`: before V12 a new type is refused; after
  it an existing source keeps its type, every `SourceType` name is accepted and other
  values are still refused.
- **Verification.** Ran `:core:jvmTest` (113 tests), `:server:test` (263, the opt-in
  Keycloak test skipped), `:app:shared:jvmTest` (210) and `:app:shared:wasmJsTest` (210 in
  the browser), all passing, with Docker Desktop on Windows.
- **Not in scope.** The web client still has no form to create sources or citations
  (they come from the API); when one is built it should offer the types in `SourceType`
  order.

## 2026-12-01 — FT-016 activity feed and revert

Status: **Done** (story complete) on `claude/FT-016-activity-feed`.

- **Why.** The concept promises that every change is audited "so any edit can be
  reverted" and an activity feed; `audit_log` has carried before/after snapshots since
  FT-098, but nothing read them.
- **Decided by the user** (decisions table, "Activity feed and revert (FT-016)"): the feed
  is for the tree owner and whole-tree admins only; a revert goes through the same write
  checks as the edit it reverses; only graph records are revertible; only an entity's
  latest change can be reverted (`409` otherwise).
- **Server** (`collaboration`): `GET …/activity?before=&limit=` (`ActivityService.page`,
  `TreeService.readManagedTree`, one read-only snapshot; newest first by `(at, id)`,
  keyset cursor, `limit` 1..100, default 50; snapshots only for graph records; a revert
  status per entry from `:core` `ActivityRules`). `POST …/activity/{entryId}/revert`
  (`ActivityService.revert`, `Reverts`): `WriteAccess.begin` plus tree-wide authority, the
  entry in the URL's tree, an advisory lock per entity, the status again, then the inverse
  through the services' `…In` bodies: delete a create, write an update's before back,
  restore a delete with its original ID. Places and sources gained `…In` bodies, citations
  a delete body (no route), the create inserts an optional ID, and `PersonService` a
  `restorePersonIn`; a restored record continues after its deleted version. A person update that changed the photo, a citation update (merges
  only) and a person retired by a merge aren't revertible. Gone references, invalid
  snapshots and concurrent references are `409`s with nothing written. The revert's own
  entry carries `reverts_entry_id`, so it can be reverted in turn (redo).
- **Schema.** V11: `audit_log_tree_at_idx (tree_id, at desc, id desc)` and nullable
  `audit_log.reverts_entry_id → audit_log` (see "Database design").
- **Web.** An *Activity* / *Actividad* toolbar button for the owner and whole-tree admins
  (`canUseActivity`: the capability snapshot's `canWriteTreeWide`) opens `ActivityPane`:
  localized lines per entry, actor and UTC time, changed field names, *Revert* on
  revertible entries, *Show older changes*; a revert reloads the list and the tree, a
  `409` the list with a message. English and Spanish strings.
- **Tests added.** `:core` `ActivityRulesTest` (kinds, status precedence, changed fields,
  photo changes). Server `ActivityTest` over HTTP against PostgreSQL: who reads and
  reverts (owner, admin; contributor, viewer, non-member `403`); another tree's entry
  `404` and cursor `400`; paging, ordering and query validation after authorization;
  snapshots only for graph entries; update revert and redo; superseded and unsupported
  `409`s with nothing written; create, referenced create, delete restore with the same
  ID; a merged-away person; union, child-link, event, place, source and citation reverts;
  a vanished place `409` then restoring place and event; two concurrent reverts apply
  once. Shared: `HttpFamilyTreeApiTest` (routes, cursor encoding, POST without a body),
  `FamilyTreeControllerTest` (open and page, revert reloads list and tree, a refused
  revert, non-managers get nothing, an admin's pane replaces the proposals, a stale page
  dropped).
- **Review fixes (PR #29).** Two P2 findings from the user's review, which reproduced each with
  a focused regression test; both now have permanent regression tests:
  - Restoring a deleted record reset its version to 1, so an update a client prepared
    before the deletion could become current again after a restore and one new edit,
    and overwrite that edit. A restore now continues after the deleted version
    (`graph/Restore`, the inserts take a version) for people, unions, events, places and
    sources; child links already use a sequence and citations have no version.
    `ActivityTest` covers the stale update (`409`, newer edit kept) and every type's
    restored version.
  - Loading older activity while the first page was being read again could replace the
    refreshed list with the old one plus the older page. `ActivityState.refreshing` now
    holds older pages back until the refresh lands (the button is disabled meanwhile),
    and an older page is applied only to the list and cursor it was requested from.
    `FamilyTreeControllerTest` covers both orderings.
- **Verification.** Ran `:core:jvmTest` (113 tests), `:server:test` (262, the opt-in Keycloak
  test skipped), `:app:shared:jvmTest` (210) and `:app:shared:wasmJsTest` (210 in the
  browser), all passing, with Docker Desktop on Windows, after the review fixes. The
  README manual browser check has not been run.
- **Follow-up.** FT-018 (side-view depth) is unaffected. Person editing in the web client
  doesn't exist yet, so most updates come from the API or other clients.

## 2026-12-01 — FT-015 side views

Status: **Done** (story complete), automated checks passing, uncommitted on
`claude/FT-015-side-views`.

- **Why.** The concept's tree views include "maternal side" and "paternal side" from
  anyone in the tree, and FT-010 already resolves `SIDE` branches for grants. This
  story exposes the same resolution as a read and a web view.
- **Scope decided by the user.** The side is always anchored at a person the user picks
  (for "Mum's side", Mum); nothing infers a role from `partner1`/`partner2` or `sex`.
  For the maternal/paternal shortcut the user chose one "Side of [parent]" per recorded
  parent (decisions table, "Side views (FT-015)"). The web depth control became FT-018.
- **Server.** `GET /api/v1/trees/{treeId}/people/{personId}/side?depth=N&partners=true|false`
  (`PersonRoutes`, `PersonService.sideOf`). Inside `ReadAccess.read` (the membership
  check, grant scopes and data from one read-only `REPEATABLE READ` snapshot) it builds
  `Branch(person, SIDE, depth, partners)` and resolves it with
  `GrantScopeRepository.resolveBranch`, the FT-010 tenant-scoped CTE that matches `:core`
  `BranchResolution`, without the scope cache, then projects every person through
  `ViewerPolicy`. The anchor is included; ancestors up to `depth` (absent: unlimited),
  every descendant of them, then direct partners last when `partners=true` (default
  `false`). Query values are checked after the membership check (`parseDepthParam`,
  `parsePartnersParam`: a single integer 1..2147483647, a single `true`/`false`;
  otherwise `400`); an anchor outside the tree is the generic `404`. No migration.
- **Web.** `TreeViewKind.SIDE` (`view=side` in the fragment, so reload, bookmarks and the
  back button work like the other views), `FamilyTreeApi.side`, the controller's
  `loadBranch` (`partners=true`, no depth cap; `BranchKey` drops a response for an earlier
  anchor, the session scope drops one after sign-out, retry reloads only the side),
  `TreeSlicer.side` (a union is drawn when all its partners are in the side, or when one
  of its children and one partner are; children outside the side are unlinked, so the
  other parent's parents and a partner's other families never appear; the bundle's
  placeholders and redacted unions are drawn as sent), a *Side* / *Lado familiar* chip, the
  picker labelled *Side of* / *Lado de* in that view, a one-line explanation and an empty
  state, in English and Spanish.
- **"Side of [parent]" shortcuts.** The selected person's panel lists *Family sides* /
  *Lados familiares*: one *Side of {name}* / *Lado de {name}* button per recorded parent
  (`tree/Family.kt` `parentSidesOf`): birth parents first, then adoptive, step and foster
  parents labelled with the relation; within a relation the bundle's union and partner
  order, only for stability; a parent linked through several unions once, under the
  closest relation; hidden parents as their placeholders (the server redacts their side).
  `FamilyTreeController.showSideOf` opens `view=side&root={parent}` and keeps the
  selection, so the person started from stays highlighted.
- **Tests added (not yet run).**
  - `GrantScopeTest`: mum's side with and without partners never includes `dadParent`;
    depth caps only the ascent; dad's side mirrors it; parity with `BranchResolution` for
    seven anchors × depths 1, 2, unlimited × partners; the read changes no tenant rows;
    another tree's anchor `404`; malformed `personId`, `depth` and `partners` values `400`;
    a non-member `403`.
  - `GrantPrivacyTest`: over HTTP, for every reader, mum's side, with partners and with
    `depth=1`, each person in full or as the placeholder by that reader's grants; a reader
    without grants gets the hidden parents as placeholders while the bundle keeps their
    union's type and child links without dates; non-members `403` before query
    validation, then `400`s, then the foreign-anchor `404`.
  - `MembershipAccessTest`: the side read in the invitee (`403`) and active-member
    matrices; invalid query values only after the membership check.
  - Shared: `RouteTest` (side fragment round trip), `TreeSlicerTest` (other parent's
    ancestry and a partner's other union excluded, children-only unions without partners,
    redacted hidden parents kept as sent, a person alone; `parentSidesOf` ordering by
    relation, one entry per parent under the closest relation, hidden parents kept and
    unknown ones skipped), `HttpFamilyTreeApiTest` (route, encoded IDs, query values),
    `FamilyTreeControllerTest` (load with partners and URL, bookmark reload, recentring
    and back, *Side of* a parent keeping the selection, a stale anchor's response dropped,
    a response after session end dropped, retry of only the side).
- **Verification.** At the user's request the agent ran `:core:jvmTest` (109 tests),
  `:app:shared:jvmTest` (201), `:app:shared:wasmJsTest` (201 in the browser) and
  `:server:test` (249, one opt-in Keycloak test skipped), all passing. The first server
  run rejected the whole `GrantScopeTest` class because the new side-view test's
  `runBlocking` body returned a value (JUnit 4 needs `void`); fixed with
  `runBlocking<Unit>`. The README manual browser check has not been run.
- **Follow-up.** FT-018: a depth (generations up) control in the web view; the route
  already supports `depth`.

## 2026-11-22 — FT-014 change proposals

Status: implementation and review fixes verified locally. The independent review ran
109 core JVM tests, 245 server tests (one opt-in Keycloak test skipped), and 185 shared
JVM tests successfully, and built both browser clients. The complete live
Keycloak/PostgreSQL API scenario passed, including the formerly leaking hidden-person
delete. Both live browser workflows passed, English on JS and Spanish on Wasm.
Each shared browser suite ran all 185 tests successfully. Required PR CI is enforced
before merging.
Proposals are on **only with the sharing gate `INVITATIONS_ENABLED=true`** (the first
draft's separate `CHANGE_PROPOSALS_ENABLED` was removed in review). While off,
behaviour is exactly FT-013's: every refusal below is the same `403`, and the proposal
routes are unknown routes (`404`). Decisions table: "Change proposals (FT-014)". Open
follow-ups are under the concept doc's "Still open".

**Review fixes (2026-11-22).** The preliminary independent verification passed 109 core
tests, the focused proposal suite and the live partial-approval, race, stale,
withdrawal, audit and moved-event redaction checks. It confirmed one privacy leak live
and the workflow findings below:
- **Hidden dependency on delete.** A contributor's `DELETE` of a person outside their
  branch answered `409 still referenced` when the only reference was an event hidden from
  them. `deletePersonIn` and `deleteUnionIn` checked references before queueing. The
  reference checks (and the event delete's citation check) now run inside `tentatively`'s
  change, only for a live delete or an approved replay. A queued delete answers `202`
  like any other, and the reviewer gets the `409`. A live referenced delete is still
  `409`.
- **One sharing gate.** `ChangeProposalSettings.forSharing(InvitationSettings)` makes
  `INVITATIONS_ENABLED` switch invitations and proposals together. `Application.module`
  lost its `proposals` parameter.
- **Only the tree owner approves an expansion of the author's access** (user decision,
  2026-11-22; decisions table). The first draft refused a branch owner's approval only
  for graph reach. Replays by a branch owner now also refuse:
  - marking a living person hidden from the author deceased
    (`requireNotRevealedByDeath`);
  - a union or event leaving a person hidden from the author for people all visible to
    them (`requireNoHiddenSubjectRemoved` → `requireProposerNotExposedByMove`).

  Both are decided on the state at approval and scoped to what is newly exposed: a
  person the author already sees, or a move onto someone still hidden from them, is
  allowed.
- **Reachable UI.** The add-person and link-child controls were owner-only
  (`Viewer.canWrite`), so contributors never reached the queued notice. A new capability
  snapshot, `GET …/capabilities` (`TreeCapabilitiesDto`; `:core`
  `TreePermissions.canReviewSomewhere`), drives those controls. Merges and photos stay
  owner-only. The notice now says whether the new union or the child link was queued.
  The new `ProposalsPane` on the tree screen (toolbar, or the notice) lists the
  server's proposals and renders the redacted values (IDs as names from the bundle,
  enums localized). Updates get field checkboxes. Approve, reject and withdraw send the
  proposal's version and appear only with `canReview`/`canWithdraw`. A `409` reloads the
  list and tree with a localized message. Loading, empty, failure, retry, stale and
  outcome states are shown. EN/ES strings. No notifications.
- **Read context for reviewers** (found during independent UI review). The panel
  showed every place, source and event outside the bundle as the same "another record",
  so a reviewer couldn't tell which fact a proposal used. A pending event or child-link
  delete didn't say which record it removes either.
  - **Server:** `ChangeProposalDto.references` (`ProposalReferenceDto`) describes the
    places (name, hierarchy) and sources (title, type) a proposal names, in its target
    and in every `…Id` of the values shown. These are tree-wide records every member can
    list. It also describes events (type, date as typed, person or union), but only while
    the caller can see every person the event is about. A hidden event is left out, as if
    it didn't exist. Lookups are by the proposal's tree.
  - **Client:** `state/ProposalContext` describes targets and IDs from the bundle and
    these references. A child link is "child, in the union of A & B", an event is "Birth
    of Ana · 1915", and a place is "Lima · Peru". Anything else is still "another
    record"; raw IDs are never shown and nothing is fetched. A withdrawal's answer keeps
    the context already shown, and the list is read again after every decision.
- **Final reviewer corrections.** Added the missing test assertion import and kept
  the panel available to active members after their editing grant is removed, so
  they can still inspect and withdraw their own pending proposals. The controller
  regression covers a member with neither edit nor review capability.
- **Verification.** Ran `:core:jvmTest :server:test :server:installDist
  :app:shared:jvmTest`, built both development web bundles, and ran all 185 shared
  tests in each real JS and Wasm browser suite. Live tests used disposable
  PostgreSQL 16 and Keycloak with verified sign-ins. They exercised the hidden
  dependency fix, partial and concurrent approvals, stale versions, withdrawal,
  audit counts, and hidden-event redaction after a move. The English JS and Spanish
  Wasm UI tests submitted a union, confirmed the child remained unlinked pending
  review, approved only the name field, checked the biography stayed unchanged,
  and withdrew the author's pending union. Screenshots were visually checked.
  The one opt-in live-Keycloak integration test was skipped by the standard suite;
  the separate live browser checks used Keycloak.

The user requested a pause after FT-014 merges to inspect progress. FT-015 remains
next in the ordered backlog.
- **Tests added and verified**:
  - `ChangeProposalTest` (context): two places, a source and the edited event are each
    named, for the owner and the proposer. An event the proposer could see when they
    proposed deleting it, and later can't, is no longer described to them (no type or
    notes in the response) but still is to the owner.
  - `ProposalContextTest`: places and sources are distinguished; an event names its
    type, date and person or union; a child link names the child and the union; whatever
    the server left out stays unknown.
  - `ChangeProposalTest`:
    - death refused for a whole-tree branch owner, then allowed once the author sees the
      person;
    - a union dropping a hidden partner and an event moving to a visible person refused,
      a move onto a hidden person allowed, the owner approving the expansion;
    - a hidden-dependency delete answering exactly like an unreferenced one, with the
      reviewer's and the live `409`;
    - a revoked branch-owner grant reviewing nothing;
    - another tree's approve URL as the generic `404`;
    - capability snapshots per role, and with sharing off.
  - `FamilyTreeControllerTest`:
    - the snapshot gates controls and the panel;
    - a failed snapshot leaves owner-only controls;
    - selected-field approval at the shown version;
    - no field selected is a local error;
    - a `409` reloads the list and tree;
    - actions follow `canReview`/`canWithdraw`;
    - queued union vs. child-link notices.
  - `HttpFamilyTreeApiTest`: the capability and proposal routes, with their bodies.

- **Which writes propose.** These writes go through the same path: person update and
  delete; union create, update and delete; child-link create, update and delete; event
  create, update and delete; and citation create. Each service now does its work in
  `…In(scope, …)` functions that run inside a transaction `WriteAccess` began. In
  `WriteMode.PROPOSE`, a member who can contribute is queued as a proposal (`202` with
  the `ChangeProposalDto`) where FT-012 and FT-013 refused them:
  - an outside-the-branch check (`OUTSIDE_BRANCH`);
  - a reveal check (`REVEALS_PRIVATE`): marking a hidden person deceased, or dropping a
    hidden union partner or event subject;
  - a post-change reach check (`requireNoGainedReach`: `WIDENS_REACH`, or
    `REVEALS_PRIVATE`). Here the change runs inside a JDBC savepoint and is rolled back
    to it, generation advance included, before the proposal is stored.

  The write still validates its body (`400`), resolves IDs in the tree (`404`) and checks
  the version (`409`) before anything is queued; a delete's reference checks run only on
  the authorized path (review fix below). A pending proposal writes
  only its `change_proposal` row and a `ChangeProposal` `CREATE` audit entry.
- **What stays refused.** These are refused exactly as before and never queued:
  - viewers, linked members without an editing grant, invitees and non-members;
  - an event hidden from the caller: the missing-event `404`, decided before any proposal,
    so it stays indistinguishable from a random ID;
  - tree-wide and owner-only operations: places, sources, media uploads, attaching
    photos or scans (`requireTreeWide`), profile-photo writes, merges, grants,
    invitations and member linking. Person creation is always live.
- **Review** (`:core` `ReviewAuthority`). The tree owner reviews everything. Anyone else
  needs an effective BRANCH_OWNER grant covering every subject. A proposal's subjects are
  every person its checks touched, before and after the change. A whole-tree ADMIN and a
  CONTRIBUTOR don't review. A proposer can't review their own proposal (`403`) but can
  withdraw it. `WriteAccess.beginReview` takes the graph lock (exclusive for a non-owner)
  and locks the reviewer's membership and grants. For a branch owner, `attachProposer`
  also locks the proposer's membership and grants. After the replayed change, the
  approval is refused (`403` `reviewWidensProposerMessage`) if it would widen the
  proposer's edit reach or reveal anyone to them. Only the tree owner can approve that.
- **Approval** (`ChangeProposalService.approve`). One READ COMMITTED transaction:
  1. `beginReview`.
  2. Lock the proposal `FOR UPDATE`. Then: `404` unless the caller may review it, `403`
     for one's own proposal, `409` if it's already decided or the version differs.
  3. Validate the approved fields (`400`).
  4. Replay the same `…In` write in `WriteMode.REVIEW`. Every person a check touches must
     be reviewable, and the reviewer's own reach checks apply.
  5. Mark the proposal `APPLIED` and add the `ChangeProposal` `UPDATE` audit entry.

  Graph changes are audited by the existing code with the reviewer as actor. Updates are
  approved per field (`:core` `ProposalOperation`/`ProposalField`). Groups that move
  together are a union's partners, its start and end dates, and an event's person or
  union. Unapproved fields are sent as stored, at the base version
  (`ProposalFields.compose`). A record that changed is the write's own stale `409`, and
  the proposal stays pending. A second reviewer, a retry, or an approval racing a
  withdrawal waits on the row lock and gets `409`. Foreign-key and duplicate-link
  failures map to `409` after rollback, as for live writes.
- **Reject and withdraw.** Rejection uses the same gates and locks, writes no graph
  change and audits the transition. Only the proposer can withdraw. Anyone else gets the
  generic `404`, and the owner gets a `403`.
- **Redaction** (`ChangeProposalViews`). Only the proposer and the proposal's reviewers
  see a proposal; for everyone else it's the `404` of a missing ID. A reader sees:
  - the proposed values: the proposer's own input;
  - the stored values (`current`), the per-field `changed` flag and `stale`, only when the
    reader can see every person the record is about (`ViewerPolicy.canSeeAll`).

  Subjects are never returned. So a proposer who queued an edit to a hidden living person
  sees only their own values, not even whether the record changed. The `202` response
  carries only the proposer's values.
- **Routes** (`changeProposalRoutes`, only when enabled): `GET …/proposals`,
  `GET …/proposals/{id}`, `POST …/proposals/{id}/approve|reject|withdraw` (bodies:
  `ApproveProposalRequest`, `DecideProposalRequest`). Reviewer gate before the body is
  decoded. Graph routes take the `ChangeProposalSettings` from `Application.module`.
- **Web client.** `FamilyTreeApi.createUnion` and `addChild` return
  `WriteResult.Applied` or `WriteResult.Queued` (`202`). The link-child form, the
  existing client flow that can get a queued result, closes with the localized
  `Notice.ChangeQueued` (EN/ES). When the new union itself is queued, no child link is
  attempted. Other client writes are owner-only or never propose. (The review panel and
  contributor controls came with the review fixes above.)

**Schema.** V10 `change_proposal` (see "Database design").

**Tests added and verified.**
- `core` `ChangeProposalsTest`: reviewer rule (owner; branch owner across one or more
  owned branches; cross-branch; contributors, viewers, admins and limited admins don't
  review), approved-field validation and grouping, compose, slice, differs.
- `server` `ChangeProposalTest`, HTTP through the production routes on PostgreSQL 16:
  - proposals off keep the `403` and have no routes;
  - an out-of-branch update is queued with no graph or Person audit change, is listed
    only to the proposer and reviewers, and is refused for contributors, viewers and
    admins as reviewers;
  - a wrong field is a `400`; a per-field owner approval applies only the given names,
    is audited as the owner's, and can't be applied twice;
  - branch-owner approval, withdrawal (and its `404`/`403`), and rejection;
  - a stale proposal is shown as stale and refused with nothing written, then stays
    pending;
  - cross-branch and reach-widening proposals: hidden from the aunt-branch owner, refused
    for a whole-tree branch owner because the proposer would widen their reach, approved
    by the owner;
  - two concurrent approvals apply once;
  - hidden events are the same `404` as random IDs for update and delete, and nothing is
    queued; marking a hidden person deceased is `REVEALS_PRIVATE`, with no stored
    values, changes or staleness for the proposer and full values for the owner;
  - an event create outside the branch is queued and then applied;
  - viewers, members without grants, non-members, places, photo removal, malformed bodies,
    stale versions and other trees' IDs are refused and never queued;
  - other-tree proposal reads are refused;
  - union update grouping, with only `UNION_TYPE` approved.
- `:app:shared`: queued child link and queued union in `FamilyTreeControllerTest`;
  `HttpFamilyTreeApiTest` decodes `201` as applied and `202` as a proposal.

---

## 2026-11-18 — FT-013 grant-based living-person redaction

Status: completed and merged in PR #26 after independent review, local verification
and the required CI check. Grant privacy was also verified against disposable
Keycloak, PostgreSQL and object storage with the JS and Wasm clients.

Living people are now visible to the tree owner and to an active member whose explicit
grants cover them, on every response route and in the web client. No schema change.
Invitations (and grant routes) stay off for users (`INVITATIONS_ENABLED`) until FT-014,
so with only the owner as a member in practice, behaviour for real users is unchanged.
Decisions table: "Grant-based living-person redaction (FT-013)" (the grant-only read
rule is settled; no open question).

- **Rule (`:core` `PersonVisibility`, now a class).** Deceased people: every active
  member, as before. Living people: the owner, or a member one of whose grants with an
  effective role (`GrantRules.effectiveRole`) resolves to them. VIEWER counts; grants
  union; a whole-tree ADMIN covers everyone; a stored ADMIN on a limited branch carries
  nothing (FT-012 fail-closed), so it reveals no one. The home branch is a write rule
  only and reveals no one by itself, not even the member's own linked person.
- **Reads (`permissions/ReadAccess`, `TreeService.readAsMember`).** One read-only
  `REPEATABLE READ` transaction loads the tree (404), checks the active membership (403),
  reads the caller's grants and scopes (`GrantScopeService.scopedGrantsInSnapshot`: the
  FT-010 snapshot entry point, cached scope when its stamps match, otherwise the CTE on
  the same snapshot, never written; a limited ADMIN isn't resolved), then runs the read.
  Used by person list, detail, ancestors and descendants, the whole-tree bundle, unions,
  person events, per-target citations and media downloads (photos and scans), which
  previously authorized in a separate transaction (and person reads outside any
  snapshot). Review fix: the ancestor and descendant CTEs (`PersonRepository.rawQuery`)
  opened their own pooled connection, outside any snapshot; they now run on the current
  transaction's connection (`withJdbc`).
- **Writes (`WriteScope.viewer`).** The scopes of the grants `WriteAccess.begin` locked,
  computed once there under the exclusive graph lock and reused (no second read). After
  a graph change, a response shows only people visible both before and after it. Used
  for person update and photo responses, union and child-link responses, duplicate
  candidates on person create, and the missing-event `404` of `requireFact` (event
  updates and deletes, citation creates). The owner path is unchanged.
- **No indirect reveals (review fixes, `WriteScope`).** FT-012's no-gained-reach guard
  compared only edit reach: a member with CONTRIBUTOR on A's descendants (no partners)
  and VIEWER on A's descendants with partners could create a union between A and a hidden
  living B and then read B (reproduced live: `201`, then B in full). `requireNoGainedReach`
  now also recomputes visibility from the same locked grants after the change and refuses
  any living person it would newly reveal (`:core` `PersonVisibility.revealedBy`), except
  the writer's own unattached creations (`EditAuthority.ownUnattachedEditable`), so
  create-then-attach still works. Also refused, before anything is written:
  `requireNotRevealedByDeath` (marking a hidden living person deceased would open their
  earlier photo, events and citations), and `requireNoHiddenSubjectRemoved` (a union
  update dropping a hidden partner, an event update moving off a hidden person: the
  record keeps its ID, events, citations and scans). All are `403`
  `revealsPrivateMessage`; FT-014 should map them, like FT-012's refusals, to proposals.
- **Media boundary.** A revocation stops new presigned download links at once; a link
  already issued (FT-008, 5 minutes) stays usable until it expires, for photos and
  scans.
- **Projection (`ViewerPolicy(visibility)`).** Unchanged envelope: a hidden person keeps
  ID, tree, `isLiving` and version with name "Private", sex `UNKNOWN`, no surnames, bio
  or photo; their events are omitted; unions keep type and partner and child links, with
  dates only when both partners are visible; citations need every subject visible; a
  hidden event reads as missing; photos and scans follow their people; unattached images
  stay the owner's only (a whole-tree admin included). New: `PersonDto.redacted = true`
  on placeholders, omitted when false (`@EncodeDefault(NEVER)`), so full records and
  audit snapshots keep their shape and older clients still see "Private".
- **Web client.** `Viewer.canSeeDetails` is now `!person.redacted`: the tree canvas, side
  panel, person page header, family, timeline and Sources card, the duplicate notice and
  the photo controls render the server's projection instead of recomputing privacy from
  tree ownership or the "Private" name. Localized placeholder labels are unchanged.
- **Not in scope.** No proposals (FT-014); invitations stay gated. Places and sources
  are tree-wide records, listed to every member as before. No audit read route exists yet
  (FT-016).

**Reproducible scenario** (`GrantPrivacyTest`, HTTP through the production routes on
PostgreSQL 16): one family with deceased grandparents and living relatives, and members
holding a VIEWER grant on an aunt's descendants (linked to another branch), a
CONTRIBUTOR grant with partners on their own mother's descendants, a whole-tree ADMIN, a
stored limited ADMIN, no grant, an INVITED membership with a whole-tree grant, and a
member of another tree. For each reader it checks person list, detail, graph, ancestors,
descendants, unions (dates vs. links), events, citations (person, event 404, union) and
photo downloads; that a revoked grant (through the grant API, after a stored cache
refresh) hides at once, events, citations and new photo links included, and a child added
inside a branch shows at once; that the home branch reveals no one; write responses,
duplicate candidates and the missing-event 404 for writers. Review additions: a VIEWER
grant revealing one living partner while the other stays private (union type and links
kept, dates, union and union-event citations withheld), opened by a second grant and
restored by revoking it; the union that would reveal a hidden partner (create and
partner swap) refused with no union, audit, version or generation change in either tree;
own create-then-attach still allowed; marking a hidden person deceased, dropping a
hidden union partner and moving an event off a hidden person refused the same way, while
edits keeping the same people go through.

**Verification.** Passed 104 core JVM tests, 227 PostgreSQL-backed server tests
(one opt-in Keycloak skip), and 171 shared client tests on each of JVM and Wasm.
The focused privacy suite also passed a regression that commits a change outside
an active read transaction and checks both relationship traversals still use the
original snapshot. With disposable Keycloak, PostgreSQL and SeaweedFS, a viewer
grant revealed the intended profile, kept union type and links for a hidden
partner, and withheld hidden dates, citations and scans. The prior relationship
bypass returned 403 after the fix and the living person stayed redacted.

---
## 2026-11-18 — FT-012 grant-based authorization

Every person, union, child-link, event and citation write is now authorized from the
caller's grants, home branch and trusted same-tree data, inside the write's own
transaction. Whole-tree admins also manage invitations and grants. No schema change.
Invitations (and now grant routes) stay off for users (`INVITATIONS_ENABLED`), and with
them off only the owner is a member in practice, so behaviour for real users is
unchanged. Decisions table: "Grant roles (FT-012)" (with the user's 2026-11-18 decision:
a linked member needs an explicit CONTRIBUTOR or higher grant to edit their home branch;
no grant or VIEWER only is read-only) and "Grant-based authorization (FT-012)"; open
follow-ups under the concept doc's "Still open".

- **Shared rules in `:core`.** `GrantRules` (ADMIN counts only on `WHOLE_TREE`; a
  stored limited ADMIN carries nothing; new ones are a `400` from `GrantService` and
  invitation creation), `EditAuthority` (per-person `LIVE` / `OUTSIDE_BRANCH` / `NONE`:
  owner and whole-tree admin everyone; BRANCH_OWNER its branch; CONTRIBUTOR its branch's
  people without an account; home branch and own unattached people once the member
  holds an editing grant; VIEWER nothing; highest role wins; relationships need one live
  end; `gainedBy` for reach added by a graph change) and `TreePermissions`
  (`canEditSomewhere`, `canWriteTreeWide`; `canWrite` is the owner's).
- **Gates.** Routes and services run `getTreeForEditor` (edits), `getTreeForTreeWideWriter`
  (places, sources, media uploads: owner or whole-tree admin), `getTreeForManager`
  (invitations, grants, the member list: owner or whole-tree admin) or `getTreeForWriter`
  (merges, member linking: owner) before the body is decoded, so a viewer or a member
  without grants still gets `403` for malformed JSON.
- **In-transaction decision** (`permissions/WriteAccess`, READ COMMITTED, checked). A
  non-owner takes `GraphWriteLock` exclusive first, then reads their membership and
  grants with the same statements that lock them `FOR SHARE` (review fix: a second read
  could see a grant committed while the lock waited and decide on it unlocked), then the
  authority is computed with the new writer entry points
  `GrantScopeService.scopesForWriter` and `HomeBranchService.homeBranchForWriter` (which
  check the isolation and that the exclusive lock is held, via `pg_locks`). No graph
  writer, merge, member link, redemption or grant create/update/delete can commit in
  between. The owner keeps the shared or no graph lock each write took before and reads
  (doesn't lock) their own membership, which avoids a lock cycle with merges. The
  snapshot entry points are unchanged for FT-013.
- **Per write.** The stored record and any replacement are resolved in the URL's tree
  first (`404`), then: person update, delete and photo need the person; unions need a
  live partner before and after; child links a live partner or child; events their
  person or a union partner, before and after a move; citations a person the target is
  about. Graph writes recompute the authority after the change and refuse any gained
  reach (attaching an existing person to one's branch, swapping in an outside partner).
  An event hidden from the caller is the missing-event `404`. Attaching an image (photo
  or citation scan) needs the owner or a whole-tree admin, because unattached images are
  owner-only; removing a photo needs only the person. When the path names the record
  (person, union, child-link and event updates and deletes, photos), the branch decision
  comes before the body's values, the media ID and `?version=` are validated, so a caller
  outside the branch gets the `403`, never a `400` about their input.
- **Access management.** A whole-tree admin creates, lists and revokes invitations and
  lists, creates, changes and removes grants (`GrantRoutes`: `GET/POST …/grants`,
  `PUT/DELETE …/grants/{id}?version=N`, installed only with the invitation gate), and
  lists members. Member linking and merges stay owner-only; branch owners manage
  nothing yet. `WriteAccess.beginManagement` decides inside the write; an admin takes
  `GraphWriteLock` exclusive first, which serializes admins' management writes (two
  admins changing each other's grants can't deadlock) and waits for redemptions. A
  redemption now honours an invitation only while its creator is still the active owner
  or an active whole-tree admin (`inviterCanManage`, an admin's membership and grants
  locked); a demoted admin's pending invitations are the generic `404` until the role is
  restored. Verified-email claims are unchanged.
- **Responses.** Person update and photo, and every union and child-link write response,
  go through `ViewerPolicy`; until FT-013 a contributor editing a living relative gets
  the placeholder back. Person create, event and citation responses carry only the
  caller's values and are unchanged.
- **Not in scope.** No proposals (FT-014): out-of-branch changes are `403` with nothing
  written. No read changes (FT-013). No branch-owner delegation of grants or
  invitations, no identity or invitation-verification change, no client change.

**Verification.** Passed 95 core JVM tests, 209 PostgreSQL-backed server tests,
and 166 shared JVM tests. The opt-in Keycloak test was skipped. Authorization
tests cover the linked no-grant and viewer cases, locked and revoked grants,
cross-admin updates, tenant isolation, and rollback when a graph edit would
expand the caller's authority. Separate browser sign-in against disposable
Keycloak and PostgreSQL verified grant CRUD and invitation management for a
whole-tree admin, and no write or audit entry for a linked member without a grant.

---
## 2026-11-17 — FT-011 invitations and account-to-person linking

Invitations, redemption, member-to-person linking and derived home branches on the
server, and a web join page for link invitations, all behind `INVITATIONS_ENABLED`
(default `false`). The backlog keeps invitations off for users until FT-012 to FT-014
cover shared-tree authorization, redaction and proposals. The email-claim rule is now
decided and implemented (below). Owners create invitations through the API. The
schema is under "Database design" (V9).

- **Gate.** While off, the invitation and member routes aren't installed: every caller,
  anonymous or signed in, gets the plain `404` of an unknown route, and the services
  refuse too. Phase 1 authorization (FT-068) is unchanged on or off: an active member
  reads, only the active owner writes.
- **Owner policy.** Create, list and revoke run `TreeService.getTreeForWriter`. A
  redemption is void (`404`) unless the invitation's creator is still the tree's active
  owner, so an invitation never grants more than the owner could directly.
- **Secrets.** 256-bit `SecureRandom` tokens (base64url, 43 characters), returned once;
  only the SHA-256 digest is stored. Links are `{INVITATION_ACCEPT_URL}#/trees/{treeId}/join?token=…`
  (returned as `link` on create and mailed). Tree and token travel in the fragment and
  the token in request bodies, never in server paths. Request logs and audit entries
  carry no token, digest or email address (tested over HTTP with a log capture).
- **Redemption** (`POST /api/v1/trees/{treeId}/invitations/redeem`, one READ COMMITTED
  transaction): `GraphWriteLock` shared for the URL's tree, then the invitation found
  and locked `FOR UPDATE` by tree and digest in one statement. A token presented for
  another tree, an unknown or malformed tree ID, and expired, revoked, used, malformed
  and unknown tokens are the same `404`, write nothing and leave a real invitation
  usable in its own tree. Expiry is checked with the time read after the row lock, so
  one that expires while queued is refused. The caller's account comes from the
  token's issuer and subject (FT-003), never from email. An active member gets a `409`,
  and so does a person already linked to another member. The membership is created or
  an `INVITED` one activated, the proposed grants become `tree_grant` rows through
  `GrantRepository` (created by the inviter), and the invitation row is deleted, so the
  token works once. Membership, grants and the invitation are audited in the same
  transaction.
- **Person reservation.** Invitation create, redemption and owner linking take the
  linked person's row `FOR NO KEY UPDATE` before checking for an existing member or
  pending invitation. The two promises live in different tables (`invitation`,
  `membership`) with no unique index across both, so this lock serializes them per
  person; the loser re-checks after the winner's commit and gets a `409` with nothing
  written. It doesn't block `FOR KEY SHARE` writers and is always taken after
  `GraphWriteLock` and any invitation or membership row lock.
- **Expiry and revocation.** Expired invitations stay listed with `expired: true` and
  keep their person and anchors (blocking a new invitation for that person, a delete or
  a merge) until the owner revokes them at their version; revoking frees the person for
  a replacement.
- **Email.** Invitations with an email are created and handed to `InvitationMailer` on
  `Dispatchers.IO` after the commit: `none` (default; email invitations are a `400`) or
  `capture` (one `.eml` per invitation in a local directory, Spanish or English from
  `i18n/InvitationMail*.properties`). No SMTP, SES or other external mail. A delivery
  failure keeps the invitation, answers `delivery: FAILED` and logs only the invitation
  ID and the failure type.
- **Email claims** (decisions table, "Invitation email claims"). An email-addressed
  invitation is claimed only when the redeemer's access token, the same validated token
  that names the account, carries the invited address in `email` with `email_verified`
  as the JSON boolean `true` (`JWTPrincipal.verifiedEmail`). Comparison is trimmed and
  with ASCII case folded and no aliases (`InvitationEmails`). A wrong address, or a false,
  missing or string claim, gets one generic `409` with nothing written, and the
  invitation stays for the right account. Email never finds or links an account. Link
  invitations need only a signed-in account. The web copy for a refusal now mentions
  signing in with the invited, verified address (ES/EN).
- **Linking.** `PUT …/members/{accountId}/person` (owner) links or unlinks at the
  membership's `version`; a person linked elsewhere or promised to a pending invitation
  is a `409`. `GET …/members` lists members (display name, person, status, version; no
  email).
- **Web join page.** `#/trees/{treeId}/join?token=…` is taken out of the address bar
  before the session starts (replaced by `#/trees/{treeId}/join`, malformed links
  included), and kept in memory and in sessionStorage for this tab so it survives the
  sign-in redirect. The token is never in a route, a sign-in return route or the state.
  Signed out, the page asks the user to sign in; signed in, it offers "Accept
  invitation" (ES/EN copy). Accepting posts the tree in the path and the token in the
  body, then reloads the trees and opens the tree. The token is dropped after a
  definitive answer (`404`/`400`: not valid; `409`/`403`: can't accept with this
  account), on sign-out and on leaving the page. An unreachable server or server error
  keeps it for a retry.
- **Home branch.** `:core` `HomeBranch` = `Branch(person, SIDE, depth 1, partners)`: the
  parents, every descendant of them and of the person, and those people's partners. A
  person with no recorded parents gets themselves, their descendants and partners, never
  the whole tree. `HomeBranchService.homeBranchInSnapshot` resolves it at read time
  through the FT-010 CTE (no cache, so relinks and graph changes need no invalidation);
  unlinked or non-active members have none. Not enforced before FT-012.
- **References.** A pending invitation's person and proposed anchors are real same-tree
  references: deleting such a person is a `409`, and a merge retiring them is a `409`
  (`MERGE_RETIRED_INVITATION_MESSAGE`) until the owner revokes the invitation. Merges
  now advance the moved membership's version.

**Verification.** Passed 79 core JVM tests, 187 server tests and 166 shared client
tests on each of JVM and Wasm. The opt-in Keycloak test was skipped. The V8-to-V9
upgrade, owner checks, and invitation races ran on PostgreSQL. Separate browser
checks with disposable Keycloak and PostgreSQL opened share links in English JS
and Spanish Wasm, signed in, accepted once and rejected replay. The token was removed
from the URL and cleared after acceptance. The checks also exercised wrong-tree
redemption, inactive routes and local Spanish `.eml` capture.

The verified-email HTTP test rejects a wrong address, an alias, a Unicode case
lookalike, and a matching address with a missing, false or string verification claim.
A live Keycloak test rejected a different verified email, then accepted the invited
account once and rejected replay of the same token.

---

## 2026-11-16 — FT-010 grants, grant scopes and branch resolution

Grants are stored and resolved for all four branch directions but not enforced yet.
Phase 1 authorization (FT-068) is unchanged, and grant routes come with FT-011 and
FT-012. The schema is under "Database design".

- **Rules.** `:core` `BranchResolution` holds the shared rules, and the server's
  recursive CTE (`GrantScopeRepository`) matches them.
  - The anchor is always in.
  - Ancestors and descendants go up to the depth.
  - `SIDE` takes the ancestors up to the depth, then every descendant of them and of
    the anchor (decisions table, "Side branches").
  - Whole tree is everyone in the tree.
  - Direct partners are added last and never extended.
- **Bounded work.** Unlimited legs deduplicate by person. A depth of at least
  people − 1 runs as unlimited, so `Int.MAX_VALUE` on a cycle ends at once. Every
  step filters by `tree_id`, and a grant resolves only for its own tree. The core
  resolver indexes links by child, union and partner.
- **Cache.**
  - Graph writers take `GraphWriteLock` shared and advance the tree's generation
    before their audit entry. Those are person create and delete, union and
    child-link create, update and delete, and merges.
  - Grant updates advance the grant version.
  - A cached scope is used only while both stamps match.
  - `GrantScopeService.scopeInSnapshot` and `scopesInSnapshot` require a caller
    transaction at `REPEATABLE READ` or `SERIALIZABLE`. They use a current cache or
    compute a miss without writing.
  - `refreshScope` stores a current scope under `GraphWriteLock` exclusive. It is a
    `404` for a missing grant or tree.
- **References.**
  - A grant anchor is a real reference: deleting the anchor person is a `409`.
  - Cache rows cascade and never block a delete.
  - Grant writes lock the anchor `FOR KEY SHARE`, so a race with a person delete
    ends in a `404` or a `409`, with no partial write or audit.
  - A merge whose retired person anchors a grant is a `409`.
- **Grant writes** (`GrantService`) are owner-only and versioned, and audited as
  `Grant`. They reject only unknown role or direction names and a non-positive
  depth (`400`). Roles get no authority before FT-012.

**Schema.** V7 adds the tables. V8 accepts `SIDE` and drops V7's rule against a
depth on whole-tree grants, since the depth is ignored there.

**Verification.** On Windows, 74 core JVM tests, 74 core Wasm tests and 172 server
tests passed. The opt-in Keycloak test was skipped. All 11 branch-rule tests also
passed in Kotlin/JS. The broader Kotlin/JS suite failed eight date-range cases.
Running the compiled Kotlin/JS suites from the preceding main commit and from
FT-010 reproduced the same eight failures in `GedcomDateParser` and `Validation`.
- `BranchResolutionTest` covers each direction, `SIDE` at and beyond the cap,
  partner limits, cycles and `Int.MAX_VALUE` on a two-person cycle.
- `GrantsMigrationTest` runs V6 data through V7 and V8.
- `GrantScopeTest` checks:
  - the CTE against `BranchResolution` for every direction, depth and partner
    setting;
  - `SIDE` cousins and the partner's own family;
  - the `Int.MAX_VALUE` cycle under a 5 s local statement timeout;
  - tenant isolation, including a foreign grant;
  - rebuilds after every graph change and after merges;
  - snapshot hits, stale misses without writes, and snapshot coherence;
  - a missing tree;
  - grant writes;
  - races of rebuilds, writes, deletes and merges, with both outcomes of grant
    against person delete.
- `MediaMigrationTest` now targets V6.

## 2026-11-16 — FT-064 configurable Compose host ports

Compose reads `FAMILY_TREE_POSTGRES_PORT` and `FAMILY_TREE_KEYCLOAK_PORT` from the
shell or a git-ignored `.env`. The default host ports are 5432 and 8081. PostgreSQL
and Keycloak still listen on 5432 and 8080 inside their containers. The README
shows how to align `DB_URL`, the API's OIDC settings and the browser's configured
issuer with the host ports.

**Verification.** The complete default Compose rendering matched the preceding main
commit. Shell variables and an env file both set the two published ports. I started
a disposable Compose project on custom ports, signed in through the web client and
created a tree through Ktor. The tree row landed in that project's PostgreSQL
container, the account stored the configured Keycloak issuer, and the API returned
`401` for a token from the alias host. Cleanup removed the disposable project.

## 2026-11-16 — FT-006 follow-up: read-only citations on the person page

FT-006 deferred source citations until FT-002 and FT-008 existed. The person page now
shows them, read-only, from the existing routes: no server code, schema, realm or
route changed, and no write controls were added (the mockup's "Add source" and
"+ Add event" stay out of scope). The web client gained two calls in `FamilyTreeApi`:
`sources(treeId)` (`GET …/sources`, FT-097) and `citations(treeId, target)`
(`GET …/{people|events|unions}/{id}/citations`, FT-002); scans use the FT-008
`…/media/{id}/download` link the profile photo already uses.

**What the page shows** (laid out from [the mockup](mockups/person-page.dc.html)).
- Timeline events carry the mockup's "N sources" pill once their citations have loaded;
  it expands the event's citations in place. An event with none says "No source yet".
- A **Sources** card under Family (right column; last on narrow screens) lists every
  citation on the person, on each timeline event and on each of the person's unions,
  in page order: source title, localized source type, author, publisher, repository
  and date, "Supports: …" (this person's details, the event type and date, or the union
  type with the partner's name), the cited detail, the note, the source's web address
  and "Confidence n of 3" with the mockup's dots. A citation whose source isn't in the
  tree's list shows "Unknown source".
- **Scans are fetched only on demand.** "View scan" requests the short-lived link and
  the image (fitted, not cropped); nothing is downloaded when the page opens. At most
  two scans stay open (`MAX_OPEN_SCANS`; opening a third closes the oldest); open scans
  are pinned in the bounded `AppState.photos` cache like the header photo, so the page's
  images fit the 64 MiB budget at the 20 MiB limit, and a reopened scan comes from the
  cache. A closed scan that failed is forgotten, so a retry doesn't fetch it.

**Where it lives.** `state/PersonSources.kt` builds the section and the timeline links
(`citedFacts`, `view`) through `Viewer`; `PersonScreen` gained `sources`, `citations`
(keyed by the `:core` `CitationTarget`) and `openScans`; `FamilyTreeController` gained
`showScan` / `hideScan`, `loadPageCitations` and the per-page `CitationWork`;
`ui/PersonPage.kt` renders the pill, the card and the citation rows. `StoredPhoto` takes
an optional `contentScale`. The client maps `CitationTarget` to the API's `targetType`,
ID and route segment (`apiType`, `targetId`).

**Loading and failures.** Nothing is requested until the account is known, since the
viewer decides what may be requested; when the account arrives and the profile is still
open, the requests start then. After that, each fact's citations are requested as soon
as the fact is known: the person's and the source list with the person, the events' with
the timeline, the unions' with the family. They run in the page's own scope, a child of
the session's, with at most `MAX_ACTIVE_CITATION_REQUESTS` (4) citation and source
requests at once; the rest wait in order and show as loading. Every route change
(another profile, back to the tree in the same tree, the tree list), a full reload of the
profile and the end of the session cancel that scope, so running and queued requests
stop and never compete with the next profile. Each target loads and fails on
its own; the card lists what arrived, with a loading line or the localized failure and
a retry below it. Retry fetches only the failed parts (source list or individual
targets), and never the timeline or family unless they failed too. If the timeline or
family failed, the card says their sources appear once those sections load. A `404` on
a target's list (an event the server now hides, or a fact deleted meanwhile) is shown
as no citations. Results apply only to the same opening of the page in the same
session, as for the other sections: a late answer for an earlier person, after leaving
the page or after the session ended is dropped.

**Privacy and untrusted data.**
- A living person hidden from the caller shows "Sources for living people are shown
  only to members with access", and nothing is requested for them, even when their
  record arrives before the account. Should a response carry citations anyway, they
  aren't presented.
- A union is listed (and requested) only when every partner is visible, the server's
  `citationsOn` rule; the family section still shows that union's type for a hidden
  partner, unchanged.
- Citations for another target, sources and records from another tree are dropped
  (another tree's source leaves the citation as "Unknown source").
- Source titles, details, pages, notes and web addresses are plain text after
  `PersonProfile.cleanText` (control and bidi marks removed). **The web address is
  inert text**: never opened, linked or validated, so a `javascript:` or other value can't run.
- A scan can be opened only for a citation the page lists for the caller; the server's
  `canSeeMedia` decides the download regardless.

**EN/ES strings** for the card, counts, supports labels, confidence, scans and the
seven `SourceType` names (anything else is "Other source"; FT-062 still decides which
source types to prioritize).

**Tests added (`:app:shared` commonTest).**
- `PersonSourcesTest` (6): the owner's citations on person, event and union in page
  order with source metadata, cleaned text, the inert web address and clamped
  confidence, a stray citation for another target dropped; empty only once everything
  answered, with no "unknown source" flash before the source list; a hidden living
  person is private even if citations arrive; a member sees a deceased person's
  citations but not those of a union with a hidden partner, whose type the family
  section keeps; failures and a failed timeline stay in the card; another tree's graph,
  events and sources are ignored.
- `FamilyTreeControllerTest` (15 more): person, event and union citations load with the
  page and no scan is fetched; an empty card; scans fetched only when opened, at most
  two open, reopened from the cache, and only for a listed citation; a closed failed scan
  isn't retried; failed citations and source list stay local and retry fetches only
  them; an event's `404` is no citations; a member makes no citation requests for a
  hidden person or a union with a hidden partner; late citations after leaving the page
  and after the session expired (the running request cancelled) are dropped. Review
  regressions: a stalled 18-event timeline runs only 4 citation requests at once and
  each target once after the stall; back to the tree cancels the 4 running requests and
  the queued ones never start; opening a relative stops the earlier profile's requests
  and loads the new ones; nothing is requested until the account arrives, then the
  profile's citations load; a hidden profile loaded before the account never requests
  citations; an account arriving after leaving the profile requests nothing.
- `HttpFamilyTreeApiTest` (1 more): the sources and citation routes, encoded path IDs,
  unknown fields tolerated.

**Review fix in PR #21 for citation request limits and navigation.** The first draft
passed the full suites (after the reviewer removed a duplicate test `page` helper) and
the English JS browser check of visible citations, source counts, on-demand scans and
hidden person/union privacy. With 18 timeline events and stalled citation responses in
Edge, it started all 18 event requests at once, in the session scope, so they outlived
navigation to another profile; and a profile that arrived before the account could
request a hidden person's or partner's citations, leaving the server to withhold them.
The fix runs citation and source requests in a per-page `CitationWork` (child scope and a
4-permit semaphore), cancels it on every route change, full reload and session end, and
waits for the account before requesting anything (`loadAccount` then starts them if the
profile is still open). `PersonSources.citedFacts` now always takes the viewer. The 404,
partial loading, independent failures, retry and scan behaviour are unchanged.

**Verification.** Gradle passed 63 core tests, 152 server tests, and 158 shared
tests on each of JVM, JS and Wasm. One opt-in Keycloak test was skipped in Gradle.
In Edge, an 18-event timeline started four citation requests while responses were
stalled. Leaving the page cancelled the remaining work. English JS and Spanish
Wasm runs against local Keycloak, PostgreSQL and S3 verified person and timeline
citations, on-demand scans, private records and the visible union type.

## 2026-11-16 — FT-008 photo upload with presigned URLs

Owners upload profile photos and citation scans straight to an S3-compatible store;
the server verifies and cleans each image before anyone can read it, and readers get
short-lived links scoped by the person's or citation's visibility. The user chose
local S3-compatible verification and deferred AWS bucket, IAM and deployment
configuration (decisions table). No live AWS resources, calls or credentials are
used or stored.

**Contract.**

```
POST /api/v1/trees/{treeId}/media                         CreateMediaUploadRequest → 201 MediaUploadDto   (owner)
POST /api/v1/trees/{treeId}/media/{mediaId}/finalize      → 200 MediaDto                                   (owner, retry-safe)
GET  /api/v1/trees/{treeId}/media/{mediaId}/download      → 200 MediaDownloadDto                           (members, if visible)
PUT  /api/v1/trees/{treeId}/people/{personId}/profile-photo   SetProfilePhotoRequest → 200 PersonDto       (owner)
POST /api/v1/trees/{treeId}/citations                     mediaId now accepted (CITATION_SCAN)
```

DTOs are in `:core` `api/MediaDtos.kt`; shared limits in `media/MediaRules.kt`
(`MediaPurpose`, `MediaStatus`, `ImageFormat`, 20 MiB, 50 MP, 12,000 px a side).
Writes check the owner before the body is decoded (`403`). `400`: unknown purpose,
type other than `image/jpeg`/`image/png`, size outside 1 B–20 MiB, malformed IDs.
Storage keys are generated by the server and never accepted or returned.

**Finalization (`MediaService`).** Read the row in the URL's tree (`404`); `READY`
returns it unchanged, `REJECTED` is `409`. Read the upload with a cap: missing is
`409` while the row is still `PENDING`, or the `READY` record when an overlapping
finalization already won and removed the upload. Exact declared size, then
`ImageSanitizer` (structure, allow-list rebuild, dimensions) and `PixelVerifier`
(every pixel decoded with the JDK readers into a ≤ 1 MP subsampled raster, decoder
warnings are failures; at most `MEDIA_MAX_CONCURRENT_VERIFICATIONS`, default 2, at
once). Write the cleaned file to `media/{tree}/{media}/{sha256}`, then one transaction
locks the row and, only if still `PENDING`, marks it `READY` (or `REJECTED` with a
`400`) and audits it. The upload object is deleted afterwards, best effort. A store
failure is `503` and leaves the row `PENDING` with nothing readable; a retry
completes it.

**Metadata privacy.** Location is always removed (the owner opt-in is deferred:
decisions table). JPEG keeps frame, tables, scans, ICC (`APP2 ICC_PROFILE`) and Adobe
`APP14`, rebuilds the first JFIF `APP0` as a canonical 16-byte header with a 0×0
thumbnail, and drops JFXX extensions (thumbnails that can embed their own Exif GPS),
every other `APP0` payload, Exif, XMP, IPTC, MPF, comments and trailing data; the Exif
orientation alone is rewritten into a minimal Exif block. Only baseline, extended and
progressive Huffman JPEGs are accepted. PNG keeps critical and rendering chunks and
drops `eXIf`, `tEXt`/`zTXt`/`iTXt`, `tIME`, APNG and unknown ancillary chunks; an
unknown critical chunk is rejected. Pixels are copied, not re-encoded.

**Reading.** In one read-only `REPEATABLE READ` snapshot: the media must be `READY`
and `ViewerPolicy.canSeeMedia` must allow it (profile photo: the person is visible;
scan: every subject of the citation is visible, as `citationsOn`; unattached: the
tree owner only). Anything else is the same `404` as a missing ID. The presigned
`GET` lasts 5 minutes and can't be revoked earlier.

**Attaching.** Profile photos and citation scans lock the media `FOR UPDATE` in the
URL's tree: `404` missing or foreign, `409` not `READY`, `400` uploaded for another
purpose, `409` already attached. The profile-photo transaction takes `GraphWriteLock`
shared as its first statement, before the media row and person (review fix: a merge
locks people and then touches the chosen photo's media row through the survivor's
foreign key, so media-then-person could deadlock with it). After waiting, it sees the
merge's result (stale survivor `409`, retired `404`). A replaced photo stays stored,
unattached.

**FT-007 integration.** `MergeField.PROFILE_PHOTO`; a photo against another or
against none needs an explicit choice (`400` otherwise), the chosen one is set on the
survivor in the merge's update, and the other stays stored, unattached (owner-only).
The decision audit records the choice. The web merge pane shows both photos.

**Web client.** `HttpMediaTransfer` (separate Ktor client, no token) `PUT`s the file
with the signed headers and fetches images; `FamilyTreeApi` gained the four routes.
`BrowserBridge.pickFile` opens a hidden `<input type=file>` (JS and Wasm interop,
base64 over the boundary). The person page header shows the photo and, for the owner
and a visible person, *Add/Change/Remove photo* with progress, the format hint, and
localized errors (type, size, invalid image, changed, storage unreachable). A retry
resumes the failed step (`PendingPhoto` keeps the file and the media ID). Images are
cached as bytes in `AppState.photos` (40 entries, cleared with the session). EN/ES
strings added.

**Person-page commitments supplied.** FT-006 deferred photos and citations: FT-008
supplies the header profile photo (view, add, change, remove) and the citation-scan
API. Still deferred: the per-person gallery and tagging (`MediaTag`), showing
citations and their scans on the page (since added by the FT-006 follow-up),
crop-to-avatar, thumbnails, and photo upload on mobile (FT-023).

**Local store.** `docker-compose.yml` `s3`: `ghcr.io/chrislusf/seaweedfs:4.54`
(`mini -dir=/data`, S3 on `127.0.0.1:8333`), credentials from the shell, bucket from
`S3_BUCKET`. The server puts the browser CORS rules through the S3 API when
`MEDIA_S3_CREATE_BUCKET=true` (`MEDIA_S3_CORS_ORIGINS`). The April 2025 MinIO tags
first considered were no longer pullable at review; the reviewer verified the
SeaweedFS image. README "Photo storage" has the steps and the deployment checklist.

**Tests.**
- `core` `MediaRulesTest`; `PersonMergeTest` photo choice cases.
- `server` `ImageSanitizerTest` (no containers, images built in code by
  `TestImages`): Exif GPS removed with orientation kept and pixels unchanged; a
  JFIF 1.02 file with a thumbnail and a JFXX thumbnail carrying a nested Exif GPS IFD;
  a JPEG whose scan ends early; a CRC-valid PNG with a corrupt zlib stream (also
  refused by the JDK decoder); PNG text/Exif/time chunks; wrong, truncated, oversized
  and unknown-critical files; bounded subsampling.
- `server` `MediaMigrationTest`: V6 keeps rows and history, enforces same-tree,
  single-use and `READY` details; the preflight stops on an existing reference.
- `server` `MediaRoutesTest` (production module, PostgreSQL 16, SeaweedFS on
  loopback with random credentials): the full round trip with GPS gone in what readers
  fetch; tampered signatures, a different `Content-Type`, another key and anonymous
  reads refused by the store; the CORS preflight for `http://localhost:3000` and not
  for another origin; finalize before upload, idempotent repeat, an injected write
  failure and failing cleanup, an overlapping finalization; rejected uploads (wrong
  type, corrupt PNG, truncated JPEG, too many pixels, wrong size); owner-only writes
  and input checks; cross-tree IDs, purpose, readiness and single use; visibility of
  photos, replaced photos, scans and unattached uploads; the merge photo choice; the
  assignment waiting on `GraphWriteLock`; a concurrent merge and assignment.
- `CitationRoutesTest`: a malformed or unknown `mediaId` (was "not supported").
- `:app:shared`: controller upload, retry from finalize and from a changed person,
  rejected image, failed transfer, removal, owner-only, photo loading and retry, merge
  photo choice; API client photo routes; the transfer client sends no token.

**Review fixes in PR #20.**
- **Local store private by default.** The `s3` service is in the opt-in `media` Compose
  profile, and its entry point exits unless both `AWS_ACCESS_KEY_ID` and
  `AWS_SECRET_ACCESS_KEY` are set (the reviewer had reproduced unsigned `PUT`/`GET`
  succeeding when they were empty). The check runs in the container, so Postgres and
  Keycloak start as before; the port stays on loopback. `MEDIA_S3_CREATE_BUCKET=true`
  now requires an explicit `MEDIA_S3_ENDPOINT` (startup fails otherwise), and the
  store's bootstrap calls refuse to run without one, so they can never reach AWS's
  default endpoint (`MediaSettingsTest`).
- **Oversized selections aren't read.** `BrowserBridge.pickFile` takes the size cap.
  The JS and Wasm pickers check `File.size` and `File.type` before `FileReader`, and
  hand over an over-limit or unsupported file without its bytes; the controller shows
  the same localized error and sends nothing. An empty file is reported as invalid.
- **Bounded server buffers.** The verification permit now covers the upload read,
  the pixel check and the cleaned write; only the stored image's key, hash, size and
  dimensions leave it (`MediaRoutesTest`: with one permit a second finalization
  doesn't read its upload until the first is done).
- **Browser cache byte budget.** `AppState.photos` is now least recently used within
  64 MiB of encoded bytes as well as 40 entries. Images on screen (the person page's
  photo, both merge records) and the one just loaded are never evicted
  (`FamilyTreeControllerTest`).
- AWS SDK for Java v2 updated to 2.58.0 (released 2026-11-11).
- The reviewer verified in a browser that an orientation-6 JPEG displays upright, and
  that the overlapping-finalization regression passes.

**Verification.** Gradle passed 63 core tests, 152 server tests, and 136 shared tests
on each of JVM, JS and Wasm. One opt-in Keycloak test was skipped in Gradle.
Live English JS and Spanish Wasm runs used Ktor, Keycloak, PostgreSQL, and SeaweedFS
with the app's bucket CORS setup. Both rejected an oversized file before reading
it or requesting an upload, displayed an orientation-6 JPEG upright, and verified
photo removal and living-person privacy. Live API checks covered signature tampering,
upload replay, corrupted pixels, nested GPS, citation scan visibility, and a photo
assignment racing with a merge. The disposable Compose test verified the default
profile skips S3, an explicit start without credentials exits, and an authenticated
loopback store denies anonymous reads.

## 2026-11-16 — FT-007 duplicate-person merge

PR #19 adds an owner-only duplicate merge. The owner chooses the surviving record and each conflicting profile value. The server verifies both reviewed versions and moves the references and records the audit entries in one transaction.

**Contract.**

```
POST /api/v1/trees/{treeId}/people/merge   MergePeopleRequest → 200 MergePeopleResponse
```

`MergePeopleRequest` (`:core` `api/MergeDtos.kt`) has `survivorId`, `survivorVersion`,
`retiredId`, `retiredVersion` and `choices`, which maps a `MergeField` name to `SURVIVOR` or
`RETIRED`. The response is `{ survivor: PersonDto, retiredId }`. Checks, in order:
1. The owner write check, before the body is decoded (`403` whatever the body).
2. An undecodable body or missing `choices` is a `400`. So are malformed IDs ("survivorId|retiredId
   must be a UUID", parsed once at the boundary), the same person in any spelling,
   and an unknown field or side (fixed messages, no input echoed).
3. In the transaction: both people in the URL's tree (the generic `404` for a missing or foreign
   ID). Then both versions (`409` stale). Then the choices, which must name exactly the fields that differ
   (`400`). Choices are read only after the versions match, because a changed person changes what they mean.
4. Then the graph and link checks (`409`, below).

**Shared rules (`:core` `merge/PersonMerge.kt`).** The fields are `GIVEN_NAMES`, `SURNAME_PATERNAL`,
`SURNAME_MATERNAL`, `SEX`, `IS_LIVING` and `BIO`. Surnames stay in their two parts and names are
formatted through `PersonNameFormatter`. Null and blank optional text are the same
value. Empty against a value is a difference. `merged` keeps the chosen side's value
exactly as stored and the survivor's value for equal fields. `relationshipConflicts` reads every union with its
child links. It reports partners of each other, parent and child, ancestor and descendant
(BFS upwards, so existing loops terminate), and siblings in one union with different
relations. The server and the web client use the same functions.

**Transaction (`server/.../graph/PersonMergeService.kt`).** One READ COMMITTED transaction:
1. `GraphWriteLock.exclusive(tree)`, a `pg_advisory_xact_lock` keyed from the tree ID.
2. Both people `FOR UPDATE` in UUID order, then the versions and choices. Different `profile_media_id` values were a `409`
   until FT-008 made the photo an explicit `PROFILE_PHOTO` choice (see the FT-008 entry).
3. Every reference, `FOR UPDATE` in a fixed order. This uses the V1–V5 and FT-002 inventory, the same as `RecordDeletion`: unions where either person is
   a partner (by ID), child links of either (by union, child), the retired person's events
   (by ID), memberships of either (by account) and the retired person's person citations (by ID).
4. A `409` that writes nothing: any `relationshipConflicts` result over the whole tree,
   or both people linked to memberships (two accounts can't share one person).
5. Moves, each keeping the record's ID:
   - Union partner positions get `version + 1`; type, dates and links are unchanged.
   - A child link only the retired person had is retargeted with its relation and a fresh V5
     sequence version.
   - A child link both had with the same relation is removed, since it duplicates the survivor's.
   - Events get `version + 1`.
   - The membership's `person_id` changes; status is unchanged and the table has no version.
   - Citations change `target_id` after `CitationRepository.lockTarget` on the survivor (FT-002 lock contract).
6. The survivor's conditional update with the merged values (`version + 1`). Then the
   retired person's conditional delete at its reviewed version, a citation re-check after
   the DELETE as in `RecordDeletion`, and the audit entries.

A foreign-key violation on the person constraints after rollback maps to `409`. It's unreachable while
the retired row is locked, but it means a missed reference can never become a `500`.

**Audit** (same transaction): `PersonMerge` / `survivor:retired` `CREATE` holds the decision (both IDs and
versions, the side kept for every differing field, the survivor's new version). Also:
- `Person` `UPDATE` for the survivor and `Person` `DELETE` for the retired person.
- `Union` `UPDATE` for each moved partner position.
- `UnionChild` `UPDATE` or `DELETE`, under the old `union:retired` key, with union-shaped
  snapshots from one read of the links.
- `Event` `UPDATE` (one place read for both snapshots).
- `Citation` `UPDATE`.
- `Membership` `UPDATE` (`tree:account`, a new server-only snapshot shape).

**Concurrent writers.** Union and child-link creates, union updates and event creates and updates take
`GraphWriteLock` shared as their first statement:
- A writer that started first commits, and the merge then locks and moves its new row.
- A writer that arrives during a merge waits, then resolves the retired person afresh: the usual `404`, not a
  foreign-key `500`.
- No child link or partner change can connect the two people after the ancestry check reads the
  tree, so a merge can't close a loop.
- The writers' own order (advisory lock, then row) matches the merge's, so a union or event update can't deadlock with it.

Citation writers keep their FT-002 lock instead. A writer that locked the retired person first
commits, and its citation is moved. One that comes later waits on the merge's `FOR UPDATE`, then finds
no row (`404`). Updates and deletes of either person wait on the row lock and then fail their
version check (`409`).

**Privacy.** The route is owner-only, and moves never change a union's type, dates or links. FT-066
projections apply to the result unchanged: a living survivor is a placeholder for members,
and their union keeps its type and links without dates. Citations follow `citationsOn`.

**Web client.**
- `FamilyTreeApi.mergePeople`. `Notice.PossibleDuplicates` now carries the created person and each
  match's ID.
- `TreeScreen.merge` (`MergeState`) holds two picks, freshly fetched records, the survivor,
  a chosen person per differing field and the removal confirmation. Changing the survivor clears the confirmation.
  Changing a pick clears everything.
- The owner opens it from "Review merge" on the duplicate notice, the toolbar ("Merge
  duplicates") or the selected person ("Merge with another record"). The UI hides these controls from non-owners
  and the controller refuses to open a merge for them.
- `MergePeoplePane` shows both records' complete values side by side under numbered
  record labels, plain text after `PersonProfile.cleanText` (see the review fixes below).
  Equal fields are shown as kept. A difference, including blank against a value, needs a chip
  choice. The pane previews the formatted name and lists `relationshipConflicts` blockers.
- `submitMerge` checks everything before sending. On success it drops the merge and the duplicate
  notice, selects the survivor, replaces a retired root (the tree route too, so "back"
  works), reloads the tree and opens the survivor's page.
- A `409` reloads both records and the tree, clears the choices and confirmation and shows "changed".
  Other failures keep the review. Results apply only to the same session, tree screen
  and merge. EN and ES strings were added.

**Tests.**
- `core/.../merge/PersonMergeTest` (10): differences (blank against a value, living status), null
  equals blank, exact choice coverage, merged values, refusing incomplete choices, each
  conflict in both directions, and unrelated families and loops elsewhere.
- `server/.../graph/PersonMergeTest`, HTTP through the production module on Testcontainers PostgreSQL 16:
  - The full merge, with upper-case IDs: chosen values, every reference moved with its ID and version, the
    duplicate child link collapsed, the retired person `404`, and eight audit entries with their snapshots.
  - A moved link with a new sequence version, where the old key and version are `404`.
  - A living survivor seen by a member.
  - Non-owner, invitee and other owner `403` for any body.
  - Cross-tree and missing IDs give the same `404`, and neither tree changes.
  - Stale and future versions are `409`.
  - Every `400` case (missing choice, blank against a value, extra field, unknown field or side, same person in two spellings,
    malformed IDs, missing `choices`, undecodable body).
  - Each graph conflict and the two-accounts conflict give `409` with nothing written.
  - A rejected `PersonMerge` audit rolls everything back (`P0001`).
  - Event writer before and during a merge, and citation writer before and after, parked with test-held locks.
  - Two concurrent merges of one duplicate leave one winner.
- `:app:shared` `FamilyTreeControllerTest`:
  - The duplicate notice opens a merge.
  - Validation happens before any request.
  - Success sends one decision, reloads, opens the survivor and fixes the root.
  - A `409` reloads and asks again.
  - Other failures keep the review.
  - The relationship blocker stops the request.
  - Re-picking resets the decisions.
  - Non-owners can't open a merge.
  - A late answer after expiry is dropped.
  - Leaving the tree drops the merge.
- `HttpFamilyTreeApiTest`: merge path, body and `409`.



**Review fixes in PR #19.**
- **Full values before choosing.** The comparison clipped each choice to three lines and
  collapsed whitespace, so two bios with the same opening and different endings looked
  identical. Each differing value is now shown in full above its choice, in the page
  (no dialog or popup, so the browser's canvas controls stay keyboard reachable), as plain
  text after `PersonProfile.cleanText`. Line breaks and inner spacing are kept. If
  two stored values still render the same (they differ only in spacing or in removed
  control characters), a note says so. The choice chips read "Keep record 1's value"
  and "Keep record 2's value".
- **Records with the same name.** The keep controls, column headers and confirmation
  now use numbered labels ("Record 1: Ana", "Record 2: Ana").
- **Accessible confirmation.** The confirmation row is now one `toggleable` element with
  the checkbox role. Its text is the checkbox's accessible name, and clicking the text or
  pressing Space toggles it.
- **Stale reads of the same pair.** The record load was matched only by merge ID and the
  two selected IDs. So A/B, then A/C, then A/B again let a delayed first A/B answer
  overwrite the newer one. Each read now takes a new generation (`MergeState.recordsLoad`),
  and only the latest read may fill the records. The controller regression
  `delayedReadFromTheSamePairCannotOverwriteANewerComparison` holds the first read,
  supplies a newer version for the final comparison and releases the old answer last.
- EN and ES strings were added for the record labels, the keep-value chips and the spacing note.

**Verification.** Gradle passed 59 core tests, 127 PostgreSQL-backed server and
other server tests, and 124 shared tests on each of JVM, JS and Wasm. The Gradle
run skipped the opt-in Keycloak test. Live Ktor, PostgreSQL and Keycloak API
checks covered unauthorized and cross-tree requests, stale versions, audit
rollback, concurrent merges, citation retargeting and late child-link writes.
The English JS and Spanish Wasm builds both completed the merge in a browser.
The browser checks also covered full biography comparisons, explicit choices,
survivor navigation and the duplicate notice with matching names.

## 2026-11-16 — FT-002 citation creation and target-scoped reads

PR #18 adds owner-only citation creation and target-scoped reads using the existing citation table and shared DTOs.

**Review fix (PR #18): private events read as missing.** The first draft answered
`200 []` for an event whose people the caller can't see, but `404` for a missing or
foreign event ID, so an active member could confirm a private event exists from its
ID even though the person-events route omits it. The event listing now returns the
missing-event `404` ("No event with id …") for such an event. A hidden person and a
union with a hidden partner keep their empty list, since those viewers already see
the placeholder and the union's type and links. The same patch removed the
create route's foreign-key fallback for a deleted source: with the source locked
`FOR KEY SHARE` first it can't be reached (the delete-first race still gives `404`
from the lock, the citation-first race `409` on the delete).

**Contract.**

```
POST /api/v1/trees/{treeId}/citations                     CreateCitationRequest → 201 CitationDto
GET  /api/v1/trees/{treeId}/people/{personId}/citations   → List<CitationDto>
GET  /api/v1/trees/{treeId}/events/{eventId}/citations    → List<CitationDto>
GET  /api/v1/trees/{treeId}/unions/{unionId}/citations    → List<CitationDto>
```

- **Create** is owner-only, checked before the body is decoded (`403` whatever the
  body). Then, all `400`: an undecodable body or a missing `confidence` ("Malformed
  request body"); `sourceId` / `targetId` not UUIDs ("… must be a UUID"); a
  `targetType` other than exactly `PERSON`, `EVENT` or `UNION`; a `confidence` outside
  0–3; any non-null `mediaId` (there is no media to resolve it against until FT-008).
  Then, in one READ COMMITTED transaction: lock the source
  `FOR KEY SHARE` by ID and `tree_id` (none → `404` "No source with id …"), lock the
  target the same way in `person`, `event` or `union_record` (none → the same `404` as
  `TreeScopedLookups`, e.g. "No event with id …"), insert, and append one `CREATE`
  audit entry (entity `Citation`, before `null`, after = the returned DTO). Another
  tree's source or target is the same `404` as a missing one. IDs are parsed once into
  typed `Uuid`s (`CitationTargetRef`) and returned canonical.
- **List** is for any active member (`403` otherwise). The path ID is parsed after
  the read check (`400` "personId|eventId|unionId must be a UUID"), then resolved in
  the URL's tree (`404` as above; an event the caller can't see is that same `404`,
  see Privacy). Only same-tree citations on that exact target are returned, ordered
  by ID. There is no tree-wide or per-source citation listing.

**Privacy.** `ViewerPolicy.citationsOn` decides, from the people a fact is about:
the person; a union's partners; an event's person, or its union's partners. If any of
them is hidden from the caller (FT-066: living and not the owner), no citation is
shown: page, note, confidence, source ID and media ID can describe the people
involved. For a person or union the list is empty, as those viewers already see the
placeholder or the union's links. An event with a hidden subject is omitted by every
other route, so its citation route gives exactly the missing-event `404`, and its ID
can't be used to confirm it exists. FT-066's projections are
unchanged: a union with a hidden partner still shows its type and links (dates
hidden), and no existing event or union response gains citation data. The target, its
subjects and its citations are read in one read-only REPEATABLE READ snapshot.

**Concurrency** (FT-001 lock contract, now followed). Both locks are taken before the
insert, in the same transaction as the insert and audit:
- Citation first: a delete of the target or source that arrives later finds no
  citation in its checks, its `DELETE` waits on the writer's lock, and after the
  writer commits it sees the citation (post-DELETE check for person/union/event,
  `citation_source_*` foreign key for a source): `409`, nothing deleted or audited.
- Delete first: the writer's `FOR KEY SHARE` waits on the deleting transaction; once
  it commits the lock finds no row and the create is the generic `404` with no
  citation and no audit entry. While the writer holds the source lock, a source
  delete can't commit first, so the insert's own `citation_source_*` foreign-key
  check never fails and needs no mapping.

**Tests** (`server/.../sources/CitationRoutesTest`, HTTP through the production
`module` and token verifier on Testcontainers PostgreSQL 16; "nothing written" is a
fingerprint of every tenant row):
- The owner cites a person, union and event (including upper-case IDs); the response
  and the listing match, with one `CREATE` audit entry whose after is the DTO.
- A non-owner member gets the citations of a deceased person, a union of deceased
  partners and their events; `[]` for a living person and a union with a living
  partner; and `404` "No event with id …" for an event of either. None of the
  withheld citations' IDs, pages or notes appears
  in any other route they can read (people, person, events, ancestors, descendants,
  unions, graph, sources, places). FT-066 union and event projections are unchanged.
  After the owner marks the person deceased, every citation is visible.
- Review regression (PR #18): for the non-owner member, a living person's event
  (cited) and an event of a union with a living partner (uncited) give the same
  status and body as a random event ID, apart from the ID in the message; the owner
  gets `200` for both. The living person's and the union's lists stay `[]`, and the
  union keeps its type and links without dates.
- Tree B's source, person, event and union in tree A's URL give the same `404` as
  random IDs, on create and on listing; an event ID named as a person is a `404`;
  a tree B citation row naming a tree A person isn't listed. The other tree's owner
  and an invitee get `403`. Nothing is written in either tree.
- Non-owners get `403` for valid, malformed and empty bodies; every malformed field
  and path ID is a `400` with nothing written.
- API-created citations block deleting their person, union, event and source (`409`).
- **Races, both orderings, for person, union, event and source.** Citation first: the
  create is parked on its INSERT by a test-held `SHARE` lock on `citation` while the
  delete waits on its row lock → `201` and `409`. Delete first: the delete is parked
  on its audit INSERT by a `SHARE` lock on `audit_log` while the create waits on
  `FOR KEY SHARE` → `204` and `404`. Waits are confirmed in `pg_stat_activity`.
- A trigger that rejects the citation audit insert rolls the citation back (`P0001`).

**Verification.** The final patch passed 49 core tests, 114 server tests (including
all 9 citation integration tests) and 112 shared JVM tests. The opt-in live Keycloak
test was skipped in the Gradle run. Separate live API checks used Ktor, Keycloak and
PostgreSQL to confirm event privacy, member and owner access, cross-tree isolation,
both orderings of a target delete race, a source delete racing with a citation, and
rollback after a rejected audit entry.

## 2026-11-16 — FT-001 review fix: child-link versions are never reused

**Finding (PR #17, reproduced with disposable Keycloak and PostgreSQL).** A child
link is keyed by union and child. Deleting a link and creating the same key again
gave both incarnations version 1, so a delayed `DELETE` (or `PUT`) carrying the first
link's version changed the replacement and returned success.

**Fix.** `V5__union_child_version_sequence.sql` adds `union_child_version_seq`, set to
start above the highest existing `union_child.version`, and makes it the column
default. `UnionRepository` takes a fresh value from the sequence for every link insert
and for every successful relation update (the conditional `UPDATE … WHERE version = ?`
is unchanged). Existing rows keep their versions; V4 is untouched. Child-link versions
are now opaque change tokens: they increase, can skip numbers (a rolled-back update
uses up a value), and are never issued twice. Clients send back what they read. JSON
without a version still decodes as 1 (`VersionedDtoTest` unchanged). Person, union, event, place and
source keep their per-record increment, since their IDs are never reused.

**Regression coverage.**
- `VersionedDeleteTest`: delete a link, recreate the same key with `STEP`; the new
  version is higher; a `DELETE` and a `PUT` carrying the old version are stale `409`s
  with every row and audit entry unchanged and the replacement still `STEP` at its own
  version, which then deletes. The concurrent-delete and audit-rollback cases now send
  the link's actual version.
- `VersionColumnsMigrationTest`: a V4 link at version 7 keeps it; new links get 8, and
  a deleted and recreated link gets 9.
- `VersionedUpdateTest` reads child-link versions instead of assuming `1` or `+1`
  (the other records still assert `+1`); the "future version" probe is now far above
  any issued value.

**Verification.** The final JVM suites passed with 49 core, 105 server and 112 shared
tests. The opt-in live Keycloak server test was skipped. A separate real Keycloak and
PostgreSQL run verified that recreated child links reject the previous version,
successful deletes write one audit entry, and both concurrent foreign-key references
and citation writers following the target lock contract lead to `409`. A concurrent
event create that lost its place to an earlier delete returned `404`.

## 2026-11-16 — FT-001 completed with versioned deletes

The user decided the delete policy ("Deleting referenced records" in
`concept-architecture.md`): an unreferenced record is deleted, a referenced one is a
`409`. This completes the six delete routes on PR #17. V5 above protects versions
when a child link is recreated.

**Contract.**

```
DELETE /api/v1/trees/{treeId}/people/{personId}?version=N
DELETE /api/v1/trees/{treeId}/unions/{unionId}?version=N
DELETE /api/v1/trees/{treeId}/unions/{unionId}/children/{childId}?version=N
DELETE /api/v1/trees/{treeId}/events/{eventId}?version=N
DELETE /api/v1/trees/{treeId}/places/{placeId}?version=N
DELETE /api/v1/trees/{treeId}/sources/{sourceId}?version=N
```

- `version` is required and given once. `N` is the record's current version as a
  positive decimal integer with no sign, no leading zeros, and a value up to
  9223372036854775807. Anything else (missing, empty, repeated, `0`, `-1`, `01`,
  `1.5`, too large) is `400` "version query parameter must be a single positive
  integer". No request body.
- `204` with an empty body on success.
- Checks in order: the owner write check, before the path ID or `version` is parsed
  (`403` for anyone else, whatever they send). Then path IDs → `400`; the version →
  `400`; the record in the URL's tree → the same generic `404` for a foreign or
  missing ID (a child link not in the union is `404` "No child … in union …"). Then
  the stored version → `409` stale, references → `409` "… is still referenced by
  other records; remove those references first".
- A conflict or any failure writes nothing and no audit entry. A success appends one
  `DELETE` audit entry (actor, the entity's existing type and ID, before = the record
  in its create/update snapshot shape, after = `null`) in the same transaction.
  Earlier audit entries for the record are kept (`audit_log.entity_id` is text, not a
  foreign key). A child link's before is its union with the remaining links, read once
  after the DELETE, plus the removed link.

**Reference inventory** (V1 + V2; since V2 every reference is same-tree):

| Deleted | Blocked by |
| --- | --- |
| person | `union_record.partner1_id` / `partner2_id`, `union_child.child_id`, `event.person_id`, `membership.person_id` (any status); a citation with target `PERSON` |
| union_record | `union_child.union_id`, `event.union_id`; a citation with target `UNION` |
| event | a citation with target `EVENT` |
| place | `event.place_id` |
| source | `citation.source_id` |
| union_child | nothing |

Only references in the same tree count: a citation row in another tree that names the
ID (which V2's preflight rejects as invalid data) neither blocks nor is revealed.
Nothing is cascaded, unlinked or set to null.

**How it holds under concurrency** (`graph/RecordDeletion.kt`). One transaction:
resolve and compare the version, run the reference checks above, then
`DELETE … WHERE id = ? AND tree_id = ? AND version = ?` (0 rows → `409` stale). Then,
for person, union and event, check citations again, then audit.
- **Foreign-key writers.** A writer that inserts a reference holds `FOR KEY SHARE` on
  the target until it commits. The DELETE waits for it, and PostgreSQL then rejects the
  DELETE with `23503`. `RecordDeletion.guarded` catches the exception after the
  transaction has rolled back and maps it to the referenced `409` only when the
  constraint is one that references the deleted table (both the V1 single-column and
  the V2 same-tree constraint names). Every other database error, such as an audit
  failure, propagates unchanged. A writer that comes after the DELETE waits for the
  delete's commit and then fails its own foreign-key check.
- **Citations** have no foreign key. Existing citations are found by the checks before
  and after the DELETE, in the same transaction. **Lock contract for FT-002** (also in
  the decisions table): a citation writer must, in the same transaction as the insert
  or retarget, run
  `SELECT … FROM person|union_record|event WHERE id = ? AND tree_id = ? FOR KEY SHARE`
  and return `404` if no row comes back. Then a concurrent delete's DELETE waits for
  the writer and its post-DELETE check sees the committed citation; a writer that
  arrives later waits for the delete and finds no row. FT-002's implementation wasn't
  changed.
- **Competing updates and deletes** on one row serialize on its row lock. The loser's
  conditional statement no longer matches the version and is a `409`; later requests
  for a deleted record are `404`.

A database-level design (triggers or a citation foreign key per target type) was not
chosen: the polymorphic `target_type`/`target_id` can't carry one foreign key without a
schema change and a backfill of existing citations, which FT-002 can still decide on.

**Tests.** `server/.../graph/VersionedDeleteTest` (HTTP through the
production `module` and token verifier on Testcontainers PostgreSQL 16; "nothing
changed" is a fingerprint of every tenant row, citations and audit entries included):
- Every route deletes an unreferenced record with `204` and an empty body, the row is
  gone, one `DELETE` audit entry has the expected before and a null after, earlier
  entries stay, and the read routes no longer return the record.
- Each kind of reference gives `409` with nothing written: partner 1 only, partner 2
  only, child link, event subject, membership link, cited (living, so private to
  members) person; union with a child, an event or a citation; cited event; place used
  by an event; source with citations.
- Tree B's records give the same `404` body as random IDs on all six routes and leak
  nothing; a tree B citation naming a tree A person doesn't block its deletion.
- A stale (after an update) or future version is `409` with nothing written, the
  current version deletes, and later updates or deletes are `404`.
- A delete and an update from one version, parked behind a test-held row lock, leave
  exactly one winner with matching rows and audit entries. Six concurrent deletes of
  one link give one `204` and one audit entry.
- **Concurrent foreign-key writer race**: an uncommitted insert of an event (for a
  place and for a person) or a child link (for a union) holds its lock while the
  DELETE waits (seen in `pg_stat_activity`); after the writer commits the delete is
  `409`, the record stays and nothing is audited.
- **Citation race under the FT-002 lock contract**: a writer locks an event or person
  `FOR KEY SHARE` and inserts a citation; the parked delete is `409` after the commit.
- A test trigger that rejects `DELETE` audit inserts rolls back all six deletes as a
  database error (`P0001`), not a conflict; after it is dropped the same calls succeed,
  and a referenced person still fails with a `ConflictException`.
- The active non-owner gets `403` with valid, missing, malformed and zero versions and
  malformed path IDs; the invitee and another tree's owner get "Not a member".
- Malformed `version` values, malformed path IDs, missing records and an unlinked child
  are `400` or `404` with nothing written.

**Verification.** The final regression results are recorded in the V5 review entry
above.

## 2026-11-16 — FT-001 staged versioned updates (in progress)

FT-001 stays **In progress**: this stage adds updates and the version strategy only.
Delete routes and deletion semantics are untouched while the product decision on
deleting records that other records reference is pending (now under "Still open" in
`concept-architecture.md`). The changes are uncommitted; one pull request will cover
the whole story.

**Routes** (owner-only, like creates; `200` with the updated record):

```
PUT    /api/v1/trees/{treeId}/people/{personId}                       UpdatePersonRequest     → PersonDto
PUT    /api/v1/trees/{treeId}/unions/{unionId}                        UpdateUnionRequest      → UnionDto
PUT    /api/v1/trees/{treeId}/unions/{unionId}/children/{childId}     UpdateUnionChildRequest → UnionDto
PUT    /api/v1/trees/{treeId}/events/{eventId}                        UpdateEventRequest      → EventDto
PUT    /api/v1/trees/{treeId}/places/{placeId}                        UpdatePlaceRequest      → PlaceDto
PUT    /api/v1/trees/{treeId}/sources/{sourceId}                      UpdateSourceRequest     → SourceDto
```

**Request shapes.** Each update request (in `:core` `api/`) has the matching create
request's fields plus a required `version`; `UpdatePersonRequest` already existed. A
child link is identified by its union and child in the path, so
`UpdateUnionChildRequest` carries only `relation` and `version`. Person updates never
change the ID, tree, creator or profile media.

**Order of checks**, the same as the create routes:
1. Authentication, then `requireTreeWriter` before the path ID or body is read, so a
   non-owner gets `403` for any input, malformed JSON included (FT-068).
2. Path IDs (`parseUuidField`) and field rules (`Validation`, enum names, date order,
   two different partners, exactly one event subject) → structured `400`.
3. Inside one transaction: the record is resolved in the URL's tree (another tree's ID
   is the same generic `404` as a missing one), then the body's references (partners;
   event person, union and place) are parsed and resolved in that tree. A missing
   record therefore stays a `404` even when a body ID is malformed, as with child links.

**Optimistic concurrency.** In the same transaction the service compares the stored
version with the request's, then runs a conditional
`UPDATE … WHERE id = ? AND tree_id = ? AND version = ?` that sets every field and
`version + 1`. No matching row (a concurrent writer committed first) or a different
stored version throws `staleVersion(...)` (a `ConflictException`, mapped to `409` with
"… has been changed since you read it; reload it and try again"). The transaction
rolls back, so neither the record nor the audit log changes. Under PostgreSQL's read
committed isolation, a second writer blocked on the row lock re-checks the version
after the first commits and fails.

**Audit.** Each successful update appends one `UPDATE` entry in the same transaction,
with the actor, the entity's existing type and ID (`Person`, `Union`, `UnionChild` as
`union:child`, `Event`, `Place`, `Source`), and before/after snapshots in the same DTO
shapes as their creation entries. Union snapshots carry the same child list before and
after (child links have their own versions and entries). A child link entry is built
from one read of the union's links, taken after the targeted row is locked, with only
the targeted link swapped between its original and updated value. So a sibling link
committed meanwhile appears identically in both (review finding on draft PR #17: two
separate reads had attributed a sibling's change to the entry). An event that keeps its
place reuses the place read for "before", so a concurrent place edit never appears as
an event change.

**Versions on place and child link (V4).**
`V4__place_and_union_child_versions.sql` adds `version bigint not null default 1` to
`place` and `union_child`. Existing rows start at 1, the value new rows get.
`PlaceDto` and `UnionChildDto` gained `version` with a default of 1 marked
`@EncodeDefault`: responses always include it, JSON without it (from before FT-001)
still decodes, and existing Kotlin call sites compile unchanged. Create request bodies
didn't change. The web client ignores unknown fields, so the extra field is harmless
to it; it doesn't call the update routes yet.

**Tests added.**
- `server/.../graph/VersionedUpdateTest` (HTTP through the production `module` on
  Testcontainers PostgreSQL 16, as in `AuthenticatedAccessTest`):
  - Each route as owner: `200`, version + 1 in the response and the row, one `UPDATE`
    audit whose before is the record as created and whose after is the response.
  - Updates are visible through the person, bundle, events, places and sources reads.
  - Create and list responses carry place and child link versions (1) in the raw JSON;
    create bodies without a version are still accepted.
  - Stale (already used) and unknown (future) versions → `409` on every route, with
    an unchanged fingerprint of every tree row and audit entry.
  - Two writers that read the same version are parked on a test-held row lock until
    both wait in their conditional `UPDATE` (seen in `pg_stat_activity`); after
    release exactly one gets `200` and the other `409`, with one audit entry. A
    burst of six concurrent writers per route also yields one success and one entry.
  - Review regressions under a test-held row lock: child 1's update waits while a
    sibling's relation change commits, and child 1's entry shows the sibling
    unchanged; an event update that keeps its place waits while the place is renamed,
    and its entry shows the same place before and after. Child links are selected by
    child ID, never by position.
  - A test trigger that rejects `UPDATE` audit inserts rolls back all six service
    updates (PostgreSQL `P0001` in the cause chain, no row changed); after the trigger
    is dropped the same calls succeed at the original versions.
  - The active non-owner gets `403` for valid, malformed, version-less and
    malformed-path requests on every route; the invitee and another tree's owner get
    "Not a member"; nothing changes.
  - Tree B's records as targets, and tree B's partners, event person, union and place
    as references, give the same `404` body as random IDs, leak none of tree B's IDs
    or names, and change neither tree.
  - Malformed path and body IDs, unknown enums, blank names and titles, the same
    partner in two spellings, inverted union dates, zero or two event subjects and
    missing versions are structured `400`s. Missing references and an unlinked child
    are `404`s, and a missing record with a malformed body ID stays a `404`. No input
    is echoed and nothing changes.
- `server/.../db/VersionColumnsMigrationTest`: rows written at V3 get version 1 from
  V4 and keep their other columns.
- `core/.../api/VersionedDtoTest`: version-less place and child link JSON decodes,
  the version is encoded even at its default, and every update request needs one.

**Verification.** `:core:jvmTest`, `:server:test` and `:app:shared:jvmTest` passed
with 49, 92 and 112 passing tests respectively. The opt-in Keycloak test was skipped
by the server suite. A separate check with disposable Keycloak and PostgreSQL
confirmed that competing person updates produce one write and one audit entry,
stale and foreign-tree requests change neither, and an audit failure rolls back
the write. Repeating the live sibling-link race confirmed that each audit shows
only the link updated by the request. Delete routes remain pending the policy for
referenced records.

## 2026-11-16 — FT-006 built the person page

Opening a person from the tree (or a direct link or reload of
`#/trees/{treeId}/people/{personId}`) now shows the full person page, laid out from
[the mockup](mockups/person-page.dc.html): a header card, the life story and timeline
on the left, family links on the right. No server code, schema or realm changed; the
page uses only existing routes: the person, the FT-004 bundle (for family links) and
`GET …/people/{personId}/events` (for the timeline, newly added to `FamilyTreeApi`).
Photos (FT-008) and source citations (FT-002) are not shown until their APIs exist;
the header keeps an initials placeholder where the photo goes. (FT-008 has since added
the header photo, and the FT-006 follow-up the read-only citations.)

**Where it lives.** `state/PersonProfile.kt` turns the DTOs into the page model
(header, family links, timeline, life facts) through `Viewer`, so privacy uses the
`:core` `PersonVisibility` rule and names go through `PersonNameFormatter`.
`ui/PersonPage.kt` renders it. `PersonScreen` gained `graph` and `events`.
`FamilyTreeController` has `showInTree()` and `openPerson()`. The platform entry
points didn't change.

**Loading and failures.** The controller loads the tree, then the person, then the
bundle and events side by side. A failed tree or person fills the page with the
localized failure (not found has no retry). A failed family or timeline shows the
failure and a retry inside that section only. Retry fetches just the failed sections.
Results apply only to the same opening of the page in the same session, so a late
response for a previous person is dropped, and an expired session clears the page.

**Privacy and untrusted data.**
- A living person hidden from the caller shows the localized placeholder and "Living
  person · no access". Name parts, initials, bio, life facts and timeline are not
  shown, even if a response carried them. The timeline says details are private
  instead of "no events".
- Partners keep their union type when the partner is private (the decision recorded
  in FT-005). Union dates are shown only when both partners are visible, the same
  rule the server applies.
- Bios, event notes and place names are untrusted. They render only as plain Compose
  `Text`, never as HTML, Markdown or links. Control characters and bidi
  override/isolate marks are removed, line breaks normalized, and blank text treated
  as empty.
- A person, bundle or event from a different tree or ID than the route asked for is
  treated as not found or dropped. Valid UUIDs in the route (dashed or hex-only,
  any case) are canonicalized with Kotlin's `Uuid` parser, matching the canonical IDs
  the server returns; other IDs are kept and compared as typed. A wrong-tree URL
  stops at the tree's `404` and requests nothing else.

**Navigation.** Family links open the relative's page and change the URL, so back
returns to the previous person. "Back to tree" keeps the tree's last view and root
and selects the person. "Show in tree" keeps the view, centres on the person and
selects them. Everything is in the page (no dialogs or popups), as in FT-005.

**Timeline order.** Birth first, death and burial last. Other events are sorted by
their earliest date bound, including years before 1. Undated events come after dated
ones, then by ID.

**EN/ES strings** for the page, event types, date ranges and private or empty states
are in `composeResources/values` and `values-es`.

**Tests added (`:app:shared` commonTest).**
- `PersonProfileTest` (9):
  - Owner header with formatted name, name parts, initials and cleaned bio.
  - A hidden living person stays a placeholder with a private timeline, even when a
    response wrongly carries a bio or events.
  - Deceased people are visible to members.
  - Bio cleaning: markup kept as literal text, control and bidi marks removed.
  - Family: parents with adoption relation, partner with type and dates, children
    with relations, unknown IDs skipped.
  - A private partner keeps the union type without dates (also from the hidden
    person's own page).
  - A bundle from another tree is ignored.
  - Timeline order (including a BC date and undated events), other people's and
    other trees' events dropped, life facts.
  - An empty timeline for a visible person.
- `FamilyTreeControllerTest` (11 more):
  - Reload loads person, family and timeline from the URL.
  - Timeline and family failures stay local; retry refetches only them.
  - A wrong-tree route is not found and requests nothing else.
  - A person record from another tree or with another ID is not shown.
  - Route IDs in another case match canonical records.
  - Opening a relative changes the URL; back returns.
  - "Show in tree" and "Back to tree" keep the view and select the person.
  - A late timeline for an earlier page is discarded.
  - Session expiry drops the page and keeps the route.
- `HttpFamilyTreeApiTest` (1 more): the events route, encoded path ID, and tolerance of
  unknown fields.

**Verification.** The core and server suites passed. All 112 distinct shared tests
passed on JVM, JS and Wasm, and both development bundles built. In Edge with
disposable Keycloak and PostgreSQL, both browser builds opened the profile from
the tree, followed a relative and returned, reopened a compact UUID link, and
reloaded the profile. They displayed and retried a timeline request failure,
ordered an open-ended date by its known bound, rejected a person from a different
tree, and showed the Spanish private placeholder with visible union type and
hidden union dates and personal details.

## 2026-11-15 — FT-005 built the authenticated web workflow and tree views

The web client (Compose for Web, JS and Wasm) now signs in with Keycloak, lists and
creates trees, creates people, links children through unions, and shows the full,
ancestor and descendant views. Selecting a person opens a minimal page for FT-006 to
build out. No server code, schema or realm changed; the client uses only existing
routes.

**Where it lives.** `app/shared` commonMain holds the client: `auth`
(`SessionManager`, PKCE and ID-token claim checks), `client` (`FamilyTreeApi` and its
HTTP implementation, with explicit kotlinx serializers for `:core` DTOs), `navigation`
(hash routes), `tree` (`TreeSlicer`, `TreeLayoutEngine`, `familyOf`), `state`
(`FamilyTreeController`, `AppState`, `Viewer`) and `ui` (Compose screens).
`webMain`, shared by js and wasmJs, adds the `window` bridge (identical `js()` interop
files in `jsMain` and `wasmJsMain`), the Ktor JS engine and `config.json` loading.
`app/webApp` only calls `FamilyTreeWebApp()`. The other platforms keep the starter
`App()`.

**Sign-in.** Authorization code with PKCE S256 against the realm as it is: public
client `family-tree-web`, redirect URI `http://localhost:3000/`, and the FT-067
audience mapper. Web Crypto generates `state`, `nonce` and the verifier and computes
the S256 challenge. The client consumes the `sessionStorage` record once and strips
the fragment callback from the URL. It requires a single matching `state` before the
exchange and checks the returned ID token's issuer, browser client audience, expiry
and nonce before starting the session.
- Tokens are kept in memory only. `sessionStorage` holds a "signed in" flag so a
  reload repeats the request with `prompt=none`. `login_required` there means the
  Keycloak session ended, and the app shows the expired-session message.
- The access token is refreshed up to 30 s before expiry, in the background and before
  calls, and once after an API `401`. Recovering from a rejected token stays within
  the session that sent the original request. A second `401`, a rejected refresh token or an
  elapsed refresh lifetime ends the session. If Keycloak can't be reached, the session
  is kept and the call reports "can't be reached".
- Sign-out clears the tab, then goes to the end-session endpoint with `id_token_hint`.
  The realm has no post-logout redirect URI for this client, so Keycloak shows its own
  page.

**No stale data.** `FamilyTreeController` runs every load in a per-session job. When
the session ends, expires or changes subject, the job is cancelled and the state is
replaced before anything else. Results are applied only for the same session, and for
tree data only while the same tree is open. The UI chooses its screen from the auth
state first, so nothing renders while signed out or redirecting.

**Routing.** The fragment holds the page: `#/trees/{id}?view=ancestors&root={personId}`
and `#/trees/{id}/people/{personId}`. A reload, a bookmark or the back button returns
to the same view. The silent re-sign-in restores the fragment. The dev server
(`app/webApp/webpack.config.d/devServer.js`) serves port 3000 and proxies `/api` to
`:8080`. Production is expected to route `/api` to the server on the web origin too
(README "Running the web client").

**Views.** The full view lays out the FT-004 bundle. The ancestor and descendant views
take their person set from the existing `…/ancestors` and `…/descendants` routes and
cut the matching people and unions out of the bundle (`TreeSlicer`). Descendants also
show each descendant's partners, not those partners' other families. IDs the bundle
doesn't contain are ignored. Slicing only removes people and links, so the server's
union visibility policy carries over: a union with a hidden partner still shows its
links and type without dates. `Viewer` uses `:core` `PersonVisibility` to show hidden
people as the localized private placeholder and `TreePermissions.canWrite` to show the
create controls. Names go through `PersonNameFormatter`.

`TreeLayoutEngine` draws partners side by side, with children hanging from the line
between them:
- A depth-first pass skips child links that close a loop. The canvas reports how many
  it skipped.
- A child of two unions (birth and adoptive) sits below the lower one.
- Partners share a generation, and a person without parents sits just above their
  highest child. When those rules conflict, for example when a partner is also an
  ancestor, plain parent/child generations are used.
- Blocks of partners are ordered by their parents' positions, then again bottom-up by
  their children's.

**Owner actions.** Create a tree, add a person and link a child through a chosen union.
The form shows the parents' existing unions and allows creating another with a selected
type. If creating the union succeeds and linking the child fails, the form points to
that saved union for retry. A `409` shows "already linked". The forms and lists render
in the page to keep Compose's browser accessibility tree in sync. The server's possible
duplicates are listed after a person is created. Errors are
localized by kind; server text is never shown. EN and ES strings are in
`composeResources/values` and `values-es`.

**Tests added (`:app:shared` commonTest).**
- `PkceTest`: RFC 7636 Appendix B challenge and verifier, with the browser digest behind a testable interface.
- `TokenValidationTest`: ID-token claims and trusted configuration URLs.
- `SessionManagerTest` (MockEngine token endpoint):
  - S256 request contents; verifier never in the URL.
  - Code exchange, URL cleanup and in-memory tokens.
  - Forged or replayed state, wrong nonce and failed exchange are rejected.
  - Silent restore and `login_required` on reload.
  - Refresh, rejected refresh, unreachable Keycloak and refresh lifetime.
  - Late refresh and API `401` responses cannot affect a replacement session.
  - Sign-out.
- `HttpFamilyTreeApiTest`:
  - Bearer header and same-origin URL.
  - One retry after a `401`; a second `401` ends the session.
  - Status mapping without server text; encoded path IDs.
- `RouteTest`, `TreeSlicerTest` (including the redacted-union pass-through and `familyOf`) and `TreeLayoutEngineTest`:
  - Centring, spouse generation and a child of two unions.
  - Two- and three-person loops and self-parenting.
  - The partner-is-descendant fallback.
  - Out-of-slice links, remarriage order and determinism.
- `FamilyTreeControllerTest` (fake session and API):
  - Reload restores the route.
  - Expiry and a different subject clear everything; a late response after expiry is discarded.
  - Sign-out.
  - Union reuse or creation, `409`, and validation before requests.
  - Person creation.
  - Person page reload and back.
  - Not found; back-button view change.

**Verification.** `:app:shared:jvmTest`, `:app:shared:jsTest` and
`:app:shared:wasmJsTest` each passed 85 tests. Both development bundles built.
`:core:jvmTest` and `:server:test` passed. In Edge with disposable Keycloak and
PostgreSQL, the JS client signed in, created a tree and people, and saved a child
link through a union that remained in the graph after reload. The full-tree, ancestor
and descendant views rendered the saved relationship. A person's route reopened on
reload and returned to the tree. A tampered callback was rejected before exchange.

## 2026-11-15 — FT-004 added the authenticated whole-tree bundle

`GET /api/v1/trees/{treeId}/graph` returns `TreeGraphDto` with tree ID,
people and unions including child links. It uses the shared viewer policy
and three tree-scoped queries. The bundle and union list use a read-only
`REPEATABLE READ` transaction so visibility and relationship data come from
one snapshot.

**Verification.** `gradlew.bat :core:jvmTest :server:test` passed. The
production-authenticated PostgreSQL tests cover owner completeness, member
redaction with visible union type, denied or cross-tree requests, empty trees,
and a concurrent commit during a bundle read. Removing snapshot isolation
in an isolated copy made the concurrency test expose the newly committed
union in the first response and fail.

## 2026-11-15 — FT-071 corrected uncertain and unsupported date bounds

Date order validation rejects a range only when the earliest possible start
is later than the latest possible end. Reversed or invalid `BET` ranges and
dates outside the PostgreSQL storage bounds keep their display text with no
sortable dates. Approximate dates keep their bounds only when the expanded
window fits the same range.

The server binds date-only values as PostgreSQL `date` objects and reads them
as `LocalDate`. This avoids the legacy JDBC calendar shift and pgjdbc's
early-date clamp. Existing stored bounds are read as stored.

**Verification.** `gradlew.bat :core:jvmTest :server:test` passed, including
English and Spanish date parsing and an authenticated API regression checking
raw PostgreSQL bounds. An independent live API probe with disposable Keycloak
and PostgreSQL verified both exact storage boundaries, text-only unsupported
and reversed ranges, and overlapping union dates.

## 2026-11-15 — FT-070 returned structured client errors

Every path and request-body UUID goes through `parseUuidField` / `parseOptionalUuidField`
(`server/errors/UuidFields.kt`), which return `kotlin.uuid.Uuid` and turn a malformed
value into a `400` `ApiErrorResponse` naming the field (`"childId must be a UUID"`)
without echoing the input. Routes keep wrapping the raw path text in `TreeId`,
`PersonId` and `UnionId`; each path ID is validated where it is first converted:
`TreeService.loadTreeAndMembership` for `treeId` (every tree-scoped route goes through
it first), the person reads in `PersonService` and `EventService` for `personId`, and
`UnionService.addChild` for `unionId`. The wrappers, PostgreSQL `uuid` columns and the
JSON wire format are unchanged. Union and event services parse body IDs once and reuse the
`Uuid` for the same-partner comparison (two spellings of one ID are rejected),
tree-scoped lookups and inserts.

Preserved behavior: a well-formed missing or foreign ID is still the generic `404`; a
child link to a missing union is a `404` even when `childId` is malformed, because the
union is resolved before the child ID is parsed (PR #3); and POST routes still check
the writer before decoding the body or parsing the union path ID, so a non-owner gets
`403` whatever they send (FT-068).

`StatusPagesConfig` adds `ConflictException` → `409` and Ktor's `BadRequestException`
(malformed JSON, missing field, wrong JSON type) → `400` with the fixed message
`Malformed request body`. There is no global `IllegalArgumentException` handler;
`PersonService` now raises `ValidationException` for an unknown `sex`, like the other
enum fields. An unsupported content type stays Ktor's `415`.

`UnionService.addChild` runs its write transaction in `insertChild` and, after that
transaction has rolled back, maps only a PostgreSQL unique violation (SQLSTATE `23505`)
on `union_child_pkey` to `409` (`This person is already a child of union …`). Other
database errors still propagate, and no database text reaches the response.

New HTTP cases in `AuthenticatedAccessTest` (production verifier, test-signed JWTs,
Testcontainers PostgreSQL): a table of malformed path/body IDs, unknown enum values and
undecodable bodies, all `400` with no changes; `415` for `text/plain`; valid missing
IDs as `404`, including the missing-union-before-malformed-child order; non-owner `403`
before ID/enum validation; same partner in two spellings; repeated child links (same
and upper-case spellings of union and child, different relation) as `409`; and 8
concurrent duplicate link requests yielding one `201`, one link and one audit row.

**Verification.** `gradlew.bat :core:jvmTest :server:test` passed, including all 21 production-authenticated HTTP tests against disposable PostgreSQL. Eight concurrent duplicate requests produced one `201`, seven `409` responses, one child link, and one audit entry.

## 2026-11-15 — FT-069 made place creation and auditing atomic

`PlaceService.createPlace` now inserts the place and appends its audit entry in one
Exposed transaction. The entry records the tree, actor, place ID, `CREATE`, a null
before snapshot, and the created `PlaceDto` encoded with `AuditJson`. Person, union,
child link, event, source, and tree creation already audit inside their write
transaction; their behavior is unchanged.

`PlaceAuditTest` (Testcontainers PostgreSQL) checks exactly one matching audit
snapshot per created place, that blank-name and non-member requests add neither a
place nor an audit row, and that a test-only trigger failing the `Place` audit insert
rolls the place back.

**Verification.** `gradlew.bat :core:jvmTest :server:test` passed, including all three PostgreSQL place audit tests. The rollback test confirmed SQLSTATE `P0001` from the audit trigger and unchanged place and audit counts.

## 2026-11-15 — FT-060 kept private data out of routine server logs

Logback defaults to `INFO` and retains the existing request status lines.
Set `FAMILY_TREE_LOG_LEVEL=DEBUG` or `TRACE` for one local debugging process.

**Verification.** `gradlew.bat :core:jvmTest :server:test` passed. With disposable
Keycloak and PostgreSQL, person, place and event writes returned `201`. Default logs
included the request status without the supplied names, dates, places, notes, or
bearer token. A second process with `FAMILY_TREE_LOG_LEVEL=TRACE` emitted verbose logs.

## 2026-11-15 — FT-072 added authenticated HTTP regressions and a pull request CI gate

**`AuthenticatedAccessTest` (14, `:server`).** It runs the production `module` and
verifier against a disposable PostgreSQL 16 container migrated by Flyway. Every request
carries an RS256 access token signed by a run-only key that `TestJwks` serves over
loopback, so the verifier fetches keys from a JWKS endpoint as it would from Keycloak.
Each actor has a fixed issuer and a stable subject, so it resolves to the same account
on every request (FT-003). Both trees are seeded through the API by their owners:
owner A's three-generation family with two living people, and owner B's tree. An active
non-owner (`relative`) and an `INVITED` account are added to tree A directly, since
there is no invitation route yet.
- **FT-065 tenant isolation.**
  - Owner A reading a tree-B person (detail, ancestors, descendants, events) gets the
    same `404` body as for a missing ID, with no tree-B data.
  - Owner A's people, union, place, source and event lists contain only tree A.
  - Tree B's routes are `403` "Not a member" for owner A. A missing tree is `404`.
  - Owner A's writes into tree B are `403`, and nothing changes.
  - Owner A's writes in tree A that reference a tree-B row return the same `404` body
    as a missing ID, with no rows or audit entries added in either tree. Covered:
    either union partner, the union or child of a child link, and an event's person,
    union or place.
- **FT-066 living-person privacy.**
  - The owner sees living people, their event date, place and notes, and union dates.
  - The member sees placeholders in the list, detail, ancestor and descendant views,
    with deceased people in full.
  - The member gets an empty event list for a living person, and still gets a deceased
    person's events.
  - On a union with a living partner, the member sees the type (`MARRIED`), both
    partner links and the child, without start or end dates. The deceased
    grandparents' union keeps its date.
  - A member's create with a known hidden name is `403` and writes nothing. The owner
    gets the real duplicate match.
  - Leak checks mask UUIDs before searching response bodies for names, years and
    notes, so a year can't match inside a random ID.
- **FT-068 membership and owner-only writes.**
  - The invitee doesn't see tree A and gets `403` "Not a member" for every read and
    write route.
  - The active non-owner lists tree A, and every read route returns `200`.
  - Every write by the non-owner is `403` "Only the tree owner…", for valid and
    malformed bodies alike, and nothing changes.
  - The owner's write succeeds with exactly one audit entry in tree A and nothing in
    tree B.

The KDoc in `TenantIsolationTest` and `MembershipAccessTest` now points to this suite
instead of saying the HTTP cases are FT-072's scope.

**CI.** `.github/workflows/ci.yml` runs on every pull request to `main`, with no path
filters or job conditions. Its job is named `Core and server tests`. It runs
`bash ./gradlew --no-daemon --stacktrace :core:jvmTest :server:test` on `ubuntu-24.04`
(Docker Engine for Testcontainers) with Azul JDK 21, which matches
`gradle/gradle-daemon-jvm.properties`. The token is `contents: read`, checkout doesn't
keep credentials, and `actions/checkout` and `actions/setup-java` are pinned to commit
SHAs. `KeycloakBrowserTokenTest` stays opt-in (`-PkeycloakIt=true`), so CI skips it.
The FT-003, FT-067, graph and service-level suites run unchanged in the same job.

**Verification.** `gradlew.bat :core:jvmTest :server:test` passed 32 core and 63
server tests on Windows, with the opt-in live Keycloak suite skipped. Both workflow
action pins match their upstream release tags. In the isolated draft
[GitHub Actions run](https://github.com/jlvarona/family-tree/actions/runs/43763571952),
temporarily removing the person lookup's tree filter failed six tenant-isolation
tests, including two production-authenticated HTTP tests. The filter was restored.
The [main ruleset](https://github.com/jlvarona/family-tree/rules/27332094) requires
`Core and server tests` from GitHub Actions on the latest code before merge.

## 2026-11-15 — FT-003 bound accounts to the OIDC issuer and subject

**Lookup.** `configureOidc` now also requires a non-blank `iss` and `sub`.
`currentAccount()`, which every route uses (including `GET /me`), builds an
`OidcIdentity` from the verified token and calls
`AccountRepository.getOrCreateByIdentity`. That runs in one READ COMMITTED
transaction: `insert … on conflict (oidc_issuer, oidc_subject) do nothing`, an email
refresh that writes only when the address changed, then a select by the pair.
Parallel first logins race on the unique key: the losing insert waits, then does
nothing, and every caller reads the same row. `findByEmail` and the email-keyed
`insert` are gone, so no code path looks an account up by email.

**Migration `V3__account_oidc_identity.sql`.**
- Adds `oidc_issuer`/`oidc_subject` to `account`: both or neither set, non-blank,
  `unique (oidc_issuer, oidc_subject)`. A trigger rejects changing a binding once set.
- Drops `account_email_key`, so a reclaimed or shared address can belong to several
  identities.
- Leaves existing rows unbound with their IDs unchanged, so every foreign key still
  points at the same account. Nothing links them by email.
- Adds `unbound_legacy_account` (a view listing them with owned trees, memberships,
  people created and audit entries) and `resolve_legacy_account(account, issuer,
  subject, evidence, replace_unused_account)`. The function binds one account and
  records it in the new `account_identity_resolution` table. It fails without
  changes on missing arguments or evidence, an unknown account, an account bound to
  another identity, or an identity that belongs to another account. The one
  exception is an empty account created by an early login, which it replaces only
  when asked explicitly. Re-running the same mapping is a no-op. README "Resolving
  legacy accounts" has the operator steps.

**Tests.**
- `AccountIdentityTest` (5, `:server`), through the production module and verifier
  with `TestJwks`:
  - 24 parallel first `GET /me` requests return one account ID, with one row.
  - Eight threads released by a barrier race `getOrCreateByIdentity` in PostgreSQL
    and get one account.
  - An email change keeps the account ID, the new address is stored, and the tree
    still lists, reads and accepts writes.
  - Another subject using the former or the current email gets a new account, sees
    no trees, gets `403` on the tree's read and write, and gains no membership.
  - The same subject from another issuer is a different account.
- `LegacyAccountBackfillTest` (5, `:server`) seeds each fresh database under V2
  (legacy owner and member, a tree, a person, memberships and an audit entry), then
  runs the production `DatabaseConfig.migrate`:
  - IDs and every foreign key are preserved, the rows are unbound, and the view
    lists them with correct counts.
  - A login with the legacy owner's email gets a new, empty account and `403`.
  - Resolving (twice) restores the legacy account ID through `/me` with the tree,
    and records the evidence.
  - Conflicting mappings, missing evidence or subject, an unknown account, a direct
    update of a binding, and replacing an account that owns a tree all fail with
    nothing changed.
  - An empty account created by an early login is replaced only with the explicit
    flag, and its ID is recorded.
- Existing suites now create accounts with an identity. `MembershipAccessTest`'s
  HMAC tokens carry an issuer, and `TreeScopedMigrationTest` targets V2 explicitly.

**Verification.** On Windows with Docker Engine 29.7.2 and PostgreSQL 16,
`gradlew.bat :core:jvmTest :server:test -PkeycloakIt=true` passed 32 core
tests and 51 server tests, including both live Keycloak cases. The legacy
migration tests confirm that both false and SQL NULL refuse an account
replacement and leave the account rows and resolution audit unchanged.

## 2026-11-15 — FT-067 required the API audience on Keycloak access tokens

**Verifier.** `AuthConfig.configureOidc` still checks the JWKS signature, issuer and
time claims (5 s leeway), and now also requires:
- `aud` to contain `OidcSettings.audience` (`OIDC_AUDIENCE`, default
  `family-tree-server`, the realm's resource-server client);
- `typ` = `Bearer`, Keycloak's marker for access tokens, so ID tokens (`ID`) and
  refresh tokens (`Refresh`) are rejected even if their audience matched;
- a usable `exp`. java-jwt compares `exp` (with the leeway) only when it decodes to a
  timestamp, and its presence check accepts `"exp": null`, so `validate` also requires
  `expiresAtAsInstant` to be set.

A blank issuer or audience fails at startup. `Application.module` takes the
`OidcSettings`, so tests can point the production module at a test JWKS. The default
JWKS URI is now derived from the configured issuer, not only from the env var.

**Realm.** `ops/keycloak/realm-export.json` gives `family-tree-web` an
`oidc-audience-mapper` (`family-tree-api-audience`) that adds `family-tree-server` to
access tokens and introspection, not ID tokens. `--import-realm` skips existing realms,
so the README gives two ways to update a local Keycloak: recreate the container, or
add the mapper with `kcadm.sh` (or the admin console).

**Tests.**
- `OidcAccessTokenTest` (14, `:server`) runs the real `module` against a
  disposable Postgres. `TestJwks` serves a run-only RSA key over loopback HTTP, so the
  production `JwkProvider` fetches it as it would Keycloak's certs endpoint.
  - `200` on `GET /api/v1/me`: an access token with `aud` `[family-tree-server,
    account]`, and one with a single string audience.
  - `401`: missing audience, wrong audience, ID token (with the client audience and
    with the API audience), no `typ`, expired, no `exp`, `exp` null, `exp`
    non-numeric, wrong issuer, and a token
    signed by an unknown key under the right `kid`.
  - A custom audience is honoured, and a blank audience is a configuration error.
- `KeycloakBrowserTokenTest` (opt-in, `-PkeycloakIt=true`) starts Keycloak 26 with
  the repo realm and a Postgres, both on Testcontainers' random ports. It signs the dev
  user in to `family-tree-web` with authorization code + PKCE and calls the API, with
  issuer, JWKS URI and audience set explicitly so `OIDC_*` variables can't redirect it: the
  access token gets `200`, the ID token from the same sign-in gets `401`, and an
  `admin-cli` access token without the API audience gets `401`.

**Verification.** On Windows with Docker Engine 29.7.2, PostgreSQL 16 and Keycloak
26.0, `gradlew.bat :core:jvmTest :server:test -PkeycloakIt=true` passed 32 core
tests and 41 server tests, including both live Keycloak cases. An independent live
API check also returned `200` for a `family-tree-web` access token issued through
authorization code + PKCE and `401` for the corresponding ID token. The README's
in-place `kcadm.sh` commands were verified against a disposable pre-FT-067 realm:
the added mapper put the API audience in new access tokens only.

## 2026-11-15 — FT-066 applied living-person privacy across API responses

**Shared rule in `:core`.** New `permissions/PersonVisibility.canSeeDetails`: the
tree owner sees everyone; other active members see deceased people in full and
living people as a placeholder. FT-013 will add grants to this rule.

**One projection on the server.** New `graph/ViewerPolicy`, built per request from
the tree and the caller, is the only place responses are shaped for privacy. The
person list, detail, ancestors, descendants, person events, union list and
duplicate candidates all go through it. The old per-service `toViewerDto` and the
`redacted()` in `PersonMapping` are gone. For a person hidden from the caller:
- **Person:** a placeholder keeps the ID, tree, `isLiving` and version so the tree
  still renders. The name becomes `"Private"`, sex `UNKNOWN`, and surnames, bio and
  profile media are removed. Hiding sex is new; FT-098 kept it.
- **Events:** `GET …/people/{id}/events` returns an empty list (no dates, places or
  notes). The person still resolves, since their placeholder is visible.
- **Unions:** a union with a hidden partner keeps its partner and child links and
  its type, but loses its start and end dates. A hidden child doesn't hide the
  parents' union dates.
- **Duplicates:** hidden people are dropped before scoring, so neither a placeholder
  nor a score can point at a private identity. In Phase 1 only the owner can create
  people (FT-068), so this matters once FT-012 lets other members write.

Write responses (create union, child link, event) are owner-only and unchanged.
Not covered: the place list still lists every place in the tree, including one used
only by a hidden person's event. A place name is not tied to a person in that
response.

**Verification.** `gradlew.bat :core:jvmTest :server:test` passed on Windows, Docker
Engine 29.7.2, PostgreSQL 16. `:core` has 32 tests and `:server` has 25.
- `PersonVisibilityTest` (2, `:core`): the owner sees living and deceased people; a
  member sees only the deceased.
- `LivingPrivacyTest` (6, `:server`), on a three-generation family with two living
  people:
  - The owner sees full names, bio, sex, event date/place/notes and union dates.
  - A member sees placeholders for living people in the list and detail, and
    deceased people in full.
  - Ancestor and descendant views return the same people, with placeholders.
  - A member gets no events for a living person, and does get the deceased
    partner's events.
  - A union with a living partner keeps its links but has no dates; the
    grandparents' union keeps its date even though their child is living.
  - Duplicates: at the policy boundary, a known hidden name yields no candidate for
    a member, a visible near-match still does, and the owner gets the real match.
    Through the service, the member gets `403` (FT-068) and the owner sees the
    real match.
- Disabling the union-date, events and duplicate filters makes the three matching
  `LivingPrivacyTest` cases fail.
- Every other suite still passes.

## 2026-11-14 — FT-068 required active membership and owner-only writes

**Shared policy in `:core`.** New `permissions/TreePermissions`: `canRead` needs an
`ACTIVE` membership for the caller in that tree; `canWrite` also needs the caller to
be the tree owner. This is the Phase 1 policy until FT-012 (grants) and FT-014
(proposals) widen writes for other members. Clients can use the same functions to
hide edit controls.

**Server.** `TreeService.getTreeForMember` is split into `getTreeForReader` and
`getTreeForWriter`. Both load the tree and the caller's membership row
(`MembershipRepository.find`) in one transaction and apply `TreePermissions`. A
missing tree is a `404`. No membership, or only an invitation, is a `403` "Not a
member of tree …". An active non-owner attempting a write is a `403` "Only the tree
owner can make changes to tree …". `TreeRepository.listForAccount` now lists only
trees with an `ACTIVE` membership, so an invited account doesn't see the tree. Every
current mutation (create person, union, child link, event, place and source) checks
write access before touching the request: the POST route calls `getTreeForWriter`
before decoding the JSON body, and the service calls it again before validating
fields, so direct service callers are covered too. A non-owner gets `403` even for
malformed JSON. All read routes, including `GET /trees/{treeId}`, call
`getTreeForReader`. Tree creation is unchanged: it still inserts the caller's
`ACTIVE` owner membership in the same transaction.

**Verification.** `gradlew.bat :core:jvmTest :server:test` passed on Windows, Docker
Engine 29.7.2, PostgreSQL 16. `:core` has 30 tests and `:server` has 19.
- `TreePermissionsTest` (6, `:core`): active owner, active non-owner, invited
  account, invited owner, no membership, and a membership for another tree or account.
- `MembershipAccessTest` (6, `:server`):
  - An invited account doesn't see the tree in its list, and every read and every
    mutation is rejected with "Not a member".
  - An active non-owner can use every read and sees the expected people and ancestors.
  - Every mutation from an active non-owner is a `403`, and the per-tree row counts
    of graph tables, `membership` and `audit_log` don't change.
  - The write check runs before body validation: a blank name or an unknown source
    type still gets `403`, not `400`.
  - Over HTTP, every POST route returns `403` to a non-owner sending malformed JSON,
    and `400` to the owner sending the same body; nothing is written. This test uses
    a test-only HMAC JWT provider under the production provider name.
  - The owner can still read and create.
- `TenantIsolationTest`, `TreeScopedMigrationTest`, `GraphIntegrationTest` and
  `ApplicationTest` still pass.

Dropping the owner condition from `canWrite` makes two `MembershipAccessTest` cases
fail; removing the route-level check from the person POST makes the HTTP case
fail. There is no invitation route yet, so the tests insert `INVITED` and `ACTIVE`
memberships directly. Running these cases through the production JWT verifier with
test-signed Keycloak-shaped tokens remains FT-072's scope.

## 2026-11-14 — FT-065 enforced tenant isolation in the graph API and PostgreSQL

**Service and repository layer.** Every graph and source repository lookup now takes
the tree ID (`findById(treeId, id)`, `childrenOf(treeId, unionId)`,
`listByPerson(treeId, personId)`). Writes resolve each referenced person, union and
place in the caller's tree through `graph/TreeScopedLookups` before inserting: union
partners, union and child for child links, and an event's person or union and place.
An ID from another tree gets the same `404` and message as an ID that doesn't exist.
Reading a person from another tree used to fail an `IllegalArgumentException` check
(an unmapped `500`); it is now a `404`. Ancestor/descendant/event reads return `404`
for an anchor outside the tree instead of an empty list. The recursive ancestor and
descendant CTEs filter by `tree_id` on the anchor, every join and every recursive step.

**Migration `V2__tree_scoped_references.sql`.** A preflight `DO` block checks
existing data for cross-tree union partners, child links, event subjects/places,
membership-linked people, and citations whose target is missing or in another tree
than the source. It raises one error listing up to 20 offending IDs per check, and
the transaction rolls back with nothing changed. Then V2 adds `tree_id` to
`union_child` and `citation` (backfilled from the union/source, `not null`, indexed),
unique `(id, tree_id)` keys on `person`, `union_record`, `place` and `source`, and
composite same-tree foreign keys on every reference listed above. The polymorphic
citation target still has no foreign key; FT-002 validates it in the application.
Exposed mappings gained the two new columns.

**Verification.** `gradlew.bat :server:test` passed 13 tests on Windows, Docker
Engine 29.7.2, PostgreSQL 16:
- `TenantIsolationTest` (8): cross-tree reads and writes return `404` with the same
  message as a missing ID; rejected writes leave per-tree row counts of every graph
  table and `audit_log` unchanged; tree-wide lists contain only the caller's tree;
  same-tree unions, child links, events with places and ancestor/descendant queries
  still work. One direct cross-tree insert per same-tree foreign key (all nine,
  including the second partner and a foreign child in a same-tree union) fails with
  SQLSTATE `23503`, and the test asserts the name of the constraint that rejected it.
  Removing the partner-2 and child constraints from V2 makes that test fail. A child
  link to a missing union stays a `404` even when the child ID is malformed.
- `TreeScopedMigrationTest` (2): migrates fresh databases to V1, plants historical
  rows, then runs V2. Bad rows stop the migration with each offending ID named and no
  V2 column created; consistent rows are backfilled.
- `GraphIntegrationTest` and `ApplicationTest` still pass.

The local dev database (shared Postgres instance) was checked read-only before
merging: no cross-tree rows and no citations, so V2 applies cleanly on next start.
The authenticated HTTP versions of these cases remain FT-072's scope.

**Local Gradle fix.** Gradle's earlier failures on this machine came from AVG
Antivirus's HTTPS scanning: it re-signs TLS traffic with "AVG Web/Mail Shield Root",
which Windows trusts and Java doesn't (`PKIX path building failed`), leaving partial
entries in the Gradle cache. Running with
`JAVA_TOOL_OPTIONS=-Djavax.net.ssl.trustStoreType=Windows-ROOT` and one
`--refresh-dependencies` fixed it without changing any repository or user settings.
The README's test section records the workaround.

## 2026-11-14 — FT-063 restored the PostgreSQL integration test

Testcontainers 1.21.0 failed Docker discovery with HTTP 400 on Docker Engine
29.7.2 (minimum API 1.40). Upgraded the existing JUnit 4 setup to
[Testcontainers 1.21.4](https://github.com/testcontainers/testcontainers-java/releases/tag/1.21.4).
`GraphIntegrationTest` closes its Hikari connection pool in JUnit teardown.
The class rule manages the disposable PostgreSQL container and surfaces startup
failures as test failures.

The filtered `:server:test --tests "*GraphIntegrationTest"` and the full
`:server:test` both passed on Windows with Engine 29.7.2 and PostgreSQL 16.8.
The test report confirms Flyway applied `V1__init.sql` to the fresh database,
the ancestor/descendant assertions ran, and the connection pool shut down.
The local Gradle run used a shorter JVM socket temp path and an offline repository
with Maven Central artifacts to work around environment-specific Gradle errors.
The README records the standard Windows and Linux commands.
The repository guidance now asks agents to review affected documentation before
committing changes. The architecture docs reflect the selected server stack and
link to the test instructions.

## 2026-11-14 — Review of the Phase 1 foundation

Reviewed the backlog against the current code. The server create/read routes, core
helpers, and local development stack are in place. The desktop greeting build repair
is recorded as FT-100 (`44d6653`). The Compose clients still show the starter UI.

The review found cross-tree access through event and relationship IDs, living-person
details outside the redacted person routes, authorization based on inactive memberships,
and a missing audit entry for place creation. The backlog now gives these gaps explicit
stories alongside the identity, API validation, logging, and CI work. No implementation
changed in this session.

Gradle failed to connect to its daemon over loopback. Running existing compiled tests
directly with JUnit passed 24 core, 2 shared, and 2 Ktor tests. Direct checks reproduced
the overlapping and inverted date range issues in FT-071. Docker returned HTTP 400 to
Testcontainers during setup, so the PostgreSQL suite did not execute. The access-control
findings came from source inspection.

## 2026-11-13 — Phase 1 "Foundations": server scaffold, persistence, auth, graph API

**Starting point:** a fresh Kotlin Multiplatform wizard template. `core/`, `server/`,
`app/*` held only `Greeting*`/`Platform*` placeholders; no git repository; no business
code anywhere.

**Ending point:** a working Ktor server backed by real PostgreSQL and real Keycloak
OIDC, implementing the Phase 1 roadmap slice (accounts, trees, people, unions, events,
sources; ancestor/descendant graph queries), verified end-to-end against the actual
running stack, with two real bugs found and fixed along the way.

### 1. Decisions resolved

Two items were listed as "Still open" in `concept-architecture.md`. Both had to be
settled before anything could be scaffolded, so they were asked up front rather than
guessed:

| Decision | Choice | Why |
| --- | --- | --- |
| Auth provider | **Keycloak**, self-hosted | Full control, no AWS lock-in to start; runs in `docker-compose` for local dev running the *real* authorization-code/password flow, not a bypass login, so dev and prod exercise the same code path. OIDC discovery keeps swapping providers later a config change, not a rewrite. |
| Persistence library | **Exposed** (+ Flyway for migrations) | JetBrains' own Kotlin SQL library — idiomatic DSL, good coroutine story, lighter setup than jOOQ's codegen for this stage. |

Both are now recorded in `concept-architecture.md`'s decisions table.

### 2. `:core` — domain model, DTOs, shared logic (no I/O)

Per `AGENTS.md`'s "Where code goes" table, everything here is pure Kotlin, unit-tested,
usable from both the server and (eventually) the Compose clients.

- **`domain/`** — `Account`, `Tree`, `Membership`, `Person`, `Union` / `UnionChild`,
  `Event`, `Place`, `Source` / `Citation`, `AuditLog`, `Branch`. Every id is a typed
  wrapper (`PersonId`, `TreeId`, ...) around a `String` so a `PersonId` can never be
  passed where a `TreeId` is expected — the compiler catches it instead of a runtime
  cross-tenant bug.
- **`format/GedcomDateParser`** — parses what a researcher actually types ("abt 1890",
  "bef 12 Mar 1901", "bet 1880 and 1885", plain years/months/dates, English *and*
  Spanish month abbreviations) into a `GedcomDate` carrying both the original display
  text and a sortable `(earliest, latest)` range. It is designed to preserve free text
  without bounds when parsing fails. Bounds are kept only inside the PostgreSQL
  `date` range (24 Nov 4714 BC / ISO -4713-11-24 to 31 Dec 5874897); a date or
  widened "about" window outside it, or a `BET` range with a reversed or invalid
  endpoint, keeps its text with no bounds (FT-071).
- **`format/PersonNameFormatter`** — given names + two surnames → display string / sort
  key. Nothing formats a name by string concatenation anywhere else.
- **`format/DuplicatePersonScorer`** — fuzzy name/date/parent match (0–100) backing the
  MVP's "might be a duplicate" warning on person creation. Uses a character-bigram Dice
  coefficient plus a diacritic fold (see the bug below) rather than pulling in a fuzzy
  matching library.
- **`validation/Validation`** — shared field rules (blank checks, email format, date
  ordering, confidence range) so server and future client forms reject the same input
  the same way.
- **`api/`** — `@Serializable` DTOs and request/response types for all of the above,
  plus `GedcomDate` ↔ `GedcomDateDto` mapping.
- **23 unit tests** across all of the above (`core/src/commonTest`).

### 3. `:server` — Ktor, Postgres, Keycloak

New packages under `com.moxietech.family_tree.server.<feature>`, each with
`routes` / `service` / `repository` per `AGENTS.md`:

| Package | Owns |
| --- | --- |
| `config` | `DatabaseConfig` (HikariCP DataSource, Flyway migration runner, Exposed `Database.connect`), `AuthConfig` (Ktor JWT auth provider verifying against Keycloak's live JWKS endpoint), `StatusPagesConfig` (maps `ValidationException`/`NotFoundException`/`ForbiddenException` to 400/404/403 JSON bodies) |
| `db` | Exposed `Table` objects mirroring the Flyway migration exactly; `GedcomDateColumnType` for date-bound columns (written as PostgreSQL date text in a `PGobject`, read as `LocalDate`; no `java.sql.Date`) |
| `identity` | Just-in-time `Account` provisioning from the verified JWT (`GET /api/v1/me`) |
| `trees` | Create/list/get `Tree`; seeds an owner `Membership` row on creation |
| `graph` | `Person` (create + duplicate check, list, get, ancestors, descendants), `Union` + `UnionChild`, `Event`, `Place` |
| `sources` | `Source` create/list (`Citation` is modeled in the schema but has no routes yet — see "Not built") |
| `collaboration` | `AuditLogRepository.append(...)` and `AuditJson` for transactional snapshots, including place creation (FT-069). |
| `errors` | `ValidationException` / `NotFoundException` / `ForbiddenException` — the vocabulary every service throws, mapped centrally by `StatusPagesConfig` |

**Routes implemented** (all under `/api/v1` and require authentication):

```
GET    /api/v1/me
POST   /api/v1/trees
GET    /api/v1/trees
GET    /api/v1/trees/{treeId}
POST   /api/v1/trees/{treeId}/people
GET    /api/v1/trees/{treeId}/people
GET    /api/v1/trees/{treeId}/people/{personId}
GET    /api/v1/trees/{treeId}/people/{personId}/ancestors
GET    /api/v1/trees/{treeId}/people/{personId}/descendants
GET    /api/v1/trees/{treeId}/people/{personId}/events
POST   /api/v1/trees/{treeId}/unions
GET    /api/v1/trees/{treeId}/unions
POST   /api/v1/trees/{treeId}/unions/{unionId}/children
POST   /api/v1/trees/{treeId}/events
POST   /api/v1/trees/{treeId}/places
GET    /api/v1/trees/{treeId}/places
POST   /api/v1/trees/{treeId}/sources
GET    /api/v1/trees/{treeId}/sources
GET    /api/v1/trees/{treeId}/graph        (FT-004: whole-tree bundle, people + unions with children)
```

**Authorization**, for now: routes resolve the caller's `Account` from the JWT.
Tree-specific operations check for a membership row for the URL tree. The people list,
detail, and branch routes redact a living person's name, bio, and profile media for
non-owners. FT-065, FT-066, and FT-068 cover the gaps in resource scoping, privacy
across responses, and membership checks. *(Since FT-068, reads need an `ACTIVE`
membership and writes need the active tree owner; see that session entry. Since FT-066, one `ViewerPolicy` shapes every person, union, event and duplicate
response for living-person privacy.)*

**Multi-table writes are one transaction** (e.g. create tree → insert owner membership
→ append audit entry): the service layer opens one Exposed `transaction { }` and the
repository calls inside it share it rather than opening their own.

### 4. Local dev environment

- `docker-compose.yml` — Postgres 16 + Keycloak 26, both exposing the same protocols
  production will use (real Postgres wire protocol, real OIDC authorization-code flow).
- `ops/keycloak/realm-export.json` — a seeded `family-tree` realm with a public
  `family-tree-web` client and a confidential `family-tree-server` resource-server
  client, plus one dev user, imported automatically on container start.

### 5. Verification

Beyond the 23 `:core` unit tests and two Ktor `testApplication` routing tests
(`ApplicationTest`), the whole stack was brought up for real
(`docker compose up`) and driven end-to-end with `curl` against a live Postgres and a
live Keycloak-issued JWT:

- Created a tree, three people, a union, a union-child link, a birth event, a source.
- Confirmed `ancestors`/`descendants` resolve correctly across the union graph.
- Confirmed the duplicate-check flags near-matches and the living-person redaction
  shows a non-owner member `"Private"` while the owner sees the real record.
- Confirmed `400` (blank name, same partner twice), `404` (unknown tree), `403`
  (real tree, non-member caller), `401` (no token) all return structured JSON, not a
  stack trace.

That live testing is what caught two real bugs — unit tests alone wouldn't have, since
neither needs a real Postgres or a second account to reproduce:

1. **Recursive CTE bug.** The `ancestors` query's recursive term referenced the CTE
   twice (once for `partner1_id`, once for `partner2_id`), which Postgres flatly
   rejects ("recursive reference to query 'ancestors' must not appear more than once").
   Fixed by unnesting both partner columns through one `LATERAL VALUES` join, so the
   self-reference appears exactly once (`server/graph/PersonRepository.kt`).
2. **Accent-insensitive duplicate matching.** `DuplicatePersonScorer` compared raw
   lowercased strings, so "Jose Perez" never matched "José Pérez" — an extremely common
   way the same name ends up typed twice. Added a diacritic-folding step in `:core`
   (plain Kotlin char map; `commonMain` has no `java.text.Normalizer`).

A third issue was fixed along the way but wasn't a logic bug: `:server` was missing the
`kotlinx.serialization` Gradle plugin, so the server-local `ApiErrorResponse` DTO had no
generated serializer and every mapped error response threw and returned `500` instead
of its intended status code.

**A `GraphIntegrationTest`** (Testcontainers Postgres, per `AGENTS.md`'s testing
convention) codifies bug #1 as a regression test — same scenario as the manual curl
testing above, run against an ephemeral container. It's written and correct but can't
execute in *this* sandbox: Testcontainers 1.21.0's Docker-detection probe pins an old
Docker API version that this machine's very new Docker Desktop (29.7.2) rejects with a
400. That's a local tooling/version-skew issue, confirmed by the fact that the identical
scenario was separately verified by hand against the real stack; it should run cleanly
in a normal dev machine or CI image.

### 6. Not built yet (flagged, not silently dropped)

- **Invitations / grants (Phase 2).** No API path exists yet to make someone other than
  the tree owner a member — the membership used for the "second viewer" redaction test
  above was inserted directly in Postgres to simulate what the invite flow will do.
- **Citation routes.** The table exists (`citation`, with a polymorphic
  `target_type`/`target_id`) but there's no service/route layer over it yet.
- **Photo upload.** Needs an S3 bucket and credentials decision first; not something to
  guess at.
- **Update/delete on any entity.** Phase 1's roadmap line is "accounts, trees, people,
  unions, events, sources" — read + create. Edit/delete semantics (and whatever
  optimistic-concurrency behavior they need, given every row already carries a
  `version` column) are a deliberate next-session scope, not an oversight.

### 7. Local dev database, pointed at a shared Postgres instance

This machine already runs a Postgres 17 container (`mappy-roadmap-postgres-1`, for a
separate project) bound to host port 5432 — the same port `docker-compose.yml`'s
`postgres` service would try to claim. Rather than run a second, conflicting Postgres,
this project now shares that instance: a dedicated `family_tree` role and `family_tree`
database were created inside it (`CREATE ROLE ... LOGIN PASSWORD 'family_tree'`,
`CREATE DATABASE family_tree OWNER family_tree`), isolated from that other project's
own database, with its own login — not reusing the other project's admin credentials.

Role/database name match the server's existing `DB_USER`/`DB_URL` defaults exactly, so
no environment variables changed. Started the server once to let Flyway apply
`V1__init.sql` against it, confirmed all 11 tables landed with `family_tree` as owner,
and confirmed the other project's own tables (`mappy_dev`) were untouched. Then stopped
the server — this was a one-time setup step, not something that needs to stay running.

`docker-compose.yml`'s `postgres` service is still there and still works for a machine
*without* a conflicting instance — see README.md "Setting up the database" for both
paths. (Keycloak has the identical port-8081 conflict with that other project's own
Keycloak container, but that wasn't today's ask — flagged here so it doesn't surprise
anyone later.)

---

## Backlog: status, priority, and order of work

Every story has a **status**, a **priority**, and a row in [Story status](#story-status).
Use the story ID for references. Order numbers are queue positions and can change.

- **Status:** `Done` · `In progress` · `To do` · `Blocked` (waiting on a decision or an
  outside dependency, named in the story) · `Draft` (proposed scope awaiting the
  user's review; not scheduled or authorized for implementation).
- **Priority:** `P1` must have to close the current phase · `P2` should have, picked up
  alongside P1 work · `P3` later phase or only when needed.
- **Order:** the sequence stories will be worked on (1 = next). Done stories have no
  order number. A `Blocked` story keeps its slot and moves forward once it's unblocked.
  Draft stories have no order number; assign one when their scope is approved.

IDs are stable, so commits and PRs can reference them. E0's stories were numbered after
the fact (FT-090 to FT-099) so they don't collide with the IDs already in use.

The [2026-12-12 backlog review](backlog-review-2026-12-12.md) covers the stories
open at that time and proposes acceptance criteria for thirteen placeholders.
`To do` records scheduling. Open product decisions still need approval. Existing approved story criteria still apply.

**Delivery order**

FT-161 closed E13’s scheduled work (done 2026-12-31). The [family anniversary calendar](#ft-162--browse-family-anniversaries-on-a-calendar)
follows at #32. GEDCOM preview, new tree and merge are #33–#35, before FT-030 (#36).
FT-118 keeps #25 but is blocked on a Mac. Its device work is
explicitly deferred, so it does not prevent the web/Android FT-121 walkthrough or
subsequent queued work. FT-126 is also blocked on Mac/build availability. FT-119
and FT-124 remain unscheduled drafts, deferred by the user. Later placeholder slots
are future reservations: their proposed criteria and unresolved decisions must be
refined before implementation. Name-history policy is partly approved, with no slots
assigned and the optional partnership-link choice still open.

E9 records the web improvements requested on 2026-12-04. Its interaction decisions
are confirmed and all its stories are Done. FT-129 (collapse), FT-134 (failure recovery)
and FT-130 (fixed actions) were done first at the user's request (2026-12-04).
The date work was split on 2026-12-04 (user decision):
sequence FT-140 (ISO 8601 storage and API validation, done 2026-12-04) → FT-141
(date-format preference, done 2026-12-04) → FT-131 (picker and entry, done 2026-12-04) →
FT-132 (life dates, done 2026-12-04) → FT-133 (dates on tree cards, done 2026-12-04).
This does not reorder existing scheduled stories or authorize their implementation.

The API security fixes and FT-072 are Done; their checks remain prerequisites
for using real family data or enabling invitations. FT-017 and FT-061 remain deferred
until their stories identify a concrete need.

### Epics

| Epic | Theme | Depends on | Status |
| --- | --- | --- | --- |
| **E0** | Phase 1 server foundation | — | Done (2026-11-13) |
| **E1** | Close out Phase 1 — Foundations | E0 | Done — all listed stories delivered |
| **E2** | Phase 2 — Branches and sharing | E1 | Core sharing delivered; Bloodline view: FT-156 (the rule and the read) and FT-157 (the view) done; FT-017/FT-018 deferred |
| **E3** | Phase 3 — Mobile | E2 (a real multi-user mobile app needs grants first) | Implementation delivered; iOS build/device evidence and themed sign-in validation pending |
| **E4** | Phase 4 — Billing and import | E2 | To do |
| **E5** | Phase 5 — Collaboration depth | E2 | To do |
| **[E6](#e6--phase-6-delight)** | Phase 6 — Delight | E1 and E2, plus E3, E9 and E11 for the calendar | To do. [FT-162](#ft-162--browse-family-anniversaries-on-a-calendar) is done. Reminders remain separate in FT-053 at #43. |
| **E7** | Hardening & housekeeping | Core security stories gate real data and sharing | Core hardening delivered; FT-061 deferred and FT-124 rollout draft |
| **E8** | Intuitive relationship editing: connect people, then explain the connection (Milestone A: the workflow on the current model; Milestone B: a relationship type per parent) | Existing E1 graph/client, E2 permissions/proposals, and E3 mobile clients (native desktop is the standalone FT-119) | In progress — web/Android Milestone A delivered; iOS and Milestone B remain |
| **E9** | Web client usability and failure recovery | Existing tree, person page, relationship editor and date/event model | Done — FT-129–FT-134 and FT-140/FT-141 delivered |
| **E10** | Person names over time | Existing person/name model, permissions, proposals and citations; date UI from E9 | Draft — core display/category policy approved; optional partnership links pending; implementation unscheduled |
| **E11** | Family accuracy and everyday usability corrections | E8 FT-111/FT-112, existing panel/date/media/rendering features | Done (2026-12-28, with FT-149) — scheduled 2026-12-05 as #14–#23 (eight E11 stories, FT-142–FT-149, and the reused E8 prerequisites FT-111/FT-112); test-data discard policy confirmed |
| **E12** | Moving around the tree: pan, center, fit, find, keyboard and mini-map | Existing tree canvas (E1 FT-005, E8 FT-115/FT-116, E9 FT-129) | To do — scheduled 2026-12-27; FT-150–FT-153 and FT-155 done, FT-154 is #23 |
| **[E13](#e13--user-profile-and-account-settings)** | User profile and account settings | FT-003, FT-141, FT-148 | In progress. FT-158 (2026-12-29), FT-160 and FT-161 (2026-12-31) done. FT-159 deferred. |

### E0 — Phase 1 server foundation (Done)

The 2026-11-13 entry records the server foundation. FT-100 records the subsequent
desktop/shared build repair.

#### FT-090 — Resolve auth provider + persistence library

`Done · P1` — Keycloak and
  Exposed + Flyway, recorded in `concept-architecture.md`.

#### FT-091 — `:core` domain model with typed ids

`Done · P1`

#### FT-092 — `:core` shared logic: dates, names, duplicates, validation

`Done · P1` — `GedcomDateParser`,
  `PersonNameFormatter`, `DuplicatePersonScorer` (accent-insensitive), `Validation`;
  24 core tests at the 2026-11-14 review.

#### FT-093 — `:core` API DTOs

`Done · P1`

#### FT-094 — Server scaffold: Postgres, Flyway, Keycloak JWT, error mapping

`Done · P1` — HikariCP + Flyway `V1__init.sql`, Exposed
  tables, Keycloak JWT auth via JWKS, `StatusPagesConfig` error mapping.

#### FT-095 — Accounts, trees, memberships

`Done · P1` — just-in-time account
  provisioning (`GET /me`), tree create/list/get, owner membership seeded on creation.

#### FT-096 — Graph API: people, unions, children, events, places, ancestors/descendants

`Done · P1` — people (with duplicate check), unions, union
  children, events, places, recursive-CTE ancestors/descendants.

#### FT-097 — Sources create/list

`Done · P1`

#### FT-098 — Initial audit logging and redacted person views

`Done · P1` — audit
  snapshots are written with tree, person, union, child link, event, and source
  creation. Person list/detail and branch results redact names, bio, and profile media
  for non-owners. FT-066 extended this to every response; FT-069 tracks audit coverage.

#### FT-099 — Local dev environment

`Done · P1` — `docker-compose.yml` (Postgres 16 +
  Keycloak 26), seeded realm, dev database on the shared Postgres instance.

#### FT-100 — Repair the desktop/shared starter build

`Done · P2` — updated
  `Greeting.kt` after removal of `sayHello()` (`44d6653`).

### E1 — Close out Phase 1 (Foundations)

#### FT-001 — Update & delete endpoints

`Done · P1` — Person, Union, UnionChild,
  Event, Place, and Source currently support create/read. Reuse tree-scoped lookups,
  owner write checks, and transactional audits (FT-065, FT-068, FT-069). Use existing
  version columns for optimistic concurrency and define a version strategy for Place
  and UnionChild, which lack one. A stale mutation returns `409` with no changes
  to the domain record or audit log.

  PR #17 adds versioned owner-only `PUT` updates and `DELETE …?version=N` for all six
  records, V4 version columns and a V5 child-link version sequence. A referenced record
  returns `409`; a successful deletion leaves a before-only audit entry. See the
  2026-11-16 FT-001 entries for the contract and verification.

#### FT-002 — Citation routes

`Done · P1` — use the current `citation` table
  and `:core`'s `CitationTarget` (person/event/union). Resolve both the source and
  the polymorphic target within the authorized tree, audit writes in the same
  transaction, and enforce the target's visibility policy (FT-065, FT-066). Follow
  the citation lock contract from FT-001 (decisions table): lock the target
  `FOR KEY SHARE` before inserting or retargeting a citation.

  PR #18 adds creation and target-scoped reads. See the FT-002 delivery entry for the privacy rules and verification.

#### FT-003 — Bind local accounts to OIDC issuer and subject

`Done · P1`.
  Update `AuthConfig`, `CurrentAccount`, `AccountRoutes`, and
  `AccountService`/`AccountRepository`. Pass the verified `iss` and `sub` to
  a transactional get-or-create. Add a unique constraint on the pair through Flyway.
  Treat email as profile data and reconcile the existing unique email constraint
  with email reuse by different identities.

  Preserve existing account IDs, tree ownership, and memberships when backfilling.
  Bind legacy rows only from an authoritative identity mapping. Surface unresolved
  rows for explicit resolution before access is restored to them. A matching email
  claim alone must never link an account.

  **Acceptance:** parallel first requests create one account, an email change preserves
  the account ID and tree access, a different subject with the former email cannot
  inherit membership, and verified backfills preserve existing foreign keys.

#### FT-004 — "Whole tree" bundle endpoint

`Done · P1` — one call returning every
  person + union for a tree, for a client's first paint, instead of composing it from
  two separate list calls. `Branch.direction = WHOLE_TREE` already exists in `:core`,
  unused. Build the bundle from the tree-scoped, viewer-safe projections established
  in FT-065 and FT-066.

  Implemented: `GET /api/v1/trees/{treeId}/graph` returns
  `TreeGraphDto` (`:core` `api/GraphDtos.kt`: `treeId`, `people`, `unions` with
  children) to any active member. `GraphService` uses `getTreeForReader` and
  `ViewerPolicy`, so hidden living people use placeholders and unions with a hidden partner keep
  type and links but lose dates, exactly as on `/people` and `/unions`. It runs three
  tree-scoped queries (people once, unions, and every child link grouped by union via
  `UnionRepository.childrenByUnion`) instead of one query per union. The separate
  routes are unchanged. The queries run in one read-only `REPEATABLE READ`
  transaction, so the bundle is a single snapshot: a person or union committed
  mid-read can't leave a dangling link or expose union dates because a newly added
  living partner was missing from the visibility set. `GET /unions`
  (`UnionService.listUnions`) had the same race and got the same fix. A regression
  test parks a non-owner's bundle read on a `union_child` lock (detected through
  `pg_stat_activity` within 10 s), commits a living partner and dated union, and checks
  that the read stays on the old snapshot and a fresh read shows them redacted. `AuthenticatedAccessTest` adds owner completeness, member
  placeholders with union type and hidden dates, tenant isolation and denied readers,
  and an empty tree; `/graph` joins the read-route list for the invitee and member
  checks. Not yet run: `:server:test`, `:core:jvmTest`.

#### FT-005 — Authenticated owner workflow and web tree views

`Done · P1`.
  Build the first workflow in Compose for Web using the tree mockup
  ([layout reference](mockups/tree-view.dc.html)). Keep the API client, DTO usage,
  view models, and layout in `app/shared`, and keep platform entry points thin.
  Connect browser sign-in against Keycloak using authorization code with PKCE
  and the API audience in FT-067. Use the existing create/read endpoints and the
  whole-tree bundle from FT-004. Localize controls and errors in English and Spanish
  and format names through `:core`.

  **Acceptance:** in the browser, sign in, create a tree, create people, and link a
  child through a union. Reload and confirm the saved relationship appears in the
  full-tree, ancestor, and descendant views. Select a person and open their page
  (FT-006). Cover empty states, loading, request failures, and session expiry.

  Implemented: the web client in `app/shared` (common code plus `webMain` browser
  wiring), mounted by a one-line `app/webApp` entry. Authorization code + PKCE S256
  against the existing `family-tree-web` client, with in-memory tokens and silent
  `prompt=none` restore after reload. The tree list and create form, full, ancestor and
  descendant views on a layered canvas, the selected-person panel, add-person and
  link-child forms, and a minimal person destination for FT-006. See the session
  entry for verification details.

#### FT-006 — Person page UI

Compose for Web.

`Done · P1` — first render
  the selected person's profile, story, family links, and permitted timeline from the
  existing API. Show the localized private placeholder for redacted records. Verify
  navigation from the tree and back, plus reload of the selected person. Add source
  citations and photos when FT-002 and FT-008 provide the underlying APIs. Use
  [the person page mockup](mockups/person-page.dc.html) as the layout reference.

  Implemented: the person page in `app/shared` (`state/PersonProfile.kt`,
  `ui/PersonPage.kt`) with header, life story, timeline and family links, loaded
  from the URL through the existing person, bundle and person-events routes. No
  server, schema or realm change. FT-008 supplies profile photos.

  Deferred requirement delivered (FT-006 follow-up): read-only source citations on
  the person page from the FT-002 lists, the tree's sources and on-demand FT-008 scans,
  with timeline events linked to their citations and a Sources card. See the
  "FT-006 follow-up" delivery entry.

#### FT-007 — Duplicate-merge workflow

`Done · P1` — PR #19 adds an owner-only
  merge API and a web comparison from the duplicate notice, toolbar, and selected
  person. It preserves relationships, events, membership and citations on the
  selected survivor and audits the merge. See the FT-007 delivery entry.

#### FT-008 — Photo upload (S3 presigned URLs)

`Done · P1` — S3 presigned URLs and a media table. The
  user chose local S3-compatible verification and deferred AWS deployment
  configuration (decisions table). V6 adds `media` and same-tree, attach-once
  references from `person.profile_media_id` and `citation.media_id`. Owner-only
  presign and retry-safe finalize with metadata stripping and full pixel verification,
  privacy-scoped presigned downloads, profile photo assignment, citation scans, the
  FT-007 photo choice, and the web person-page upload. See the FT-008 delivery entry.

### E2 — Phase 2: Branches and sharing

#### FT-010 — `Grant` + `GrantScope` tables, branch resolution

`Done · P1` —
  V7/V8 grants and the derived scope cache. `:core` `BranchResolution` and a matching
  server CTE resolve all four directions. Generation stamps keep cached scopes
  consistent with committed changes, and a read-only snapshot API serves FT-012/FT-013.
  Grant writes are owner-only and audited. See the FT-010 entry.

#### FT-011 — Invitations + account-to-person linking

Invitations by email or link.

`Done · P1` — derives each member's home branch automatically once linked.
  Enable invitations for users after FT-072 passes and FT-012 through FT-014 cover
  shared-tree authorization and proposals. Server side and the web join page built
  behind the default-off `INVITATIONS_ENABLED` (2026-11-17 entry), with email-addressed
  invitations claimable only by the matching verified email. Owners use the API to
  create invitations.

#### FT-012 — Grant-based authorization

`Done · P1` — replaces today's
  Phase 1 owner-only write policy from FT-068 with resolution against `GrantScope`.
  Keep the active membership requirement and pair grant checks with FT-014.

  The 2026-11-18 entry describes writes authorized in their own transaction from
  grants, the home branch and trusted same-tree data (a linked member needs an explicit
  CONTRIBUTOR or higher grant); owner/admin policy for places, sources and media
  uploads; whole-tree admins manage invitations and grants behind the invitation gate;
  merges and member linking stay owner-only; out-of-branch writes are refused with
  nothing written until FT-014.

#### FT-013 — Grant-based living-person redaction

`Done · P1` — extend the
  response policy from FT-066 to allow visibility when a grant covers the person.

  See the 2026-11-18 FT-013 entry. A living person is
  visible to the owner and to an active member one of whose effective explicit grants
  covers them (any role; a limited ADMIN fails closed; the home branch reveals no one),
  decided from the FT-010 snapshot scopes in the same transaction as every read
  projection, and from the locked grants inside writes, which also may not reveal hidden
  people indirectly. `PersonDto.redacted` marks placeholders; the web client renders it
  instead of recomputing privacy. Invitations stay off until FT-014.

#### FT-014 — `ChangeProposal` workflow

`Done · P1` — out-of-branch edits become
  a proposal with a before/after diff, approved per field by the branch owner or the
  tree owner.

  Implemented as the second half of the default-off `INVITATIONS_ENABLED` sharing gate
  (2026-11-22 FT-014 entry): V10 `change_proposal`;
  the FT-012/FT-013 out-of-branch, reach-widening and reveal refusals of person, union,
  child-link, event and citation writes become audited proposals; review by the tree
  owner or the branch owner of every affected person, with only the tree owner approving
  an expansion of the author's access (user decision); approval replays the same service
  write with only the approved fields, in one transaction; redacted lists and details;
  a capability snapshot, contributor graph controls and a localized proposal panel on the
  web tree screen. Core, server, shared JVM and browser checks and both localized live workflows passed.

#### FT-015 — Maternal/paternal "side" views

`Branch.direction = SIDE`.

`Done · P1` — ancestors of an anchor plus all of their descendants, nothing on
  the other side. The resolution rule (depth caps only the ascent) is in `:core`
  `BranchResolution` since FT-010; this story adds the views: the `…/side` route, the web
  *Side* view for an explicit anchor, and "Side of [parent]" shortcuts on the selected
  person, one per recorded parent, so the user picks the parent (2026-12-01 entry).

#### FT-016 — Activity feed UI + revert

`Done · P1` — the owner's and whole-tree admins'
  activity feed over `audit_log` (`GET …/activity`, paged) and revert of a graph record's
  latest change through the same write checks (`POST …/activity/{entryId}/revert`); V11
  adds the feed index and `reverts_entry_id`; the web *Activity* pane (2026-12-01 FT-016
  entry).

#### FT-017 — Row-level security on `tree_id`

`To do · P3 · #46` — the defense-in-depth
  backstop `ARCHITECTURE.md` describes, once there's a performance/operational reason to
  add it. FT-065 covers tenant isolation in the current API and foreign keys.

#### FT-018 — Depth control for side views

`To do · P3 · #48` — a "generations up" control
  in the web *Side* view (and kept in the URL), so a side can stop at, say, the
  grandparents. The server route has accepted `depth` since FT-015 (depth caps only the
  ascent); the web view asks for no cap today. Split out of FT-015 by the user.

#### FT-156 — Resolve a person's blood relatives

`Done · P2 · E2` · **Tracking:** [#93](https://github.com/jlvarona/family-tree/issues/93) · **Depends on:** FT-015 (side views), FT-112 (a relationship per parent).

As a member, I can ask for everyone related by blood to a person I choose, so a view can show exactly them.

**The rule:** the chosen person, their biological ancestors on every side, and all biological
descendants of those people. A parent and child are joined only when that child's relationship
to *that* parent is recorded as Biological; the relationship to the other parent doesn't matter.

**Acceptance criteria:**

- Siblings, half-siblings, aunts, uncles and cousins by blood are included. Adoptive, step and
  foster links are never followed, and neither are partnerships.
- Reaching a half-sibling never starts a walk up to their other parent, so an unrelated one is left
  out. Anyone also reached by a biological path of their own stays in: a half-sibling's mother who
  is the chosen person's aunt, or a partner who is a cousin.
- Someone with both biological and adoptive or step parents follows only the biological ones. An
  adopted person with no biological parent recorded gets themselves and their biological
  descendants.
- Not specified links are not followed. The result also counts them: each parent and child
  joined by a Not specified link that would have been followed if it were biological, counted
  once, and only when it would bring in someone not already included.
- The rule is a pure `:core` function; a server read returns the same people for a chosen person,
  resolved in the tree and snapshot of the read and redacted like *Side*. Another tree's person
  is the generic `404`.
- It is a view only: no grant, home branch, permission or proposal rule changes, and *Side*,
  *Ancestors* and *Descendants* keep following every kind of link.
- Repeated ancestors and loops in the data end the walk; each person appears once.

**Verification:** `:core` tests for full and half siblings, a half-sibling's other parent who is unrelated and
one who is the chosen person's aunt, cousins, cousins who married, adoption,
the blended family of FT-142, Not specified counts, repeated ancestors and a loop; server tests
that the route and `:core` agree on the same cases, for tenant isolation, a non-member and hidden living people.

**Outcome (2026-12-28):** built; see the session entry "FT-156 Resolve a person's blood relatives".

#### FT-157 — Bloodline view on the tree

`Done · P2 · E2` · **Tracking:** [#94](https://github.com/jlvarona/family-tree/issues/94) · **Depends on:** FT-156; FT-151 (centering).

As a member, I choose *Bloodline* and a person, and see only the people related to them by blood.

**Acceptance criteria:**

- *Bloodline* is a view beside *Side*, with its own *Bloodline of* person picker. The view and
  person are in the URL, so reload, Back and a shared link restore them; the person is centered
  like in the other branch views (FT-151).
- The side panel offers *Bloodline of [name]* for the selected person.
- Only blood relatives are drawn. A partner who isn't one is not, so their children's lines
  come from the blood parent alone; the panel and family details still name the other parent.
  Partners who are both blood relatives are drawn as a couple.
- Only biological lines are drawn: someone in the view with a step or adoptive link to another
  person in it shows no line for that link. When both partners are drawn but only one is the
  child's biological parent, the couple keeps their line and the child's line is solid, starts
  from the biological parent alone and has no "Step" label; family details still show both
  relationships.
- When Not specified links were left out, a notice says how many and that recording them as
  Biological adds those people. With none, there is no notice.
- The cards, the lines and that number always come from the same copy of the tree, online and
  offline, never from a list of people saved or loaded at another time. FT-156's `:core` rule can
  compute all three from the loaded tree.
- A person with no blood relatives recorded sees their own card and a message saying so.
- Hidden living people stay "Private" placeholders, as in *Side*.
- Selecting, editing, connecting, dates on cards and the side panel work as in the other views. A
  relative added who isn't by blood is saved but not drawn, and the editor says so (FT-115).
- Android and iOS get the view through the shared screens, and it can be read offline once viewed
  (FT-022). Text and accessible labels are in English and Spanish.
- Not included: showing partners in this view, and limiting the generations (FT-018 covers *Side*).

**Verification:** slicing and layout tests for a one-parent line, a couple who are both blood
relatives, half-siblings and a mixed family; a rendered test of two cousins who are partners with
one's biological child who is the other's stepchild (couple line, solid line from the biological
parent alone, both relationships in family details); controller tests for the URL, changing the person, a
late response and a retry; an offline test, including Bloodline viewed,
the only biological link to a child changed to Step in Whole tree, then Bloodline opened offline
(the child, their line and the count all follow the newer tree); rendered tests for the notice and the empty message.
Chrome walkthrough with a blended family, and an Android check.

**Outcome (2026-12-29):** built; see the session entry "FT-157 Bloodline view on the tree".

### E3 — Phase 3: Mobile

#### FT-020 — Android Compose screens

`Done · P3` — the shared client on Android: Custom Tab
  sign-in with a Keystore-encrypted session, phone layouts, Back handling, the photo
  picker (2026-12-01 FT-020 entry).

#### FT-021 — iOS Compose screens

`Done · P3` — the shared client on iOS: sign-in in an
  `ASWebAuthenticationSession` sheet with the session in the Keychain, the photo picker
  (HEIC converted to JPEG); not yet built or run on a Mac (2026-12-01 FT-021 entry).

#### FT-022 — Offline cache (SQLDelight)

`Done · P3` — read-only on mobile: what was viewed
  online stays readable offline, with a banner; profile photos within 50 MB (2026-12-02
  FT-022 entry).

#### FT-023 — Camera upload

Use the presigned-URL flow from FT-008.

`Done · P3` — *Take photo* on Android and iOS profile photos, shrunk to 2048 px on the
  device, never kept (2026-12-02 FT-023 entry).

#### Mobile sign-in verification

- **FT-125 Validate themed sign-in on Android.** `Draft · P2` — actual Custom Tab,
  keyboard/accessibility and callback/cancellation walkthrough. [Full acceptance criteria](#ft-125--validate-themed-sign-in-on-android)
  are grouped with the login-theme stories below.
- **FT-126 Validate themed sign-in on iOS.** `Blocked · P2` — Mac build and actual
  authentication-sheet, keyboard/VoiceOver and callback/dismissal walkthrough.
  [Full acceptance criteria](#ft-126--validate-themed-sign-in-on-ios) are grouped below.

### E4 — Phase 4: Billing and import

#### FT-030 — Stripe plans + usage limits

Open the product to the public.

`To do · P3 · #36`

#### GEDCOM import

Import is three stories, each usable on its own (user decisions, 2026-12-03;
  decisions table, "GEDCOM import (FT-031, FT-127, FT-128)"): FT-031 reads a file and
  previews it, FT-127 imports it as a new tree, FT-128 merges it into an existing tree.
  The user accepted every remaining proposal on 2026-12-04, so no point in them is open.
  On 2026-12-12 the user scheduled FT-031 → FT-127 → FT-128 at #27–#29 (now #33–#35 after Bloodline, E13 and FT-162),
  after the relationship milestone and before billing. Parent-specific mapping is
  refined against the FT-111 contract; settled import product choices are not reopened.

#### FT-032 — GEDCOM 7 / PDF export

`To do · P3 · #37`

#### FT-031 — GEDCOM import: read a file and preview it

`To do · P3 · #33 · E4` · **Depends on:** FT-140 (ISO 8601 / EDTF dates and the `:core` date
parser); otherwise `:core` names and the relationship rules.

**User story.** As a tree owner, I can choose a GEDCOM file and see what it contains and
what would be imported, skipped or questioned, before anything is written to any tree.

**Acceptance criteria:**

- **Versions:** GEDCOM 7.0 and 5.5.1 (user decision). The parser lives in `:core`
  (pure, no I/O, fully unit tested) and handles levels, cross-references and pointers,
  `CONT`/`CONC` continuation, UTF-8 with or without a byte-order mark, and UTF-16 with
  one. 5.5.1 files declared `ANSEL` or `ASCII` are decoded too (user decision,
  2026-12-04); any other declared character set is refused with a clear message.
- **What is read** (user decision: people, families, facts and sources):
  - `INDI`: names (`GIVN`, `SURN`, and the `NAME` value when the parts are missing), sex
    (`M`, `F`, `X`/`U` → unknown), and events: birth, death, marriage and divorce (on the
    family), baptism or christening, burial (a cremation is recorded as a burial, as the
    app has no cremation type; user decision, 2026-12-04), immigration, emigration, residence and occupation; any other event or
    attribute becomes `OTHER` with its GEDCOM type kept as its description.
  - Dates are converted to the ISO 8601 / EDTF form of FT-140 (decisions table,
    "Dates: storage, validation and format"): exact, `ABT`, `BEF`, `AFT` and
    `BET … AND` as single dates (`BET` to a bracket range), and `FROM … TO`, `FROM` and
    `TO` as periods (`1880/1885`, `1880/..`, `../1885`), so an uncertain date never
    becomes a period or the reverse.
  - A date that can't be converted isn't imported (the API accepts only readable dates)
    and is listed with its original text, so nothing is lost silently. FT-032's export
    converts back to GEDCOM dates, keeping the two kinds apart.
  - `PLAC` becomes a place, the same text in the file being one place.
  - `NOTE` on a person becomes their bio (several joined in file order); notes elsewhere
    become the event's or family's notes.
  - `FAM`: partners from `HUSB`/`WIFE` in file order with no family roles inferred (the
    app's partner model has none), the union type (married when a `MARR` exists, else
    unknown; a `DIV` sets the divorce end reason), and children from `CHIL`.
  - **A child's relation** is resolved per child and family: `PEDI` sits on the child's
    `INDI.FAMC` link to that family, so a child of a birth family and an adoptive family
    gets each family's own value and nothing carries over between them. `BIRTH` →
    biological, `ADOPTED` → adopted, `FOSTER` → foster; a link with no `PEDI` at all is
    biological (the GEDCOM default). An explicit value the app has no relation for
    (`SEALING`, `OTHER` with or without a `PHRASE`, or an unknown value) is **not
    imported**: that child link is skipped and listed with its value, so no parentage
    that the file didn't assert is created; the owner can add it by hand. A link recorded
    on only one side (`CHIL` without a matching `FAMC`, or the reverse) is imported and
    listed.
  - `SOUR` records become sources (title, author, publication); a citation on a fact
    becomes a citation with its `PAGE` and `QUAY` (0–3 → confidence 0–3).
- **Surnames** (user decision, 2026-12-04): the app stores a paternal and a maternal
  surname. A `SURN` with exactly two words, or two `SURN` values, fills both in order;
  anything else goes to the paternal surname whole, and the preview lists the people whose
  surnames were split, so the owner can see the rule's effect.
- **Living people** (user decision; evidence rules from the PR #47 review): a person is
  deceased only on conservative evidence; everyone else is living, and so private, by
  default.
  - *A death, burial or cremation that the file asserts.* The `DEAT`, `BURI` or `CREM`
    structure has the payload `Y`, a `DATE` or a `PLAC` (GEDCOM 7 §3.3.1). A structure
    that holds only `AGE`, `CAUS`, notes, sources or nothing at all asserts nothing,
    so it is not evidence and is listed as "death not asserted". A GEDCOM 7 `NO DEAT`
    never counts as evidence.
  - *A birth more than 110 years before the import date, judged on its latest possible
    date* (`:core` `GedcomDate.latest`). An exact or partial date counts at its last day,
    `BEF` at its date, `BET … AND` at its `AND` date, and `ABT`/`EST`/`CAL` at the
    parser's approximate upper bound. A date with no upper bound (`AFT`, `FROM` alone) or
    an unreadable date is no evidence. So `AFT 1900` stays living, and so does
    `BET 1905 AND 1925` when the cutoff falls inside the range.
- **Relationship rules:** the `:core` rules (FT-113) run on the file's graph: someone who
  would be their own ancestor, a child who is a partner of the same family, the same
  partner twice and duplicate child links are listed as problems with the records named;
  more than two biological parents is a warning.
- **Skipped and reported** (user decision): media (`OBJE` and file references), custom
  `_TAG` structures, research notes and any other unknown structure, counted by tag; no
  file a GEDCOM points at is ever fetched.
- **Preview report:** counts of people, families, child links, events, places, sources and
  citations; then the problems, warnings and skipped items, each naming the person or
  family it concerns. The report is plain, localized (English and Spanish) and readable
  with a screen reader.
- **Where it runs** (user decision, 2026-12-04): the server parses (the same `:core`
  code), so FT-127 and FT-128 import exactly what was previewed. The file goes in the
  request body with a 20 MB cap (about 50,000 people), never to photo storage; the parsed
  import is kept for its uploader only for 24 hours, then deleted. A file that isn't GEDCOM
  or is over the cap is refused with a clear message, and nothing is written to any tree
  in this story.
- **Who** (user decision, 2026-12-04): any signed-in account can preview a file; only its
  uploader sees the preview.
- **Clients:** an *Import GEDCOM* action on the tree list (web and apps) opens the file
  chooser (the existing `pickFile`, accepting `.ged` files) and shows the report.

**Verification:** `:core` parser and mapping tests on small fixture files for both
versions (continuation lines, each encoding, broken pointers, unreadable dates, surname
splitting, rule violations). Fixtures for the living rule: a notes-only `DEAT`, a
`DEAT Y`, a dated `BURI`, an `AGE`-only `DEAT` and a `CAUS`-only `DEAT` (both stay
living), a `NO DEAT`, and births of `AFT 1900`, `BEF` and `BET … AND`
on each side of the 110-year cutoff and across it. Fixtures for relations: one child
with a birth family and an adoptive family (each keeps its own relation), a
`PEDI SEALING` and a `PEDI OTHER` (link skipped and listed), a missing `PEDI`
(biological) and a one-sided link. Server route tests for the
cap, a non-GEDCOM file, the 24-hour expiry and another account's preview (`404`); a
rendered test of the report.

#### FT-127 — Import a GEDCOM file as a new tree

`To do · P3 · #34 · E4` · **Depends on:** FT-031.

**User story.** As a signed-in user, I can turn a previewed GEDCOM file into a new tree of
my own, with its people, families, facts and sources.

**Acceptance criteria:**

- From the preview, **Create tree** asks for the tree's name (prefilled from the file
  name) and creates a tree owned by the importer containing everything the preview said
  would be imported; problems are skipped as the preview listed them (for example, the
  child link that would make a cycle), never guessed around.
- Every record goes through the same server write bodies and checks as a manual edit
  (validation, tenant isolation, relationship rules) and is audited as usual; the
  activity feed also shows one "Imported from [file name]" entry naming the counts. A
  third biological parent the preview warned about is imported as confirmed and stays
  listed in the report.
- One transaction for files up to the FT-031 cap, so a failure leaves no partial tree
  (user decision, 2026-12-04); if that proves too slow for the largest files, a background
  job with progress is a follow-up story.
- Retry-safe: the confirmation carries a request ID (as FT-113), so a repeated delivery
  never creates a second tree.
- After the import the new tree opens, and the report stays available from it for the
  24 hours the preview lives.
- Undoing a new-tree import is deleting that tree (user decision, 2026-12-04); if the app
  has no tree delete yet, it is added here for the owner, with a confirmation naming the
  tree.
- Living people are private as in FT-031; nobody else is a member of the new tree.

**Verification:** server tests for a full import (counts, relations, places, sources and
citations as previewed), skipped problems, the request ID, a failure rolling back
completely, audit and activity entries; a client test from preview to the opened tree.

#### FT-128 — Merge a GEDCOM file into an existing tree

`To do · P3 · #35 · E4` · **Depends on:** FT-031, FT-127 (write path), FT-007 (merge choices).

**User story.** As a tree owner, I can bring a GEDCOM file into my existing tree: people
already there are recognised and filled in from the file, and the rest are added, without
duplicates.

**Acceptance criteria:**

- **Who** (user decision, 2026-12-04): the tree owner and whole-tree admins, who see
  everyone in the tree, so matching reveals nobody; contributors (and turning out-of-branch changes into
  proposals) are a follow-up.
- **Matching people:** every person in the file is scored against the tree's people with
  `:core` `DuplicatePersonScorer` (names, dates, places) plus family context (matched
  parents, partners and children raise the score). A tree person is matched to at most
  one file person. Three bands (user decision, 2026-12-04): scores above a high threshold
  are suggested as matches, scores in between are offered as "possible", and the rest are
  new people; the owner confirms or rejects each, with **Accept all suggested** for the
  high ones. The two thresholds are set in the story from scoring sample files.
- **The suggested band needs more than a score** (PR #47 review). The scorer averages
  only the signals both records have, so identical names with no dates or relatives score
  as high as a fully corroborated match. A pair is *suggested*, and so covered by
  **Accept all suggested**, only when all three hold:
  - *its score is above the high threshold;*
  - *it is corroborated:* at least one signal besides the name agrees, either a birth or
    death date whose ranges overlap, or an already matched parent, partner or child.
    No signal may conflict, such as dates whose ranges don't overlap or a different
    matched parent;
  - *it is unambiguous:* it is the best candidate for both people, and no other candidate
    for either person comes within a set margin of its score.

  Any other pair above the possible threshold is offered as "possible" and needs its own
  decision. That includes name-only matches and pairs with competing candidates. The
  review says why: "name only", "no dates to compare" or "also similar to …".
- **Matching families, places and sources** (PR #47 review). The file families of a
  matched couple are paired with that couple's families in the tree, as a group.
  - Each existing family pairs with at most one file family, and the reverse, so two
    partnerships are never combined into one union. **Keep as a separate family** is
    always offered for every file family, even when the tree has only one candidate.
  - The review shows both sides with their type and dates: the file families, and the
    tree's families as `:core` `FamilyChoices.familiesOf` lists them.
  - One file family and one existing family whose dates don't conflict are paired by
    default; the owner can change that.
  - Every other case is the owner's explicit choice for each file family: an existing
    family not yet paired, or a separate family. That covers several families on either
    side (married, divorced and remarried, for example) and dates that conflict. Nothing
    is chosen automatically, **Accept all suggested** doesn't decide it, and the merge
    can't be confirmed until every such family is decided.
  - A couple with no family in the tree gets new families, one per file family.

  Matched families gain the file's missing child links. Places and sources are matched
  by their normalized name or title and confirmed like people.
- **Filling in a matched person** (user decision, 2026-12-04): fields empty in the tree
  are filled from the file. When both have a value and they differ, the tree's value is
  kept by default and the file's is shown beside it with a per-field choice, as in the
  merge pane (FT-007). A file event of a type the person already has with a different
  date or place is skipped by default, with the option to add it as an additional event.
- **Review before writing:** the review lists new people, matched people with what will
  change, conflicts with their choices, and the FT-031 problems; nothing is written until
  **Merge into tree** is confirmed.
- **Applying:** one transaction under the graph lock. Every matched record is checked at
  the version the review read; if any changed meanwhile, nothing is written and the
  changed records are shown again for review (`409`). The relationship rules run on the
  merged graph; items they refuse are skipped and listed.
- **Privacy:** imported living people are private as in FT-031; a match never makes a
  private person visible to anyone who couldn't see them before.
- **Audit and undo:** every record created or changed carries the import's ID in its
  audit entries, and the activity feed shows the merge as one entry. **Undo import**
  reverts the whole merge (user decision, 2026-12-04); otherwise individual records are
  reverted as today. The undo treats two kinds of records differently (PR #47 review):
  - *Created records* are the people, families, child links, events, places, sources and
    citations the import added. The undo deletes them.
  - *Restored records* are existing records the import changed, such as a matched
    person's filled-in bio. The undo writes each changed field back to its recorded
    before value. The record itself stays, and so does everything that already
    referenced it: a matched person's existing families, events and citations are
    unaffected, and never block.

  Undo is allowed only when both checks pass:
  - *no created or restored record changed since,* as FT-016's "superseded" rule;
  - *nothing created after the import depends on a record the undo will delete.*
    Examples: a new citation on an imported source, a new event, union or child link on
    an imported person, a place now used by another event, a grant anchor, a member link
    or an invitation naming an imported person, or a pending proposal about a created
    record.

  New references to a restored record don't block, since it survives the undo.
  An unchanged version is not enough for created records: a new citation doesn't change
  its source's version.

  The check runs as a preflight in the undo's own transaction under the graph lock, and
  again as the activity feed decides whether to offer **Undo import**. When it passes:
  - created records are deleted in dependency order: citations, events, child links,
    unions, people, then places and sources;
  - restored fields are written back at the version the import left;
  - both go through the same write bodies and audit as FT-016.

  Any blocker, including a reference committed concurrently, refuses the whole undo
  atomically (`409`, nothing changed) with a message naming the dependent records, so
  later work is never removed or invalidated.
- Retry-safe with a request ID, as in FT-127.

**Verification:**
- `:core` tests: match scoring with family context, one-to-one matching, field filling
  and conflicts. Band fixtures:
  - identical names with no dates or relatives ("possible", never suggested);
  - identical names with conflicting dates;
  - one file person with two equally plausible tree candidates (both "possible");
  - a corroborated, unambiguous match (suggested).
- Server tests for a merge:
  - matched, new and conflicting people, and matched places;
  - a couple with one family in the tree and one in the file (paired by default, and can
    be kept separate);
  - a couple married twice in the tree (merge blocked until the owner picks a family or a
    separate one; no automatic pick);
  - two file families for the same couple and one existing family (at most one pairs
    with it, and both partnerships can be kept, never merged into one union);
  - a stale matched record (`409`, nothing written);
  - rule violations skipped, and audit tagging.
- Server tests for undo:
  - an untouched import fully reversed, with filled-in fields restored;
  - a merge that filled a matched person's empty bio: undo is offered, restores the bio,
    and keeps that person's existing families and events (they don't block);
  - a new event added afterwards to that matched, restored person (doesn't block);
  - a changed record (refused);
  - a new citation on an otherwise unchanged imported source (refused with the citation
    named, nothing changed);
  - a new child link to an imported person (refused).
- Rendered tests of the review: matches with their band reasons, conflicts with choices,
  a family choice, and accept all.

### E5 — Phase 5: Collaboration depth

#### FT-040 — Comments

Attach comments to a person, event or photo.

`To do · P3 · #38`

#### FT-041 — Live presence / WebSocket updates

Collaborators see each other’s edits without refreshing.

`To do · P3 · #39`

### E6 — Phase 6: Delight

#### FT-050 — "How are we related?" calculator

`To do · P3 · #40`

#### FT-051 — Memory prompts

Text and voice answers are added to a person's bio.

`To do · P3 · #41`

#### FT-052 — Photo face-tagging suggestions

`To do · P3 · #42`

#### FT-162 — Browse family anniversaries on a calendar

- **Priority** P2
- **Status** Done · E6
- **Depends on** FT-004 (whole tree), FT-013 (visibility), FT-022 (mobile offline reading), FT-133 (life dates), FT-141 (date format) and FT-147 (marriage status).
- **Story** As a family tree member, I want to see birthdays, death anniversaries and wedding anniversaries together, so I can remember relatives and know when to reach out to family.

**Acceptance criteria**

- On web, Android and iOS, open a tree from **My trees** and choose **Calendar**
  in the tree toolbar, immediately after **Bloodline**. On phones, Calendar is
  part of the same horizontally scrollable row of views.
- Calendar replaces the tree canvas and keeps the view selector available.
  It opens in **Month** on the current month with today selected. Show eligible
  anniversaries across the entire tree, even when opened from a branch.
- Choosing the previous tree view in the toolbar restores its root, selection,
  canvas position and zoom without recentering or fitting the tree. If nothing
  was selected, leave the selection empty. This also applies after browsing
  dates or visiting a linked profile from Calendar.
- **Month** shows every day of the month in a grid. Mark dates with anniversaries.
  Selecting a date shows its complete list, including every occasion on a busy day.
- **Week** shows a seven-day agenda grouped by date. Start with the week containing
  the selected date, initially the current week. Both views use the device region’s
  first day of the week. Include days across month and year boundaries.
- Choose **Today** from any period to open a day view listing all of today’s
  anniversaries in the device’s local time zone. Previous and next move by one
  week or month in the corresponding view. Switching between Week and Month
  keeps the selected date in view. A recorded date stays on the same calendar day across time zones.
- Each entry identifies the occasion and shows the original date in the member’s
  date format. Link each displayed name to that person’s page. A wedding has one
  entry with both spouses’ names. Omit ages and elapsed-year counts.
- Include birthdays for living and deceased people and anniversaries of recorded
  deaths. Include only ongoing marriages, using the marriage’s recorded start date
  and the current status from FT-147. An end date or end reason excludes that marriage. A later
  marriage is assessed separately. Partnerships and unknown relationship types
  do not count as marriages.
- Repeat each eligible occasion annually on its recorded month and day. Require
  an exact year, month and day. Skip missing and partial dates, estimates,
  ranges and periods. Matching records for the same occasion count once. If dates conflict,
  omit that occasion and keep the person’s other eligible occasions.
- In leap years show February 29 on February 29 only. In other years show it on
  March 1, clearly labeled February 29, alongside any actual March 1 entries.
  Apply this rule consistently in Today, Week and Month.
- Respect server-side access for the selected tree. Omit hidden people and
  marriages with a hidden spouse from entries, counts, day markers and accessible
  labels. After a refresh, reflect date corrections, marriage endings and access
  changes. Switching accounts or trees clears the previous calendar.
- Distinguish a day or period with no anniversaries from a failed load. A failed
  load offers retry and a way back. On mobile, previously cached data follows
  FT-022’s read-only offline rules and displays the offline notice.
- Provide English and Spanish text and accessible labels. Make dates, controls
  and names usable on small screens, at large text sizes, with a screen reader
  and with a keyboard where supported.

**Verification**

- On web, Android and iOS, open **Ancestors**, select a person other than the
  root, zoom in and pan until the selection is off center. Open **Calendar**
  from the toolbar and check that an eligible anniversary outside the branch
  appears. Browse Week and Today, visit a linked profile, then return to
  Ancestors. Verify the same root and selection, the same card positions on
  screen and the same zoom. Repeat from **Whole tree** with no selection.
- Check the same tree in all three views with several occasions on one day,
  a deceased relative’s birthday and death, an ended marriage followed by a
  current one, duplicate records, conflicting dates and a hidden spouse.
- Check a week spanning December and January with Sunday and Monday starts,
  local midnight, and a February 29 wedding in 2027 and 2028. In 2027 it
  appears once on March 1 with its original date. In 2028 it appears once on
  February 29. Verify navigation, profile links, empty days, retry and offline
  reading on the supported clients.

Notifications remain in [FT-053](#ft-053--birthday--anniversary-reminders).
The calendar works without opting into reminders.

#### FT-053 — Birthday / anniversary reminders

`To do · P3 · #43`

This story covers notifications. Members can browse anniversaries independently
in [FT-162](#ft-162--browse-family-anniversaries-on-a-calendar). Reminder channels,
timing and preferences still need a decision.

#### FT-054 — Fan, hourglass, timeline, map views

`To do · P3 · #44`

#### FT-055 — Print/PDF charts and photo books

`To do · P3 · #45`

### E7 — Hardening & housekeeping

#### FT-123 — Brand the hosted Keycloak sign-in pages

`Done · P2 · E7` · **Requested:** 2026-12-03 · **Review:** [PR #42](https://github.com/jlvarona/family-tree/pull/42).

**User story.** As a person signing in to Family Tree, I see a recognizable,
readable sign-in page in English or Spanish on a phone or computer, with credentials
handled by the existing Keycloak sign-in flow.

**Acceptance criteria:**

1. Provide the `family-tree` login theme under `ops/keycloak/themes`, inheriting
   `keycloak.v2` forms and authentication scripts. Customize CSS, local brand assets,
   messages and the supported footer extension; do not copy the login form templates.
2. Match the shared client's green-and-cream palette. Include a tree mark/favicon,
   responsive layout, readable input text, password visibility control and visible
   keyboard focus. At 360 CSS px wide, the form fits without horizontal scrolling.
   Keep the light palette under both OS color preferences, including errors, alerts,
   focus/hover and disabled states. Error and alert text must meet 4.5:1 contrast.
3. Supply English and Spanish brand/title/footer messages. Fresh realms support
   `en` and `es`, default to English, and expose Keycloak's language picker. An OIDC
   `ui_locales` hint can request a supported language. Do not claim that the native
   app automatically supplies its selected language; that integration is unchanged.
4. Mount the theme read-only in local Compose and select it in fresh realm imports.
   Explain installation and theme/localization selection for existing realms, local
   cache settings, upgrade checks and rollback in the README. Installing the theme
   must not require replacing existing users, databases or realm settings.
5. Preserve authorization code + PKCE, callback handling, token storage and API
   audience enforcement. Do not change enabled authentication methods, session
   policy, email delivery, registration, recovery or MFA settings.
6. Document what is shared and what differs between platforms, plus the evidence
   actually collected. Track deployment and device validation separately.
7. Isolate Playwright and the live suite from normal server-test/check classpaths in
   an explicit `keycloakTest` source set/task. Regenerate live evidence on invocation;
   CI must verify non-skipped browser execution and retain reports/screenshots.

**Platform contract:**

| Platform | Page presentation and navigation | What this story changes |
| --- | --- | --- |
| Web | Keycloak page in the browser; the existing callback returns to the app | Hosted page styling, copy and language picker |
| Android | Keycloak page in a Custom Tab; closing it or using Back follows FT-020's cancellation handling; a successful callback returns to the app | The same hosted theme; browser controls and native navigation remain with Android |
| iOS | Keycloak page in `ASWebAuthenticationSession`; dismissing the sheet follows FT-021's cancellation handling; a successful callback returns to the app | The same hosted theme; system sheet controls remain with iOS |
| JVM desktop | The signed-in shared client is still a draft under FT-119 | No desktop host or native sign-in screen is delivered here |

**Verification and completion boundary:** four live `KeycloakBrowserTokenTest`
tests passed on disposable Keycloak 26.0/PostgreSQL: localized headings/assets,
invalid-password validation, successful PKCE sign-in/access-token API acceptance,
and rejection of ID/no-audience tokens. Browser checks covered English/Spanish,
a 360 px viewport and password visibility; rendering was also checked on disposable
Keycloak 26.7.1. The review follow-up added a dedicated CI job on both versions.
Since [the local Keycloak update](#2026-12-29--align-local-keycloak-with-railway),
the job covers EN/ES, light/dark and 360/1280 px on the production version.
Compose validation and `git diff --check` passed. These checks do
not prove an Android Custom Tab or an iOS sheet on a device. Optional recovery,
registration and MFA flows were inherited but not enabled or exercised. PR review
is still required; deployment and device verification are FT-124–FT-126.

**Out of scope:** a native credential form, a redesigned native welcome screen,
admin/account-console themes, app-driven locale synchronization and changes to
authentication policy. No schema migration.

#### FT-124 — Roll out the login theme to an existing Keycloak realm

`Draft · P2 · E7` · **Depends on:** FT-123 review/merge and selection of the target deployment.

**Review decision (2026-12-12):** rollout deferred until a target environment and
operator are identified. No environment selection or deployment is authorized here.

**User story.** As the operator, I can enable the reviewed theme in the existing
Family Tree realm and roll back its appearance while preserving accounts and sign-in.

**Acceptance criteria:**

1. Record the chosen environment, Keycloak version, deployment owner and current
   login theme/localization settings. Identify how the deployment persists its data;
   do not overwrite or reimport the realm. Only the chosen Family Tree realm changes.
2. Install the reviewed theme as a persistent read-only mount or image asset using
   that deployment's configuration. Select `family-tree`, enable `en`/`es` and set
   the agreed default. Keep production theme caching enabled.
3. From a fresh web sign-in, check both languages, keyboard navigation, password
   visibility, invalid credentials, successful return to the app and cancellation.
   Exercise every optional authentication flow already enabled in that environment
   (for example recovery or MFA); mark disabled flows explicitly as not applicable.
   Do not enable new methods just for the rollout.
4. Check rollback to the recorded previous theme/settings without replacing realm
   data, then restore the intended configuration. Record the deployed commit/version,
   checks and rollback result in the delivery log. Reference FT-125/FT-126 for device
   results; do not imply cross-platform release validation before those pass.

**Verification:** deployment configuration review and recorded before/after smoke
checks, including rollback. **Current evidence:** instructions exist; no existing
realm has been changed. This draft does not authorize deployment to an unspecified
environment.

#### FT-125 — Validate themed sign-in on Android

`Draft · P2 · E3` · **Depends on:** FT-123, existing FT-020 client, and a reachable test realm with the theme installed.

**User story.** As an Android user, I can read and use the branded page in the
Custom Tab, return to Family Tree after sign-in, or cancel without getting stuck.

**Acceptance criteria:**

1. Start sign-in from an Android build against the themed test realm. Record the
   Android version, device/emulator, browser provider, app build and theme commit.
2. Check English and Spanish under light/dark system preferences, including longer labels, the language picker, password
   visibility, the on-screen keyboard, scrolling, font enlargement and TalkBack
   reading order/labels. The browser's security/address controls remain usable.
3. Complete sign-in and verify the callback returns to the existing app session.
   Check invalid-password feedback, retry, Custom Tab close and system Back: cancel
   returns to a usable signed-out screen and another sign-in works. Repeat the
   existing activity-recreation/return scenario from FT-020 without changing its
   session-storage contract.
4. Record screenshots and results without passwords/tokens. File focused follow-up
   stories for failures; no native credential form or new authentication policy is
   part of this validation story.

**Verification:** a recorded Android walkthrough; the FT-123 browser viewport check
alone is insufficient. **Current evidence:** not run on Android for this theme.

#### FT-126 — Validate themed sign-in on iOS

`Blocked · P2 · E3` · **Depends on:** FT-123, a runnable FT-021 build on a Mac, and a reachable test realm with the theme installed.

**Review decision (2026-12-12):** defer device validation pending Mac/build availability.
Name a test owner and record the device and themed realm before resuming.

**User story.** As an iOS user, I can use the branded page in the system sign-in
sheet, return to Family Tree after sign-in, or dismiss the sheet and try again.

**Acceptance criteria:**

1. Build/run on a supported iOS simulator or device using a Mac. Record iOS version,
   device/simulator, app build, theme commit and any unresolved FT-021 build issues.
2. Check English and Spanish under light/dark system preferences, safe-area and keyboard layout, scrolling, enlarged
   text, password visibility and VoiceOver order/labels in `ASWebAuthenticationSession`.
   The system-controlled sheet and dismissal controls remain available.
3. Complete sign-in and verify the existing callback returns to the app. Check
   invalid-password feedback and retry, dismiss the sheet with Cancel, then start
   sign-in again. Check return from background during sign-in against FT-021's
   existing behavior. Preserve Keychain storage and session handling.
4. Record screenshots/results without credentials or tokens and file focused
   follow-ups for failures. Do not mark a Windows/browser preview as iOS verification.

**Verification:** a recorded iOS walkthrough after the Mac build succeeds.
**Current evidence:** not built or tested on iOS for this theme; Mac verification
remains a dependency, as documented for FT-021.

#### Other hardening stories

The remaining E7 stories cover server reliability, security and maintenance.

#### FT-060 — Keep private data out of routine server logs

`Done · P2`.
  Set the root level in `server/src/main/resources/logback.xml` to `INFO`. Keep
  verbose tracing opt-in for local debugging. Check application, JDBC/Exposed,
  and request logging during a person or event write. Logs should show operational
  status without bearer tokens, request bodies, or SQL bind values containing
  names, dates, locations, or notes.

#### FT-061 — `audit_log` JSON columns `text` → `jsonb`

Migrate `audit_log.before_json` and `after_json` from `text` to `jsonb`.

`To do · P3 · #47` — once something actually needs to query into them (deferred
  deliberately, see "Deliberate omissions" below).

#### FT-062 — Decide which citation source types come first

`Done · P2` — user
  decision (decisions table, "Source types (FT-062)"): the original seven stay, and
  notarial, military, immigration and cemetery records are added (V12, `SourceType`,
  English and Spanish labels; 2026-12-01 FT-062 entry).

#### FT-063 — Restore PostgreSQL integration tests on Docker

`Done · P1`.
  Testcontainers 1.21.4 ran the graph regression against a fresh PostgreSQL 16
  container on Docker Engine 29.7.2. Flyway applied the schema, the graph
  assertions passed, and teardown closed Hikari. The README has the Windows and
  Linux test commands.

#### FT-064 — Make compose host ports configurable

`Done · P2` — this dev
  machine runs Postgres (5432) and Keycloak (8081) for another project on the same host
  ports `docker-compose.yml` claims. Worked around manually today (session entry 7);
  parameterizing the ports (or a per-developer override file) would let both projects'
  stacks coexist without a manual `CREATE ROLE`/`CREATE DATABASE` each time.

  Implemented: `FAMILY_TREE_POSTGRES_PORT` and `FAMILY_TREE_KEYCLOAK_PORT` (defaults
  5432 and 8081) set the published host ports, optionally from a git-ignored `.env`;
  container ports and the default rendering are unchanged. The README documents the
  settings that move together (`DB_URL`, `OIDC_ISSUER`, the web `config.json` issuer)
  and the issuer's role in account identity. See the FT-064 delivery entry.

#### FT-065 — Enforce tenant isolation in graph routes and PostgreSQL

`Done · P1`. In `server/graph`, require the authorized tree ID for
  resource lookups and constrain each anchor, join, and recursive step in the
  ancestor/descendant queries. Scope person event reads and embedded places. For
  event creation, resolve the event's person or union and optional place in that
  tree. For union creation, scope both partners. For child links, scope the union
  and child, including the union returned in the response and audit snapshot.

  Add a new Flyway migration for composite same-tree foreign keys on union partners,
  child links, event subjects and places, and membership's linked person. Add
  `tree_id` to `union_child` and `citation`, backfill from the parent union or source,
  and constrain citation's source in the database. Resolve the polymorphic citation
  target in FT-002. Preflight existing references, including citation targets, and
  stop with actionable diagnostics if any are inconsistent. Resolve such data
  explicitly before enabling the constraints. Update Exposed mappings and the
  database reference with the migration.

  **Acceptance:** using tree A and IDs from B yields the same `404` as a missing
  resource within A, with no data from B or mutation/audit in either tree. Direct
  inserts with cross-tree references fail database constraints. Test malformed
  historical links in the migration preflight and normal same-tree graph traversal.

#### FT-066 — Apply living-person privacy across API responses

`Done · P1`.
  After FT-065 and FT-068, reuse one visibility policy for current routes. Owners
  can see full details in their own tree. For other active members, project hidden
  living people as a private placeholder, omit their events, and suppress union
  dates when a participant is hidden. Keep safe graph links needed to render the
  tree. Exclude hidden people before duplicate scoring, including matches that
  would reveal an identity through a score. Use the same projections for FT-004
  and extend the policy for grants in FT-013.

  **Acceptance:** owner responses retain the expected details. An active non-owner
  sees placeholders in person and branch views, no private event dates, places or
  notes, and no private union dates. Test the duplicate response with a known
  hidden name at the policy boundary as well as the route, since FT-068 denies
  non-owner create requests in Phase 1.

#### FT-067 — Require API audience on Keycloak access tokens

`Done · P1`.
  Configure the resource-server audience in `AuthConfig.kt` and make it configurable
  for deployment. Configure the Keycloak realm/client mapper so the browser client's
  access tokens include that audience. Validate audience and that the credential is an
  access token in addition to existing signature, issuer, and time checks. Update
  the realm setup instructions for existing local installations.

  **Acceptance:** a correctly signed, current access token intended for the API
  succeeds. Signed tokens with a missing or wrong audience, ID tokens, and expired
  tokens return `401`. Verify the browser client's Keycloak token against a real
  API request.

#### FT-068 — Require active membership and authorize writes separately

`Done · P1`. In `TreeRepository` and `TreeService`, query active
  memberships for both tree lists and tree-specific access. Introduce a distinct
  check for writes to an existing tree and require the active caller to be the
  owner during Phase 1. Apply it to people, unions, child links, events, places,
  and sources. Use the same policy for later mutations until FT-012 and FT-014
  supply grant and proposal handling. Tree creation still creates the caller's
  active owner membership in the creation transaction.

  **Acceptance:** an invited account cannot list, read, or change that tree.
  An active non-owner can read viewer-safe data and receives `403` for every
  current mutation under that tree. An active owner can complete existing create
  and read flows.

#### FT-069 — Complete transactional audit coverage

`Done · P2`.
  Wrap `PlaceService.createPlace` in one Exposed transaction with its
  `AuditLogRepository.append`. Record the tree, actor, place ID, `CREATE`, a null
  before snapshot, and the serialized created place as the after snapshot.
  Check that existing tenant creation paths preserve their audit coverage.

  **Acceptance:** a successful place create has exactly one matching audit entry.
  A failed audit write rolls back place creation, and a rejected request adds
  neither a place nor an audit record.

#### FT-070 — Return structured client errors for invalid inputs and duplicate links

`Done · P2`. Parse path and request body UUIDs through field-aware
  validation. Map invalid enum values such as `CreatePersonRequest.sex`, and
  malformed JSON, to structured `400` responses through `StatusPagesConfig`.
  Compare parsed UUIDs when checking whether union partners are the same. Map the
  specific duplicate union-child key conflict to `409`, including concurrent
  requests. Avoid exposing database exception text.

  **Acceptance:** table-driven route cases cover malformed IDs and enums,
  invalid JSON, an unknown valid ID (`404`), and a repeated link (`409`).
  A concurrent duplicate attempt leaves one link and one audit record.

#### FT-071 — Correct uncertain and inverted date bounds

`Done · P2`.
  In `:core`, change `Validation.validateDateOrder` to reject a range only when
  the earliest possible start is later than the latest possible end. In
  `GedcomDateParser`, preserve the display text and omit bounds for a reversed
  `BET … AND …` expression or an unsupported calendar year. Avoid throwing on
  out-of-range numeric input and guard approximate-year arithmetic.

  **Acceptance:** unit tests cover two same-year dates, overlapping bounds,
  clearly reversed bounds, a reversed `BET` expression, and out-of-range years.
  Existing English and Spanish date parsing continues to pass.

#### FT-072 — Require authenticated PostgreSQL regression tests in CI

`Done · P1`. Use the test environment from FT-063 and add Ktor
  `testApplication` route tests backed by a clean PostgreSQL 16 Testcontainer
  with Flyway migrations. Authenticate through the production verifier using
  test-signed JWTs and a controlled JWKS. Seed two trees, separate owners,
  an active non-owner, and an invited account. Exercise the acceptance cases
  from FT-003 and FT-065 through FT-068, plus the existing graph integration test.
  Add the core and server test tasks to pull request CI and make the job a
  merge gate. Extend coverage with tests from FT-069 through FT-071 as they land.

  **Acceptance:** CI executes the tests against real PostgreSQL, fails on a
  deliberate cross-tree regression, and passes with the fixes. The test run
  uses disposable data and test keys.

---

### E8 — Intuitive relationship editing (Draft)

**Intent.** Let a person establish a family relationship by connecting the people
they are looking at, then describing that connection. The current global *Link
child* form requires choosing a parent, optional other parent, union, child, and
child type from scratch. It also creates unions inside that child-link flow;
users need a clear way to create a partnership even when no child is being added.

**Status and scope.** The web and Android Milestone A workflow is implemented; FT-118 (iOS) is deferred pending a Mac, and FT-121 remains in progress for Milestone B. FT-111, FT-112 and FT-142 are Done (per-parent relationships modelled, stored, edited and shown, 2026-12-12), and FT-122 is Done (combined proposals, 2026-12-13); FT-121 #26 follows. FT-118 is #25 and FT-030 is #27. The entries below distinguish proposed acceptance criteria from shipped behavior.
The interaction direction was accepted by the user on 2026-12-02. Detailed model,
migration, navigation, and delivery decisions below are reviewable proposals.
Existing architecture and the database reference later in this document continue
to describe the implemented system until implementation stories change it.

**Milestones (user decision, 2026-12-02 review).** E8 ships in two milestones so the
usability fix does not wait for the model change:

- **Milestone A — the new workflow on the current model:** FT-110, FT-113, FT-114,
  FT-115, FT-120, then FT-116, FT-117, FT-118, closed by FT-121's Milestone A
  walkthrough. The editor records one relationship of the child to the family (the
  existing `UnionChild.relation`), which already covers a child of two parents with
  the same relationship, one known parent, and adoptive/foster families alongside
  the birth family (a child can belong to several families).
- **Milestone B — a relationship type for each parent:** FT-111 and FT-112, then the
  shared editor gains per-parent fields (FT-114 is built so that is a small change),
  FT-120 edits each parent's type, and FT-121's Milestone B walkthrough. This is what
  records "biological child of Ana, stepchild of Luis" in one family.
- **Combined proposals (FT-122)** are Done (2026-12-13): a relationship save that needs
  approval *and* a new family is queued as one proposal, approved or rejected whole.
- **Outside E8:** FT-119 (a signed-in native desktop host) is a standalone story; it
  reuses E8's shared editor when it lands and does not block closing E8.

Milestone A is ordered ahead of FT-030 (Stripe) on the board: #18–#25 (approved by the user, 2026-12-02).

#### Intended experience

1. Select a person and choose **Add relationship / Connect to…**, or drag from
   that person's explicit connection handle onto another person's card.
2. A contextual editor opens with both people already selected. It asks whether
   they are partners, **Ana is a parent of Sofia**, or **Sofia is a parent of Ana**.
   Drag direction, screen position, age, name, and sex never decide parenthood.
3. For partners, choose the relationship type and optional start/end dates. A
   partnership can be recorded without adding a child. Dates may remain unknown;
   approximate dates use the existing date parser rather than requiring exact days.
4. For parenthood, confirm who is the parent and child. Choose biological,
   adopted, step, or foster for each specified parent (Milestone B; until then one
   relationship of the child to the family, which applies to both parents). Choose an optional second
   parent from existing partner/family connections, search the tree, create a
   person, or leave that parent unspecified. No marriage is inferred from parenthood.
5. The other-parent list puts existing partners first, with visible relationship
   type/dates to distinguish them. It is not restricted to those people. If several
   family records match the same pair, ask which one; do not silently reuse or
   create a family. Unknown parenthood does not create a fictional person record.
6. A child can also be connected directly to an existing couple's connector or
   family junction. That preselects the family, while still asking for each
   parent's relationship type. The saved drawing connects the child to the family
   junction, even if the initiating gesture ended on just one parent.
7. Preview the intended connection, names, direction, types, and dates before
   **Save**. A draft line is visually different and is not stored. Show **Submitted
   for approval** for a proposal; do not render it as a saved family relationship.
8. Selecting an existing connector opens its details and editing actions. Removing
   a relationship unlinks records; it never means deleting a person.
9. Shortcuts from a selected person (tree panel/sheet and person page): **Add
   partner**, **Add parent**, **Add child**, **Add sibling**. Each opens the same
   editor with one end filled in. *Add sibling* is not a sibling relationship type:
   it asks which parents the two share, **both** or **one**, and links the new or
   chosen person as a child of the right family. Both shared: one of the sibling's
   families (a choice when there are several). One shared (a half-sibling): pick the
   shared parent, then a different second parent or leave it unspecified; reuse that
   pair's existing family or create one. Example: Sofia is a child of Ana + Luis; her
   half-brother born to Ana + Pedro is linked to Ana + Pedro (or Ana alone if the
   other parent is unknown), never to Ana + Luis.
10. On pointer devices, dragging from a person's handle into empty canvas offers
    **New person as Ana's partner / child / parent**: a short person form (with the
    existing duplicate check), then the editor, so adding and connecting are one gesture.

Example of the family junction (labels are illustrative, localized in the app):

```mermaid
flowchart TB
    Ana[Ana] --- Family["Marriage · 1998–2012"]
    Luis[Luis] --- Family
    Family --- Sofia[Sofia]
```

The editor, relationship details, and accessible description explain whether Sofia
is biological, adopted, step, or foster to **Ana and Luis separately**. One label
on the family connector must not falsely imply that both parent-child types match.

#### Shared rules and boundaries

- Preserve `Union` / `UnionChild` family grouping. Parent-specific relationship
  details belong within that grouping, not new parent/child columns on `Person`.
  The current single `UnionChild.relation` is insufficient for mixed parent types.
- Do not guess a marriage, a biological relationship, a second parent, a parent
  role, or historical evidence. Use explicit choices and allow unspecified values
  only where the agreed domain contract supports them. For a two-person connection,
  choosing the two people does not yet choose their relationship type.
- Keep automatic tree layout. Dragging a connector is an editing gesture, not a
  requirement to move cards or manually route saved lines. No general flowchart
  editor, free-form relationship labels, or persistent manual positioning in E8.
- Support existing-person search when the target is not on the current canvas;
  users do not have to switch branch views or lose their draft to find a person.
- Reuse server authorization, redaction, audit, proposals, optimistic versions,
  and graph validation. UI affordances do not grant access. A relationship may
  change branch reach; it must not silently reveal private people or expand access.
- A second parent is optional. Do not impose a new global two-parent limit: a
  child may have several family connections, including biological and adoptive
  families. Do not merge these connections just because a person occurs in both.
- Save is explicit; dropping a line, changing a selection, or dismissing an editor
  writes nothing. Duplicate submissions and retries must not create duplicate
  unions or child links. Pending approval is distinct from offline queuing.
- Offline remains read-only. Explain why saving is unavailable, keep an unsaved
  draft in memory while the session remains valid, and offer retry when online;
  do not automatically submit it on reconnect. Session end drops private draft data.
- English and Spanish, keyboard operation, screen-reader descriptions, visible
  focus, generous connection hit areas, and non-color-only status are part of each
  story. Users must be able to complete everything without dragging.
- Graph validation lives in `:core`, so the editor's checks and the server's
  enforcement agree: refuse a person as their own parent or partner, refuse a cycle
  (someone becoming their own ancestor), refuse a duplicate child link to the same
  family, and warn (not refuse) when a child would have more than two biological
  parents across all their families.
- No new sibling/cousin/grandparent edge types: those relationships derive from
  parent/family connections (*Add sibling* is only a shortcut to a family link). Citation authoring, relationship photos, arbitrary
  guardianship types, and time-bounded foster/adoptive placements are outside this
  draft unless the user expands scope. Partner start/end dates are included.

#### Platform usage and navigation differences

Input capability and available width determine presentation; an OS name does not
force a phone layout on a tablet or touch behavior on a mouse-driven window.

| Surface | Start a connection | Relationship editor | Cancel, back, and focus | Platform story |
| --- | --- | --- | --- | --- |
| Web, wide window with mouse/trackpad | Drag an explicit handle, or choose Connect to… and click/search the target; keyboard alternative always present | Anchored popover where space allows; constrained dialog when it would clip | Escape cancels target selection; editor dismissal checks dirty fields; browser Back handles the active editor before leaving the tree; restore focus to the source | FT-116 |
| Web on a phone/touch device | Tap a person → Add relationship → tap/search target; no hover or precise drag required | Bottom sheet, expanding to a full-height editor for forms/search/keyboard | Visible Back/Cancel; browser navigation follows the same draft-discard rules; no native Android/iOS gesture assumptions | FT-116 |
| Android phone | Tap-to-connect is primary; scrolling and pinch remain navigation gestures | Bottom sheet with a full-height search/form state when needed; respects keyboard and system insets | System/predictive Back unwinds search → editor → target mode before existing pane/tree navigation, with discard confirmation where needed | FT-117 |
| Android tablet / large or mouse-driven window | Same tap path; optional explicit-handle drag for pointer users | Adaptive dialog/panel without hiding the relevant family; no hover-only actions | Same Android Back order; state survives rotation/resizing with no automatic save | FT-117 |
| iPhone | Tap-to-connect is primary; no long-press/drag requirement | Sheet with space for form/search and keyboard | Visible Back/Cancel; sheet swipe-to-dismiss and edge-back must not discard dirty fields silently or unexpectedly navigate the underlying tree | FT-118 |
| iPad / pointer input | Tap path plus explicit-handle drag where supported | Anchored/adaptive presentation with a dialog fallback; usable in split view | Same discard and focus rules; no dependency on hover, and no assumptions of full-screen width | FT-118 |
| Native JVM desktop (currently starter UI) | After an authenticated shared-client host exists: handle drag, Connect to… click/search, and keyboard | Shared adaptive editor with desktop pointer/focus behavior | Escape and app Back handle editing state first; window close/sign-out follow agreed discard and privacy rules | FT-119 (standalone, outside E8) |

**Navigation contract to prototype.** Search or nested person creation returns to
the editor with its draft intact. Back from the editor returns to the connection
selection stage when relevant; cancel exits the entire flow. Confirm before a
dirty draft is discarded. Saving closes the editor, selects the saved relationship,
and preserves tree context/zoom as far as layout changes permit. On a person page,
the same actions return to that page rather than unexpectedly navigating to the
tree. Browser reload/process termination do not promise durable draft recovery;
web may warn on reload where supported, and no private draft is written to an
unapproved storage mechanism. FT-110 resolves the exact state transitions.

#### Review decisions and delivery order

Resolve these in FT-110/FT-111 and record approved decisions in
`docs/concept-architecture.md` before implementation depends on them:

1. **Partner vocabulary and history** (decide in FT-110): today's union types are
   `MARRIED`, `DIVORCED`, `PARTNERS` and `UNKNOWN`, and `DIVORCED` mixes the kind of
   relationship with how it ended. Recommended: types Marriage / Partnership /
   Unknown, plus an optional **end reason** (divorce, separation, death, unknown)
   beside the end date, mapped from existing `DIVORCED` records by a new migration
   (Marriage + divorce). Milestone A may keep the four existing types until this is
   decided. Adding an end date must not automatically assert divorce or a partner's
   death. Preserve distinct records for repeated relationships with the same person.
2. **Parent-specific values:** proposed initial types are biological, adopted,
   step, foster, and an explicit not-yet-specified state if required. Decide how
   the editor presents a recorded parent whose relationship type is unknown.
3. **Existing data (latest user decision, 2026-12-04):** all current data is
   disposable test data. Incompatible or erroneous records may be discarded or
   the test database reset; no legacy-preservation, backfill or review workflow
   is required. Do not invent two parent assertions from an ambiguous old value.
   Schema changes still use new Flyway migrations.
4. **Traversal and permissions:** retain current family-edge branch/home-branch
   behavior by default. Distinguishing biological vs. social ancestry for views
   is a separate product decision; E8 must not silently change granted access.
5. **Complete saves and proposals:** one user confirmation must have one coherent
   result, including when a new family and a child link are required. FT-113 saves
   a new family plus child link in one transaction; today a proposal holds exactly
   one graph operation, so queuing that combination as one proposal is new work
   (FT-122). Until FT-122, such a save that needs approval is refused clearly.
6. **Draft dismissal:** confirm the navigation contract and platform presentations.
   (Native desktop readiness moved to the standalone FT-119.)

Suggested sequence after approval:

- **Milestone A:** FT-110 → FT-113 → FT-114 → FT-115 → FT-120; then FT-116, FT-117
  and FT-118 can proceed independently (each exercises FT-120); FT-121 (Milestone A
  walkthrough) closes the milestone.
- **Milestone B:** FT-111 → FT-112 → per-parent fields in FT-114/FT-120 → FT-121
  (Milestone B walkthrough), which closes the epic.
- **FT-122** after FT-113, in either milestone. **FT-119** stays outside E8.

This dependency order does not reschedule existing stories.

#### FT-110 — Prototype and agree the relationship editing contract

`Done · P2 · E8 (Milestone A)` · **Depends on:** existing E1/E2/E3 behavior and the user's review (approved 2026-12-02).

**User story.** As someone building a tree, I can understand how to add a partner,
parent, or child by working from the people I recognize, without knowing what a
database union is.

**Acceptance criteria:**

- Provide reviewable prototypes for pointer, keyboard, phone touch, and tablet
  input, showing both tree and person-page entry points and the platform table above.
- Walk through: a partnership with dates and no child; a biological child of two
  parents; one known parent; Ana as biological parent and Luis as stepparent; foster
  and adoptive families alongside the biological family; repeated partnerships;
  existing people off canvas; and creating a missing person within the flow.
- Include both drag directions, a drop on the couple connector, ambiguous existing
  families, duplicate connections, read-only/offline state, proposal submission,
  dirty dismissal, and returning from nested search/person creation.
- Agree field labels, explicit role confirmation, unknown values, preview states,
  Save/Cancel behavior, and a state-transition table for each platform's Back action.
- Include the *Add partner / parent / child / sibling* shortcuts and, on pointer
  devices, dragging into empty canvas to create a person. Walk through *Add sibling*
  for a full sibling (both parents shared) and a half-sibling with one shared parent
  and a different or unspecified second parent (Sofia of Ana + Luis; her half-brother
  of Ana + Pedro is linked to Ana + Pedro, not Ana + Luis).
- Decide the partner vocabulary and end reason (review decision 1).
- Capture remaining model/migration decisions as explicit questions
  for the user. Record answers before dependent implementation; prototypes and
  planning do not change the implemented architecture or schema.

**Verification:** user walkthrough of the example tasks, plus keyboard-only and
screen-reader navigation review. Retain the approved examples as release scenarios.

**Delivered for review (2026-12-02):** the contract in
[`docs/design/relationship-editing.md`](design/relationship-editing.md) and the
prototype in `docs/prototypes/relationship-editing/` (see the FT-110 session entry).

#### FT-111 — Model each parent's relationship to a child

**E11 clarification (user, 2026-12-04):** independent types must preserve each
child's biological parents when a blended family is added. All existing data is
now confirmed disposable test data: incompatible records may be discarded instead
of preserved or reviewed. E11 reuses this story, then FT-112 and FT-142.

`Done · P2 · E8 (Milestone B)` · **Depends on:** FT-110 and approval of the model decisions (given 2026-12-12).

**User story.** As a family historian, I can record that the same child has different
relationships to the two adults in a family, without falsifying either relationship.

**Acceptance criteria:**

- Define pure `:core` types, validation, and API DTO contracts for parent-specific
  relationship details attached to the existing Union/UnionChild grouping. No
  direct parent/child columns on Person; no schema change in this story.
- Support biological/adopted/step/foster combinations, an optional second parent,
  and multiple family connections for the child. Specify unspecified-type semantics.
- Distinguish membership of the family from each parent's relationship assertion;
  adding a second parent must not copy the first parent's type without confirmation.
- Specify how replacing/removing a union partner affects that partner's child
  details: no assertion may silently transfer to a different person or disappear.
- Document the test-data reset/discard approach and current API contract,
  branch/home-branch traversal, side shortcuts, duplicate scoring and merge conflict semantics.
  Legacy-client compatibility and legacy-value backfills are not required.
  Preserve existing access rules unless the user approves a separate change.
- Define how activity, revert, proposals, and future GEDCOM mapping identify these
  facts. Implementing GEDCOM import/export remains FT-031/FT-032.

- Extend the shared `:core` graph validation (see *Shared rules*) to per-parent
  facts: no parent assertion for an adult outside the family, no cycle, and the
  more-than-two-biological-parents warning counted per parent.

**Verification:** core tests for mixed parent types, one parent, multiple families,
role reversal, self-parenting/cycles, partner replacement and merge conflicts.
No legacy-value preservation tests are required. Update the approved decision and architecture documentation.

**Outcome (2026-12-12):** the `:core` model, rules and DTO contract are built; the server and apps are unchanged (family-level relation) until FT-112/FT-142. User decisions: Not specified is an explicit choice stored as no entry; replacing or removing a partner with recorded entries is refused; the entries are fields of the child link. Contract: [relationship editing §10](design/relationship-editing.md#10-a-relationship-for-each-parent-ft-111-contract-milestone-b); see the session entry "FT-111 Model each parent's relationship to a child".

#### FT-112 — Migrate and persist parent-specific relationship types

**Test-data policy (latest user decision, 2026-12-04; E11):** existing data is
all test data and can be discarded if incompatible or erroneous. This supersedes
the earlier preservation/unconfirmed policy. No legacy-value backfill or review
workflow is required; FT-111 defines the parent-specific model and API contract.

`Done · P2 · E8 (Milestone B)` · **Depends on:** FT-111; test-data discard policy confirmed.

**Outcome (2026-12-12):** built together with FT-142 (user decision). V17 discards every child link and the proposals and retry records of child-link writes, and stores each parent's relationship in `union_child_parent`; the API carries `parents` on links and requests; union updates refuse a departing partner with a recorded relationship; merges and reverts work per parent. See the session entry "FT-112 and FT-142 Per-parent relationships, stored, edited and shown".

**User story.** As a tree owner, I can persist independent parent-specific
relationships reliably; obsolete test data need not be carried into the new model.

**Acceptance criteria:**

- Add new Flyway migrations only; represent the agreed parent-specific facts with
  same-tree constraints and stable identities/versions as needed by FT-111.
- Discard incompatible test records or reset the test database if needed; do not
  build legacy-value preservation, provenance backfills or a review workflow.
  Never invent parent-specific assertions from ambiguous old family values.
- Implement repositories and read projections for new and existing records; show
  mixed types accurately on tree/person views without leaking hidden people.
- Persist versioned, audited writes and cover retry/stale behavior, proposals and
  approval, activity/revert and offline-cache compatibility (also required by
  tracking issue #59). FT-142 owns the user-facing per-parent editor.
- Update topology writers, union-partner edits/deletes, person merges, and cache
  invalidation so no parent detail points at an adult outside its family record.
- Document the schema deployment and any test-data reset/discard step. Keep the
  current API safe against writes that would flatten different parent types;
  supporting old client versions is not a requirement for this test-data rollout.
- Keep the database reference as the actual applied design, adding migration and
  verification details when this work ships, not while it is still a draft.

**Verification:** Testcontainers fresh-schema and schema-application tests,
tenant foreign-key failures, redacted reads, and merge/delete regressions.
Verify any reset/discard procedure against synthetic test data; byte-for-byte
legacy preservation is not required.

#### FT-113 — Save a new family and child link in one step

`Done · P2 · E8 (Milestone A)` · **Depends on:** FT-110. Milestone B extends it to
per-parent types after FT-111/FT-112.

**User story.** As an editor, saving the relationship I reviewed either completes
that intended change or explains what needs approval/correction, without leaving
an accidental partial family or creating duplicates on retry.

**Scope.** Most writes the editor needs already exist (union create/update/delete with
dates, child-link create/update/delete). What is missing is saving a **new family and
a child link in one step**: today the client creates the union, then the child link,
in two requests, and a failed second request leaves the union behind (the *Link child*
form's `createdUnionId` retry works around this).

**Acceptance criteria:**

- Add one coordinated operation that creates a family (partners, type, dates) and
  links the child to it in a single READ COMMITTED transaction, under the same
  locks, write checks and audit as the existing union and child-link writes. A
  failure rolls back both: no empty union is left by a failed save.
- Reuse the existing routes for every other edit (partnership-only create, union
  update/delete, child-link create/update/delete); no parallel write path.
- Retries are safe for **every create the editor sends**: the coordinated save,
  partnership-only creation (the existing union-create route, which today inserts a
  fresh union ID on each call) and child-link creation. Each save carries a
  client-generated request ID, created once per user confirmation and reused for
  every retry of it. The server records it with the write in the same transaction; a
  repeated delivery of the same request ID returns the first result (same records,
  no new audit entry) instead of creating a second partnership, family or link.
  Extending the existing routes with an optional request ID is fine; clients that
  omit it keep today's behavior.
- A repeated delivery is told apart from an intentional new relationship by the
  request ID alone, never by matching the partner pair: repeated partnerships between
  the same people (married, divorced, remarried) stay supported, and a new
  confirmation always gets a new request ID. Reusing a request ID with a different
  body is a `409`. Optimistic versions and stale-record `409`s as today.
- Enforce tenancy, current permissions, living-person redaction, the `:core` graph
  validation (self-links, cycles, duplicate links; the biological-parent warning is
  returned for the editor to show), and reach/expansion rules in the authoritative
  transaction. Preserve the default-off sharing gate and current refusals while off.
- Approval: a partnership-only or link-only save that needs approval queues as
  today's single-operation proposal (`202`). The **coordinated** save cannot be
  queued yet (a proposal holds exactly one graph operation): when it would need
  approval, refuse it with a clear structured error explaining that the family must
  be created by someone who can approve it first, or wait for FT-122. Nothing is
  written in that case.
- Audit every applied write, keep graph-generation/cache rules, and support activity
  and revert for the coordinated save (each audited record reverts as today).
- Return structured errors usable by the editor without exposing hidden identities.
- Milestone B: carry per-parent types through the same operations once FT-112 ships.

**Verification:** authenticated route/repository tests for success, rollback of the
coordinated save, lost-response retries (the server commits, the response is dropped,
the client retries with the same request ID: one record and one audit entry) for the
coordinated save, partnership-only creation and child-link creation, a second
intentional partnership between the same pair with a new request ID (two records), a
reused request ID with a different body (`409`), duplicates, conflicts, cross-tree
references, grants/revocation, privacy, the refused-needs-approval case with nothing
written, and revert.

#### FT-122 — Queue a combined relationship change as one proposal

`Done · P2 · E8` · **Depends on:** FT-113; scheduled after FT-111 → FT-112 → FT-142. **Tracking:** [#72](https://github.com/jlvarona/family-tree/issues/72).

**Outcome (2026-12-13):** built as specified; see the session entry "FT-122 Queue a new
family with its child as one proposal". User decisions: revert per part, and a graph
changed since queuing refuses approval with the replayed write's usual error.

**User story.** As a contributor outside the branch, I can propose "a new family with
this child" in one step, and the reviewer approves or rejects it as a whole.

**Acceptance criteria:**

- Extend change proposals (FT-014) with a composite operation: the new family and its
  child link stored as one proposal with one base state, one set of subjects and one
  review decision (approved or rejected as a whole; no partial approval).
- Approval replays FT-113's coordinated operation in `REVIEW` mode with every existing
  reviewer and proposer-exposure check; a stale or invalid graph is a `409` with
  nothing written.
- Redacted review content in the proposals pane describes both parts in plain
  language (family partners, type and dates; the child and relationship), following
  the existing `ProposalContext` rules: no raw IDs, hidden people stay private.
- The editor's FT-113 refusal is replaced by **Submitted for approval**.
- Activity, revert and withdrawal work for the composite proposal like single ones.

**Verification:** core rule tests and authenticated route tests for create, approve,
reject, withdraw, stale replay, branch-owner and tree-owner review, privacy of the
review content, and the editor's queued state.

#### FT-114 — Shared contextual relationship editor and person chooser

`Done · P2 · E8 (Milestone A; per-parent fields in Milestone B)` · **Depends on:**
FT-110, FT-113 (per-parent fields: FT-111/FT-112).

**User story.** As an editor, I describe the connection between preselected people
in a short, readable form rather than reconstructing the family in global pickers.

**Acceptance criteria:**

- Use one shared editor/state machine for canvas gestures, Connect to…, the
  selected-person shortcuts (tree panel/sheet and person page) *Add partner*, *Add
  parent*, *Add child* and *Add sibling*, and existing-relationship editing.
- *Add sibling* resolves to a parent/family link and first asks which parents are
  shared, with no default, so the shortcut cannot assert the wrong parenthood:
  - **Both parents:** list the sibling's families (a single one preselected,
    several need a choice) and link the person as a child of the chosen family.
  - **One parent (half-sibling):** choose the shared parent from the sibling's
    parents, then the other parent with the same chooser as *Add child*: a different
    existing person, a new person, or unspecified. Reuse that pair's (or that single
    parent's) existing family, asking when several match, or create one through
    FT-113's one-step save. It never links to a family the sibling belongs to with a
    different second parent.
  - The sibling has no recorded parents: explain that a parent must be added first,
    offering *Add parent* for the sibling.
  - Example (also an FT-110 scenario): Sofia is a child of Ana + Luis; her
    half-brother born to Ana + Pedro goes to Ana + Pedro (or Ana alone when the other
    parent is unspecified), not to Ana + Luis.
- Preselect people, offer explicit named parent/child direction choices and a
  swap action, and show fields only for the chosen relationship category.
- Partnership fields include type and optional approximate/exact start/end dates.
  Parenthood fields name the child and the parents. Milestone A: one relationship of
  the child to the family (birth, adopted, step, foster), labelled as applying to
  both parents. Milestone B: a separate type for each specified parent. Keep the
  parenthood section structured per parent from the start, so Milestone B adds fields
  rather than reworking the editor.
- Show the `:core` validation results inline: refusals (self-link, cycle, duplicate
  link) block Save; the more-than-two-biological-parents warning asks to confirm.
- Rank existing partners/families first for the optional other parent, displaying
  only authorized labels/dates. Also allow whole-tree search, create person, and
  leave unspecified. Multiple matching family records require an explicit choice.
- Search and nested person creation return to the original draft. Use existing
  duplicate-person checks; clearly explain if creating a person is a separate
  saved write and that cancelling the relationship does not delete that person.
- Display a plain-language summary before Save, field-level errors, coherent
  progress, retry, conflict review, applied success, and submitted-for-approval state.
- Hold drafts in session memory with stable record IDs, discard them on session
  end/tree change, and drop late responses from an earlier draft or account.
  Offline drafts never auto-save or become an offline upload queue.
- Preserve a usable non-drag entry point throughout rollout; replace the old
  global Link child form only when the new path is available and verified.

**Verification:** shared controller/form tests for every example and failure path,
including changing role/type after filling fields, retry after a queued/failed save,
and navigating away or signing out while a person search/save is outstanding.

#### FT-115 — Family connectors, relationship selection, and draft previews

`Done · P2 · E8 (Milestone A)` · **Depends on:** FT-114 (mixed per-parent display: FT-111).

**User story.** As someone viewing the tree, I can see which family a connection
belongs to and select or preview it without precisely targeting a thin line.

**Acceptance criteria:**

- Give rendered partner connectors/family junctions/child branches stable record
  associations and generous hit targets, independent of decorative line segments.
- Support starting from a person or dropping a child onto an existing family
  connector; visually highlight the proposed target before accepting the gesture.
- Pointer devices: a drag from a person's handle that ends on empty canvas offers
  *New person as [name]'s partner / child / parent*; choosing one opens the short
  person form (existing duplicate check), then the editor with both people filled.
  Cancelling at the editor explains that the new person was already saved.
- Render a temporary draft distinctly, provide a readable relationship summary,
  and show mixed parent types in details/accessibility text without implying the
  same type applies to both parents. Do not rely on color alone.
- Preserve automatic layout and usable pan/zoom. Resolve hit testing in transformed
  coordinates after zoom/scroll, and disambiguate overlapping relationship targets.
- Cancelling/removing a draft leaves the saved tree unchanged. Rejected or queued
  changes are not drawn as applied relationships; refreshing reloads server truth.
- Preserve selected people/family and viewport context after a save where possible.
  Off-canvas targets remain available through search without changing the branch.

**Verification:** layout/hit-target tests at several zoom levels, one-parent and
multi-family cases, repeated unions, private placeholders, and representative large
trees; manual pointer/touch checks are owned by FT-116–FT-118.

#### FT-116 — Web: pointer, keyboard, touch, and browser navigation

`Done · P2 · E8 (Milestone A)` · **Depends on:** FT-114, FT-115; verify FT-120 when integrated.

**User story.** As a browser user, I can connect people with a mouse, touch, or
keyboard and navigate the editor without losing work unexpectedly.

**Acceptance criteria:**

- On wide pointer layouts, reveal connection handles on selection/focus as well
  as hover. Drag draws a preview and opens the editor only on a valid target, or,
  ending on empty canvas, offers the new-person choices (FT-115).
  Ordinary card selection and canvas navigation remain available.
- Provide Connect to… → click target/search, plus a fully keyboard-operable path
  with named controls, visible focus, predictable tab order, and Escape cancellation.
- On narrow/touch browsers use the phone tap workflow and adaptive sheet/full-height
  form. No hover, native-app Back API, or precise drag gesture is required.
- Keep popovers/dialogs within the viewport; account for zoom, resizing, virtual
  keyboard, and scrolling. Restore focus to the initiating control after dismissal.
- Integrate nested search/editor/target-selection state with browser Back/Forward
  and route handling under the FT-110 contract. Forward must never replay a save;
  confirmed navigation or reload clears transient drafts safely.
- Use accessible DOM semantics for both web targets; verify localized labels and
  errors in English/Spanish without truncating essential direction information.

**Verification:** Wasm and JS web builds/tests, browser end-to-end scenarios with
mouse and keyboard, narrow touch simulation, screen-reader inspection, Back/Forward,
dirty navigation, and failed save/retry. Record any browser-specific limitations.

#### FT-117 — Android: tap-to-connect and Back navigation

`Done · P2 · E8 (Milestone A)` · **Depends on:** FT-114, FT-115; verify FT-120 when integrated.

**User story.** As an Android phone/tablet user, I can add a relationship with taps
while the tree stays easy to browse and Android Back behaves predictably.

**Acceptance criteria:**

- Primary path: tap person → Add relationship → tap/search target → edit → Save.
  Keep the source visible/identified and provide a prominent cancel-selection action.
  A second person can be found without a tiny target, hover, or long press.
- One-finger scroll and two-finger zoom continue to navigate; they cannot silently
  create connections. Pointer drag is optional on large/mouse-driven windows and
  starts only from an explicit handle.
- Use phone sheets/full-height search and adaptive large-window presentation,
  respecting keyboard/system insets and preserving usable touch target sizes.
- System and predictive Back unwind nested search, editor, and selection state
  before existing pane/tree navigation. Dirty dismissal requires confirmation;
  cancelled confirmation retains the complete draft and focus.
- Retain session-memory draft state across rotation/window resizing without a
  duplicate save. Process recreation may discard the unsaved draft, but never
  silently submits it or restores it into another session.
- TalkBack exposes people, family targets, relationship direction, validation,
  and status. Sign-out/tree switch and read-only offline mode follow shared rules.

**Verification:** shared Android host tests, Android build, and emulator/device
walkthroughs with TalkBack, Back/predictive Back, rotation, keyboard, tablet/window
resize, failed requests, and process recreation during editing/saving.

#### FT-118 — iOS: tap-to-connect, dismissal, and VoiceOver

`Blocked · P2 · #25 · E8 (Milestone A)` · **Depends on:** FT-114, FT-115; verify FT-120 when integrated.

**Review decision (2026-12-12):** defer iOS work pending a Mac and runnable build.
Keep its slot, record platform acceptance as deferred, and continue web/Android
milestone work without implying that iOS was validated.

**User story.** As an iPhone/iPad user, I can connect family members with taps and
leave a sheet or return to the tree without accidentally discarding my draft.

**Acceptance criteria:**

- Use the same named tap/search workflow as Android, with no required long press,
  drag, or hover. Support optional explicit-handle pointer drag on suitable iPads.
- Present a phone sheet/full-height form and an adaptive iPad editor with a safe
  fallback in split view. Respect safe areas, keyboard, text size, and pointer input.
- Supply visible Back/Cancel actions. Coordinate sheet swipe-to-dismiss and the
  existing app edge-back gesture with dirty confirmation and nested editor state;
  a gesture on the editor must not unexpectedly navigate the tree underneath it.
- Return from search/person creation with the draft intact; preserve selection
  and restore accessibility focus after save/dismissal. Do not depend on Android
  Back or browser-history behavior.
- Preserve drafts during ordinary presentation/size changes within the session.
  App termination does not promise durable draft recovery, and no private draft
  is persisted to an unapproved store or another account.
- VoiceOver announces parent/child direction, family targets, errors, and applied
  vs. queued status. Verify large text and English/Spanish presentation.

**Verification:** shared tests plus a Mac build and iPhone/iPad simulator/device
walkthroughs of gestures, VoiceOver, keyboard, split view, and failure/retry. The
existing FT-021 choice permits documented deferred iOS verification; if a Mac is
still unavailable, record this limitation explicitly and obtain the user's review
of any deferred platform acceptance rather than claiming it was tested.

#### FT-120 — Inspect, edit, and remove existing relationships

`Done · P2 · E8 (Milestone A; per-parent edits in Milestone B)` · **Depends on:**
FT-113, FT-114, FT-115; exercised by FT-116–FT-118.

**User story.** As an editor, I can correct or remove a family connection directly
from its line or a person's relationships list without deleting the people.

**Acceptance criteria:**

- Selecting a partnership/family/child connector or its list equivalent opens
  details with authorized names, relationship types, dates, and explicit actions.
- Detect an existing connection when adding one; offer its details/edit action.
  Distinct repeated partnerships are preserved and require an explicit choice.
- Edit partner type/dates and the child's relationship through the shared editor
  (Milestone A: the family-level relationship; Milestone B: each parent's type, so
  one parent's type changes without changing the other's). Partner
  replacement/reparenting previews all affected child assertions and never silently
  transfers them to another adult.
- Separate **Remove child from this family** from **Remove partnership/family**
  and **Delete person**. Confirmation names the affected connection and consequences;
  no person is deleted by either relationship-removal action.
- Never silently cascade through children or citations. If removal is blocked by
  dependencies, explain the authorized corrective action and keep the family intact;
  transferring children requires a separately reviewed, coherent change.
- Apply version conflicts, permissions/proposals, audit/revert, and preview rules
  just as for creation. Read-only users can inspect only authorized facts.
- Provide equivalent controls without selecting a line, including person-page
  relationship lists and screen-reader/keyboard navigation on every platform.

**Verification:** shared/service tests for editing the child's relationship (and, in
Milestone B, changing one parent's type without changing the other's), the
biological-parent warning when an edit makes a link biological (same rule as creating
it), unlink without person deletion, dependency refusal, stale
versions, repeated families, private subjects, queued edits, and revert.

#### FT-121 — Relationship workflow walkthrough, per milestone

`In progress · P2 · #26 · E8` · **Depends on:** the milestone's stories (Milestone A: FT-110,
FT-113–FT-118, FT-120; Milestone B: FT-111, FT-112, FT-142 and FT-122).

**User story.** As a tree owner or collaborator, I can trust that the new interaction
records the family I intended and behaves consistently on my device.

**Scope.** A short closing walkthrough per milestone, not a second round of testing:
each story verifies its own behavior, and this story checks the whole flow end to end
and leaves the documentation accurate.

**Acceptance criteria:**

- Walk through the FT-110 scenarios approved for the milestone on web and Android
  (and iOS where a Mac is available, otherwise recorded as deferred), in English and
  Spanish: partnership-only creation, a child of two parents, one parent, several
  families for one child, *Add sibling* for a full sibling and for a half-sibling
  with a different second parent (linked to Ana + Pedro, not Ana + Luis), an
  off-canvas person, edit and unlink.
  Milestone B adds mixed parent types and the agreed test-data reset/discard cases.
- Spot-check one out-of-branch save with sharing on (queued, not drawn as saved),
  the offline refusal, and the old *Link child* path's removal once its replacement
  passes.
- Update README usage and manual checks, architecture and decision docs, the actual
  database design (Milestone B), delivery entries and board statuses with shipped
  behavior and evidence. Do not describe deferred platform checks as passed.

**Verification:** the walkthrough notes, with any remaining limitations listed for
the user's final review.

**Related standalone story (outside E8).** FT-119 was drafted with E8 and is kept
here for context; it is not part of the epic and does not block closing it.

#### FT-119 — Native desktop host (signed-in shared client)

`Draft · P2 · standalone (outside E8)` · **Depends on:** a desktop sign-in and
session-storage decision; uses E8's shared editor (FT-114/FT-115) once available.

**Review decision (2026-12-12):** native desktop deferred. OS coverage, authentication
and protected storage proposals are not adopted; settle them if this story resumes.

**Why separate.** JVM desktop still mounts the starter UI. A desktop app that signs in
(browser sign-in with a loopback redirect or similar, session storage, API settings,
navigation) is its own project; inside E8 it would block closing the epic over work
unrelated to relationships. E8 is done when web, Android and iOS (with the agreed iOS
exception) have the new workflow.

**User story.** As a native desktop user, I can sign in, open my tree and use the same
screens as the web, including the relationship workflow.

**Acceptance criteria:**

- Agree the desktop sign-in flow and token-storage policy with the user, and record
  them in the decisions table, before implementation. Do not invent a storage policy.
- Mount the shared tree/person screens in a runnable desktop host with API
  configuration, sign-in/out, session handling and navigation. Keep the entry point
  thin. Compiling shared components that users cannot reach does not count as done.
- Once E8's editor exists: explicit-handle drag, click-to-connect/search and a
  complete keyboard path; Escape cancels; window close never saves; sign-out clears
  private editing state. No separate desktop relationship model.
- Keep unrelated desktop feature expansion out; split further stories during review
  if the host work needs them.

**Verification:** JVM desktop build and a launched-app walkthrough with pointer,
keyboard, window resize/close and sign-in/out. Record which operating systems and
accessibility tools were actually verified.

---

### E9 — Web client usability and failure recovery (In progress)

User decisions confirmed **2026-12-04** in chat and recorded in the concept document's
decisions table. FT-129, FT-134, FT-130, FT-140, FT-141 and FT-131 are built (2026-12-04); the other stories are still planning only,
with no client behavior or schema changed for them. Scope is the web client; shared components must preserve the agreed mobile
sheet and navigation behavior. All new interface text and accessible labels support
English and Spanish. Each story ships on its own branch and PR with relevant tests,
browser verification and documentation updates.

#### FT-129 — Collapse and resume the web tree sidebar

`Done · P2 · E9` (2026-12-04, [session entry](#2026-12-04--ft-129-collapse-and-resume-the-web-tree-sidebar)) · **Depends on:** existing FT-115/FT-116 editor and navigation.

**User story.** As a tree editor, I can hide the right sidebar to see more of the
tree and resume my work without losing it.

**Acceptance criteria:**

- Offer an accessible collapse control on the right sidebar and a discoverable
  reopen control when hidden. The tree uses the released width, retaining selection,
  zoom and viewport rather than resetting or fitting the tree automatically.
- Collapse preserves an unsaved draft in memory and shows **Resume editing** while
  one exists. Reopening restores entered values, errors and the current editor step.
  Collapsing never saves or discards. No draft is persisted across reloads or sessions.
- Cancel, Escape, browser Back and leaving the tree retain the existing unwind and
  discard protections. A hidden changed draft still triggers reload/close protection.
- Opening another editor must not silently replace a hidden draft; offer resuming it
  or the existing discard confirmation. Sign-out still clears session-owned drafts.
- Return focus to the reopen control after collapsing and to a useful panel control
  after reopening; announce the expanded/collapsed state to assistive technology.

**Verification:** state tests for collapse/resume and draft protection; browser
walkthrough with keyboard, pointer, tree navigation and resize, including hidden drafts.

#### FT-130 — Scroll relationship forms with fixed actions

`Done · P2 · E9` (2026-12-04, [session entry](#2026-12-04--ft-130-scroll-relationship-forms-with-fixed-actions)) · **Depends on:** existing FT-114/FT-120 forms.

**User story.** As an editor adding a child or changing a relationship, I can reach
every question and Save/Cancel regardless of the panel height.

**Acceptance criteria:**

- Constrain the editor to its available viewport height. Keep its heading and action
  footer fixed; scroll the form body independently, with a visible scrollbar when
  content overflows. Footer actions never cover fields, summaries or error messages.
- Apply this to add-child, relationship creation/editing and nested new-person/search
  views. Avoid competing nested scroll regions wherever possible. Long names,
  translations and expanded validation text must not push actions out of reach.
- Keyboard focus scrolls fields into view; invalid submissions bring the first invalid
  field into view. Preserve values while scrolling, resizing or displaying errors.
- Save remains disabled while saving and preserves existing validation and proposal
  behavior. Keep mobile sheet keyboard/inset behavior intact where code is shared.

**Verification:** browser walkthroughs at 1280×720 and 1024×600, at 200% zoom and
phone-width web with the keyboard open, in English and Spanish; rendered layout checks
for the longest child/relationship form and an expanded validation state.

#### FT-140 — Store dates as ISO 8601 and validate them in the API

`Done · P2 · E9` (2026-12-04, [session entry](#2026-12-04--ft-140-store-dates-as-iso-8601-and-validate-them-in-the-api)) · **Depends on:** nothing new; FT-131 and FT-141 build on it.

**User story.** As the product, I store every date in one language-neutral standard
form, so what is shown on screen never depends on how it was stored, and the API never
accepts a date it can't read.

**Acceptance criteria:**

- **Representation (user decisions, 2026-12-04):** dates are stored and exchanged as ISO
  8601, using ISO 8601-2 (EDTF, levels 1 and 2 as needed) for genealogical uncertainty:

  | Meaning | Stored |
  | --- | --- |
  | Exact date | `1901-03-12` |
  | Month | `1901-03` |
  | Year | `1901` |
  | About | `1890~` (any precision: `1901-03~`) |
  | Before | `[..1901-03-12]` |
  | After | `[1890..]` |
  | Between (one date in a range) | `[1880..1885]` |
  | Period, from … to (it lasted) | `1880/1885` |
  | Period, from … (open end) | `1880/..` |
  | Period, … to (open start) | `../1885` |

  The bracket forms mean one date somewhere in the range, which is what a birth or a
  marriage date is. The slash forms are EDTF intervals: something that lasted, such as
  a residence (PR #51 review). GEDCOM keeps the same distinction (`BET 1880 AND 1885`
  versus `FROM 1880 TO 1885`), so the two never map to each other. The parser,
  formatter and GEDCOM conversion handle them separately; a period's bounds are its
  start's earliest and its end's latest (open ends unbounded). Negative and five-digit years follow ISO
  8601 (`-0044`, `Y12000` only if ever needed); the storable range stays PostgreSQL's
  `date` range.
- **One parser in `:core`** (pure, fully unit tested) parses, validates and normalises
  these strings and computes the sortable earliest/latest bounds used today. Server and
  clients use it, so they agree on what is valid. Leap days, month lengths and reversed
  ranges are invalid.
- **API:** every date field (union start/end, event date, and any other) accepts only a
  valid ISO/EDTF string or null; anything else is a `400` with a new `ApiErrorCodes`
  code naming the field, and nothing is written. Responses carry the stored ISO string
  plus the bounds (`GedcomDateDto` evolves accordingly; clients updated in the same PR).
  Change proposals validate the same way when created and when approved.
- **Storage and migration:** new Flyway migration(s) only; columns hold the ISO string
  and the bounds. Existing rows whose text the old parser reads are converted to the
  ISO form with the same meaning; the rest are cleared (user decision, 2026-12-04: the
  existing data is test data and may be discarded; production starts empty).
- **Saved history keeps working (PR #51 review).** Audit snapshots (FT-016 revert) and
  pending change proposals (FT-014) hold dates written before this story, in the old
  text and DTO shape.
  - Audit entries stay immutable. A `:core` compatibility reader turns a legacy date text
    into its ISO form when a revert replays a snapshot, and reads the old DTO shape.
  - A snapshot date it can't read makes that entry's revert unavailable
    (`ActivityRules` `UNSUPPORTED`, so the feed shows no *Revert*), never a `400` on
    replay.
  - Pending proposals: the migration converts the date fields of their stored request
    bodies with the same reader, keeping each proposal's base version and subjects.
  - A proposal whose date can't be converted is kept as it is, never silently changed.
    Approving it is a `409` with a code explaining that its date can't be read (the
    reviewer can reject it, and the proposer submits again).
  - Nothing deletes audit entries or proposals.
- **Display stays separate:** until FT-131, the client shows stored dates through one
  `:core` formatter (a readable, localized rendering), never the raw ISO string, and
  still never invents missing parts or drops uncertainty.
- GEDCOM import and export (FT-031, FT-032) convert GEDCOM dates to and from this form,
  `BET`/`AND` to bracket ranges and `FROM`/`TO` to periods; their stories are updated
  to say so.

**Verification:**
- `:core` tests for every form above, valid and invalid: Feb 29 on leap and non-leap
  years, month lengths, reversed and open ranges, closed and open periods, BC years, and
  the storage limits.
- `:core` tests for converting the old texts, and round trips from GEDCOM to ISO and back
  that keep `BET … AND` and `FROM … TO` distinct, including open periods.
- Server route tests for valid, invalid (`400`, code, nothing written) and null dates on
  each date field, and on proposal create and approve.
- Migration tests over sample old rows, plus history fixtures: reverting an update
  audited before the migration (legacy date text converted, the write applies), a
  snapshot with an unreadable date (revert unavailable), approving a proposal queued
  before the migration (converted, applies), and one whose date couldn't be converted
  (`409`, unchanged).

#### FT-141 — Choose a preferred date format on the account

`Done · P2 · E9` (2026-12-04, [session entry](#2026-12-04--ft-141-choose-a-preferred-date-format-on-the-account)) · **Depends on:** FT-140.

**User story.** As a user, my dates appear in my locale's usual format by default,
and I can choose another format that then follows me on every device.

**Acceptance criteria:**

- **Default (user decision, 2026-12-04):** the platform's full locale, language and
  region (the browser on the web, the system on the apps): en-US month/day/year,
  en-GB and Spanish day/month/year, and so on.
- **Preference:** day/month/year, month/day/year, year-month-day, or month name
  ("12 Mar 1901"), plus "Automatic (from my locale)". Stored on the account (user
  decision), next to the existing `locale` field, through an audited account update
  with a new migration; read with the account at sign-in.
- A setting in the account menu, localized, keyboard and screen-reader accessible. A
  change applies at once to every date shown and entered, without reloading, and never
  changes stored dates.
- The format decides display and keyboard entry only (FT-131); stored dates stay
  ISO 8601 (FT-140).

**Verification:** `:core` tests resolving the effective format from preference and
locale (en-US, en-GB, es, an unknown region); server tests for reading and updating
the preference (validation, audit, own account only); a rendered test of the setting
and of a date re-rendered after a change.

#### FT-131 — Locale-aware date picker and keyboard entry

`Done · P2 · E9` (2026-12-04, [session entry](#2026-12-04--ft-131-locale-aware-date-picker-and-keyboard-entry)) · **Depends on:** FT-140 (ISO storage, `:core` parser) and FT-141 (the
effective date format); coordinate with FT-130.

**User story.** As an editor, I can select an exact date with a calendar or type a
date in my format without losing genealogical uncertainty.

**Acceptance criteria:**

- Provide a reusable date input with a calendar picker and keyboard entry. Date order,
  separators, labels and display follow the user's effective date format (FT-141),
  with an explicit format hint.
- Format valid exact-date input as it is entered without disrupting caret movement,
  deletion, paste or incomplete input. Invalid dates get a localized field error as
  they are entered (user decision, 2026-12-04; the API refuses them too, FT-140); never
  silently swap month/day, and never change a date when the format changes.
- Allow rapid year navigation and direct historical-year entry in the picker.
  Keyboard entry also covers year-only, month/year, about, before/after, between and
  from … to periods, in the app's language (for example "about 1890" / "hacia 1890",
  "from 1880 to 1885" / "de 1880 a 1885"). The calendar never
  fills missing parts or removes uncertainty; dates outside its range remain editable
  by keyboard.
- Convert entry to the ISO 8601 / EDTF form (FT-140) and back without altering its
  meaning; all parsing and validation through `:core`.
- Use the control for relationship start/end dates and existing editable date fields;
  FT-132 uses the same control for life dates. Support keyboard and screen readers.

**Verification:** conversion tests between every entry form and its ISO string in each
date format (ambiguous numeric dates, leap days, partial/uncertain/range dates,
historical dates, a format change keeping the stored date); browser keyboard, paste
and calendar walkthroughs in both supported languages.

#### FT-132 — Capture optional birth and death dates

`Done · P2 · E9` (2026-12-04, [session entry](#2026-12-04--ft-132-capture-optional-birth-and-death-dates)) · **Depends on:** FT-131 (and so FT-140, FT-141) and existing event writes/proposals.

**User story.** As a contributor, I can record the birth and death information I
know when creating or editing a person, including inside a relationship flow.

**Acceptance criteria:**

- Offer optional birth-date entry on person creation/editing and nested new-person
  forms. Offer optional death-date entry when the person is marked deceased.
  A deceased person may have an unknown death date; a birth date may also be unknown.
- Never invent dates, missing components, or death dates from relationship endings.
  Support partial and uncertain dates through FT-131. Warn or validate using known
  bounds without treating uncertain dates as exact evidence of an impossible order.
- Reuse person BIRTH/DEATH events, permissions, audit and proposal behavior; do not
  add competing date columns to Person. Never overwrite or silently select between
  conflicting existing events: surface the recorded facts for explicit selection/editing.
- Present living/deceased changes explicitly because they affect privacy. If changing
  to living conflicts with a recorded death event, explain it and require an explicit
  correction; never silently delete an event or expose a hidden person's facts.
- Define and document the save unit before implementation: person/life-date changes
  must not leave an unreported partial save or duplicate events on retry. Any required
  transaction/proposal extension uses server checks and new migrations where needed.
- Refresh the person page and tree facts after successful saves; failed saves preserve
  input, and queued proposals are clearly distinguished from applied life dates.

**Verification:** create/edit flows with no dates, exact/partial dates and deceased
without a death date; existing/conflicting events; authorized/queued/refused writes;
failure/retry and privacy regression coverage for any API changes.

#### FT-133 — Toggle responsive life dates on tree cards

`Done · P2 · E9` (2026-12-04, [session entry](#2026-12-04--ft-133-toggle-responsive-life-dates-on-tree-cards)) · **Depends on:** FT-132; reuse existing events for previously recorded facts.

**User story.** As a tree viewer, I can see recorded birth/death dates on cards and
hide them when I want a simpler tree.

**Acceptance criteria:**

- Dates start visible. Provide an accessible **Show dates** toggle, remembered on
  that browser, and apply it consistently across full, ancestor, descendant and side views.
  It changes presentation only and never modifies tree data or permissions.
- Show full recorded dates, formatted for the selected locale, where card space
  permits; fall back to years when needed. Keep approximate/range qualifiers meaningful
  in both forms; never imply an exact year or date from uncertain or missing facts.
- Omit unknown dates without fabricated values. Distinguish birth from death, and
  keep names, selection indicators and relationship handles usable without overlap.
- Use only server-authorized facts. Redacted cards expose no dates through text,
  tooltips, accessibility labels or cached data. Do not make one request per card;
  document the batched/tree projection if the current graph lacks the necessary events.
- Reuse the person page's life-fact interpretation; unresolved conflicting events
  must not yield a silently invented authoritative date. Toggling preserves viewport.

**Verification:** layout checks for long names, narrow cards, full/partial/uncertain
dates and absent facts; browser toggle persistence and zoom checks; privacy and
request-count checks for the chosen data projection.

#### FT-134 — Recover from web failures without exposing internals

`Done · P2 · E9` (2026-12-04, [session entry](#2026-12-04--ft-134-recover-from-web-failures-without-exposing-internals)) · **Depends on:** existing API error mapping and page/controller state.

**Reported defect:** opening a person page produced a browser-visible `Failed to fetch`
exception and Ktor/coroutine stack trace. **Corrected report (2026-12-04):** the failure
is consistent for some people and absent for others; the earlier report that retry
resolved it is superseded. The user supplied one failing and one working example in
chat. Do not classify this as a transient outage. The trace alone does not establish
whether the cause is in the server, request handling or person-specific data.

**User story.** As a user, I receive a clear recovery screen when a page cannot load
and retain my work when a save fails, without seeing implementation details.

**Acceptance criteria:**

- Compare the failing and working person pages under the same account/session and
  tree. Identify which request or page operation fails, comparing person details,
  events, family relationships, citations and media requests as applicable. Inspect
  request status, response decoding and correlated server diagnostics; investigate
  record-specific values and missing/invalid related data rather than assuming an outage.
- Fix the identified root cause and add a regression with synthetic fixtures for
  both the affected record shape and a working control. Repeatedly opening either
  page must succeed; improved error wording alone does not resolve this defect.
  Record evidence and unresolved limits if the original cause cannot be reproduced.
- A failed page load shows the standard localized error page with Retry and a way
  back to the tree. Retrying successfully restores the requested page without a tab reload.
- A failed write shows a localized inline error and retains the draft. Retry remains
  user-controlled and respects existing retry-safe writes; never blindly replay a save.
- Map expected validation, permission, sign-in, missing-record, conflict and network
  failures to useful safe messages/actions. Unexpected exceptions get a standard
  fallback; API bodies, raw exception messages, stack traces, SQL and internal URLs
  never appear in product UI or browser overlays in the production build.
- Handle asynchronous failures at their owning operation and provide a last-resort
  application fallback for unexpected uncaught failures. Keep diagnostics separate
  from display text and follow existing logging/privacy rules; preserve cancellation.
- Check the whole web client's error surfaces, not only the person page. Keep offline
  read behavior and session-expiry handling coherent with the existing client.

**Verification:** person-specific failing/control regression coverage and repeated
navigation between both pages; deterministic request-failure/retry tests for loading,
write failures preserving drafts, known API errors and unexpected exceptions; browser
checks in a production build with the server unreachable and then restored. Assert
rendered errors contain no injected internal exception details.

---

### E10 — Person names over time (Draft)

Requested **2026-12-04**: preserve a person's birth name and subsequent names,
including changes after marriage, separation, remarriage or for other reasons.
A person remains the same person throughout; names are historical facts rather
than replacements that erase what came before. This is planned work only.

**Current limitation:** Person stores one set of given names and paternal/maternal
surnames. The audit log records edits but is not a user-maintained name history:
the date somebody entered a correction is not when a person began using a name.

**Contract direction (partly approved, 2026-12-12):** each name
retains structured parts, optional dates of use, a category/reason and optional notes
and evidence. A return to a previous name can be recorded as another period of use.
Unknown dates stay unknown; overlapping usage may be legitimate. Relationship events
must not infer a new surname from a partner's name, sex or relationship status.

**Approved user choices (2026-12-12):** explicitly choose the display name per person;
show other names on the person page and make them searchable; support birth, married,
former, alias and other names; allow unknown or overlapping dates. Contributors use
the existing write/proposal rules. No automatic latest-name selection or inferred
married surname. Name-history implementation remains unscheduled.

**Open user choice (asked separately in chat):** optionally link a change to a
partnership as supporting context, or retain reasons/dates without relationship links.
The answer to the general name-history question does not settle this separate choice.

**Suggested delivery:** FT-135 → FT-136 → FT-137 → FT-138. FT-139 follows the relevant
GEDCOM import/export stories; it does not block manually maintained name history.
No implementation slots are assigned and the current roadmap is unchanged.

#### FT-135 — Agree the person name-history model and display rules

`Draft · P2 · E10` · **Depends on:** the optional partnership-link choice and completion of the detailed model contract.

**User story.** As a family historian, I can represent the names a person used at
different times without losing their identity or inventing dates or reasons.

**Acceptance criteria:**

- Record the user's display-name, alternate-name and relationship-link decisions
  before implementation. Define categories and reasons without assuming all changes
  are legal changes or that a marriage, separation or remarriage changes a name.
- Design names as structured given names, paternal surname and maternal surname,
  using core formatting. A change can affect given names, either surname or all parts;
  do not assume a surname is inherited from a partner or split it heuristically.
- Specify optional exact/partial/uncertain dates or periods, unknown chronology,
  concurrent usage and returning to the same name in a later period. Do not enforce
  disjoint periods or invent a sequence from the order entries were created.
- Distinguish correcting a typo in a recorded name from recording an actual change
  of name. Both are audited; a correction must not fabricate a life event.
- Specify birth-name identification, chosen display name and fallback rules, how
  disputed facts are represented, and what happens when a displayed name is removed.
- Design per-name evidence/citations, proposal fields, merge/revert behavior and
  migration/API compatibility. Existing names remain recorded names with unknown
  category/dates unless explicitly identified; never label them birth names by default.
- Review the design against synthetic examples: birth → married → resumed birth
  name → remarried; a change by personal choice; two surnames; unknown dates;
  concurrent names; a spelling correction and conflicting documentary evidence.

**Verification:** reviewed contract and examples in the decisions/design docs, with
testable core rules and an explicit migration/API plan. No schema is applied here.

#### FT-136 — Persist and authorize person name history

`Draft · P2 · E10` · **Depends on:** FT-135.

**User story.** As an authorized contributor, I can save names and their history
with the same protection and review rules as the person's other facts.

**Acceptance criteria:**

- Implement the agreed core model/DTOs, server routes/service/repository and new
  Flyway migrations. Every record/reference is tenant-scoped; preserve existing
  names and their display through migration without invented historical facts.
- Provide versioned create/read/update/remove operations and the agreed display-name
  operation. Keep display-name changes consistent with the person's main API fields,
  legacy update paths and retry behavior; do not maintain divergent sources of truth.
- Enforce person-level write authority server-side. Out-of-branch changes become
  proposals under the existing sharing policy; all writes are audited. Integrate
  activity/revert and conflict handling according to the FT-135 contract.
- Redact every historical/alternate name, reason, note, date and citation of a private
  person, including list/search/proposal responses. Optional relationship links must
  not reveal a hidden partner or another tree's records.
- Support the agreed per-name evidence without losing existing person citations;
  define reference handling on removal and keep it consistent with audited reverts.

**Verification:** core tests plus route/repository tests for migration preservation,
tenant isolation, privacy, grants/proposals, stale versions, retries, citations and
display-name consistency. Cover real historical changes separately from corrections.

#### FT-137 — View and edit a person's name history

`Draft · P2 · E10` · **Depends on:** FT-136; use FT-131's date control when available.

**User story.** As a tree member, I can understand a person's recorded names and,
when authorized, add a change without overwriting earlier names.

**Acceptance criteria:**

- Add a Names section to the person page showing recorded structured names, their
  known dates/periods, category/reason, notes and sources. Clearly mark unknown or
  disputed chronology; do not order undated facts as if their dates were known.
- Offer distinct actions for Add name/change and Correct recorded details. Support
  repeated use of a former name and the display-name rule approved in FT-135.
- Allow birth-name entry and subsequent changes, including personal-choice reasons;
  implement alternate-name categories and optional relationship links only as agreed.
  Date and reason entry must not require a marriage or other relationship to exist.
- Apply the display-name rule consistently to tree cards, headings, selectors and
  relationship summaries. Keep historical names discoverable on the person page
  without crowding every tree card with the full history.
- Show applied/queued/conflicting changes clearly, preserve failed drafts and honor
  the scroll/fixed-actions and navigation contract. Localize all labels in ES/EN;
  support keyboard and screen readers and preserve shared mobile layouts.

**Verification:** rendered/controller tests and browser walkthroughs for the FT-135
examples, correction versus change, privacy, proposal outcomes and failed saves.

#### FT-138 — Find and merge people across historical names

`Draft · P2 · E10` · **Depends on:** FT-136/FT-137 and existing duplicate/merge rules.

**User story.** As a researcher, I can find the same person by an earlier name and
avoid creating a duplicate because their displayed name changed.

**Acceptance criteria:**

- Include authorized historical names in person search, relationship pickers and
  duplicate matching. Return one person per result, identifying the matched recorded
  name when useful; hidden names must not leak through matches, ranking or counts.
- Evaluate matching in core using the agreed name structure and existing corroboration
  rules. A shared former surname alone must not automatically merge two people.
- Extend merge review to retain both people's name history, evidence and periods,
  with explicit display-name selection and conflict choices. Do not collapse separate
  periods simply because their name text matches or discard alternative evidence.
- Preserve version/audit/proposal/reference behavior and avoid breaking existing
  graph links. Keep browser cache/offline projections consistent with authorized names.

**Verification:** historical-name search and ranking tests, privacy tests, duplicate
scoring examples and merge regressions for repeated names, periods and citations.

#### FT-139 — Preserve name history through GEDCOM import and export

`Draft · P3 · E10` · **Depends on:** FT-135/FT-136; FT-031/FT-127/FT-128 for import,
FT-032 for export. Deliver each integration when its underlying workflow exists.

**User story.** As a tree owner, I can move supported names and their history between
genealogy tools without silently losing facts.

**Acceptance criteria:**

- Review supported GEDCOM representations for multiple names, categories, dates,
  notes and sources against the chosen versions; document supported mappings and
  limitations rather than claiming that all name-history fields round-trip.
- Extend import preview to show all supported names and let the user review the
  displayed name. Preserve the approved surname-splitting policy and report unsupported
  structures or ambiguous chronology rather than inventing a change history.
- Keep import merge/undo compatible with name records, citations, periods and chosen
  display names. Resolve clashes explicitly and avoid duplicating names on retries.
- Export supported facts with their evidence; clearly report anything the destination
  format cannot express. Do not leak hidden names through export.

**Verification:** synthetic multi-name import/export fixtures for both supported
versions, supported-field round trips, reported limitations and merge/undo regressions.

---

### E11 — Family accuracy and everyday usability corrections

**Tracking:** [Epic #57](https://github.com/jlvarona/family-tree/issues/57).

| Story | GitHub issue |
| --- | --- |
| FT-111 — Per-parent model (existing E8 story) | [#58](https://github.com/jlvarona/family-tree/issues/58) |
| FT-112 — Persistence and legacy migration (existing E8 story) | [#59](https://github.com/jlvarona/family-tree/issues/59) |
| FT-142 — Per-parent editor and display | [#60](https://github.com/jlvarona/family-tree/issues/60) |
| FT-143 — Open panel on selection | [#61](https://github.com/jlvarona/family-tree/issues/61) |
| FT-144 — Typed date/calendar accuracy | [#62](https://github.com/jlvarona/family-tree/issues/62) |
| FT-145 — Calendar icon and format example | [#63](https://github.com/jlvarona/family-tree/issues/63) |
| FT-146 — Photo display | [#64](https://github.com/jlvarona/family-tree/issues/64) |
| FT-147 — Dotted ended-partnership lines | [#66](https://github.com/jlvarona/family-tree/issues/66) |
| FT-148 — End the Keycloak session on web sign-out | [#68](https://github.com/jlvarona/family-tree/issues/68) |
| FT-149 — Open the tree after accepting an invitation | [#69](https://github.com/jlvarona/family-tree/issues/69) |

**Requested:** 2026-12-04. Planning only; these are acceptance criteria for fixes,
not claims that the application has been corrected. Existing E8 model/migration
stories are reused, with six new stories completing the scope.

| Report | Delivery stories | Verification so far |
| --- | --- | --- |
| A child must stay biological to one parent and step to the other, keeping their other biological parent | FT-111 → FT-112 → FT-142 | **Fixed (2026-12-12, FT-112/FT-142):** each parent's relationship is stored, edited and shown separately; a blended family keeps the child's biological parents (modelled in FT-111) |
| Selecting something should reopen the hidden side panel | FT-143 | **Fixed (2026-12-12):** selecting a person, family or child line shows the hidden panel; deselecting and Back don't |
| Entering 03/13/1971 shows February 13, 1971 in the calendar | FT-144 | **Fixed (2026-12-11):** Material3's web calendar labels were formatted in the browser's time zone, a day early behind UTC (heading "February 1971" over March); now labelled on the same day. Reproduced and re-checked in Chrome (UTC−7) |
| Calendar icon inside the field and gray format example | FT-145 | **Fixed (2026-12-12):** the calendar opens from an icon inside the field, and an empty field shows a gray example in the effective format |
| Photos cannot be shown | FT-146 | **Fixed (2026-12-11):** a server started without the local store's key pair signed photo links with a `~/.aws` profile's key, which the store refused; the server now shares `.env` with the store, never uses a profile for it, and warns at startup. Reproduced and re-checked in Chrome |
| Ended partnerships should use dotted lines; current partnerships solid | FT-147 | **Fixed (2026-12-12):** the line between partners is round dots once an end date or reason is recorded, solid otherwise, lighter when the ending is withheld; the status is also named for screen readers |
| Web sign-out leaves the Keycloak session, so the next sign-in is silent as the same user (FT-121 walkthrough, 2026-12-05) | FT-148 | **Fixed (2026-12-06):** sign-out removed the Account panel's history marker with `history.back()`, cancelling the end-session navigation; now unmarked in place first. Browser re-check passed (2026-12-06) |
| Accepting an invitation after the tree had answered 403 keeps showing the refusal (FT-121 walkthrough, 2026-12-05) | FT-149 | **Fixed (2026-12-28):** the refused tree screen was reused after accepting; it is now dropped and the tree loads fresh. Re-checked in Chrome |

**Confirmed decisions:** relationships belong to each child/parent pair, while
family membership remains grouped through Union/UnionChild. Creating a blended
family or changing a stepparent must not replace biological parents. The latest
user decision (2026-12-04) confirms all existing data is disposable test data:
incompatible or erroneous records may be discarded, or the test database reset.
This supersedes the earlier preserve-and-review policy; legacy backfills and a
legacy-review UI are not required. No guessing from partner order, sex or the
latest edit, and no data is erased by this planning change. Selection opens the side panel. The calendar control belongs
inside the date field and its muted example follows the effective date format.
Ended partnerships use dotted partner connectors, current ones solid, based on
recorded endings rather than inferring from remarriage. Child lines retain their
own meaning; unsaved drafts remain visibly distinct.

**Reused stories:** [FT-111](#ft-111--model-each-parents-relationship-to-a-child)
and [FT-112](#ft-112--migrate-and-persist-parent-specific-relationship-types) remain
E8 Milestone B stories and prerequisites here; do not implement a second model or
schema work. Their legacy-treatment question is settled by the test-data policy
above. Detailed schema, current API and partner-change contracts belong to FT-111.

**Suggested sequence:** investigate FT-144 and FT-146 first because one risks
incorrect dates and the other blocks photos; FT-143 and FT-145 are independent.
FT-147 is also independent. The blended-family work follows FT-111 → FT-112 → FT-142. Suggested priorities do
not reorder the existing delivery queue. Each implementation story needs its own
branch, relevant checks and review PR. **Scheduled (user, 2026-12-05):** all E11 stories are
`To do` in this order: FT-148 #14, FT-144 #15, FT-146 #16, FT-143 #17, FT-145 #18, FT-147 #19,
FT-149 #20, FT-111 #21, FT-112 #22, FT-142 #23.

#### FT-142 — Edit and show biological and step relationships per parent

`Done · P1 · E11` · **Depends on:** FT-111 → FT-112; shared relationship editor and family details.

**Outcome (2026-12-12):** built in the FT-112 change: one question per visible parent (Not specified an explicit answer), per-parent summaries, details, person-page labels, side shortcuts, dashed lines and "Step (Luis)" labels, proposals; see the session entry "FT-112 and FT-142 Per-parent relationships, stored, edited and shown".

As a user building a blended family, I can describe and see each child's relationship to each adult independently.

**Acceptance criteria:**
- Ask for a separate relationship type for each named parent in create/edit flows; no automatic type for the other parent.
- Show mixed types correctly in family details, the person page, selected-person panel and relevant tree labels/side shortcuts.
- Do not require a legacy-value display or confirmation workflow; incompatible test data may be discarded. New parent types must still be chosen explicitly.
- Editing Ana's type does not change Luis's, other children, or any biological-family connection.
- Example: Sofia remains the biological child of Ana and Pedro, while also belonging to Ana + Luis as biological to Ana and step to Luis. Adding another child with opposite types changes nothing for Sofia.
- Keep EN/ES strings, hidden-person protection, keyboard/touch access, previews and applied-versus-proposed behavior.

**Verification:** core/controller and rendered UI regressions for the example, opposite types for siblings, one parent, save/reload, retry, stale edits and queued changes. Walk through the web flow and Android; record iOS limitations.

#### FT-143 — Open the side panel when a tree target is selected

`Done · P2 · E11` · **Depends on:** FT-129; no dependency on per-parent changes.

Reported: after hiding the side panel, selecting something leaves it closed.

Code inspection confirms selectPerson/selectFamily update selection without clearing sidebarCollapsed.

**Outcome (2026-12-12):** a person, family junction or child's line chosen by pointer, keyboard or a list now shows the hidden panel (also the one already chosen); deselecting, Back, an unknown family and a selection refused while a removal is sent leave it hidden; a hidden draft is shown unchanged. See the [2026-12-12 session entry](#2026-12-12--ft-143-open-the-side-panel-when-a-tree-target-is-selected).

**Acceptance criteria:**
- Selecting a person, family junction or child line opens the panel with the appropriate content, including selecting the already-selected target again.
- Support pointer, keyboard and non-canvas family-list entry points.
- Deselecting/clicking empty canvas or Back clearing a selection must not reopen the panel.
- Preserve an unsaved draft and its existing dismissal/pick-on-tree rules; never replace or save a draft because a target was selected.
- Keep explicit Hide/Show, focus return, selection, viewport and phone-sheet behavior coherent.

**Verification:** controller regressions for all valid targets, reselection, deselection, unknown family target, pending removal and hidden draft; rendered wide-screen test that hides the panel then selects a target. Browser keyboard/pointer check.

#### FT-144 — Keep typed dates and the calendar on the same day and month

`Done · P1 · E11` · **Depends on:** FT-131 and FT-141.

Reported reproduction: type 03/13/1971; calendar shows February 13, 1971 instead of March 13, 1971.

**Outcome (2026-12-11):** reproduced in Chrome behind UTC: Material3's web formatter named the calendar's UTC days in the browser's zone, so the heading said "February 1971" over March's grid. Fixed with a web label formatter that writes Material's labels in UTC, so days the browser's zone skipped are named as themselves too; see the [2026-12-11 session entry](#2026-12-11--ft-144-keep-typed-dates-and-the-calendar-on-the-same-day-and-month).

**Acceptance criteria:**
- Reproduce with month/day/year (or Automatic en-US); trace typed text → ISO 1971-03-13 → calendar displayed month and selected day → saved/reloaded date.
- March 13 stays March 13 when opening, closing, picking, changing focus or reopening the form. Opening a calendar alone never changes the stored value.
- Check calendar initialization and typed-value synchronization, month indexing, UTC/epoch conversion, pre-1970 dates and effect ordering.
- Respect the selected format; never silently swap invalid day/month values.
- Preserve partial dates, qualifiers, ranges and periods.

**Verification:** focused core conversion and rendered picker regressions with this exact input, January/December boundaries, leap day, pre-epoch dates, and typing while the calendar is open; actual browser checks in English/Spanish and representative timezones. Record the proven cause and fix.

#### FT-145 — Put a calendar icon and a format example inside the date field

`Done · P2 · E11` · **Depends on:** FT-131 and FT-141; can be implemented independently of FT-144.

Replace the separate calendar text link beneath each date input with a calendar icon inside the field, and show a muted example of the expected date format.

**Outcome (2026-12-12):** every date field opens its calendar from an icon inside the field, and an empty field shows a gray example (13 March 1971) in the effective format and language under a label that stays visible; see the [2026-12-12 session entry](#2026-12-12--ft-145-put-a-calendar-icon-and-a-format-example-inside-the-date-field).

**Acceptance criteria:**
- Use an in-field trailing calendar icon to toggle the existing picker; remove the separate calendar link.
- Show a gray placeholder example matching the effective account format and app language (e.g. 03/13/1971 in month/day/year, 13/03/1971 in day/month/year, 1971-03-13 in year-month-day).
- Keep a visible field label; the placeholder is guidance, never submitted data. Keep format guidance discoverable after a value is entered.
- Examples refresh when the account format changes; retain uncertainty guidance and localized validation.
- Give the icon an accessible EN/ES name, expanded state, keyboard operation and touch target; maintain disabled/range semantics.
- Apply to every shared DateInput usage without clipping at phone widths or large zoom.

**Verification:** rendered tests for effective formats/languages, empty versus filled state, icon toggling/semantics, absence of the old link, invalid/partial dates and narrow layouts.

#### FT-146 — Restore photo display and verify the media path end to end

`Done · P1 · E11` · **Depends on:** Existing FT-008 media pipeline and FT-134 recovery.

User report: “I cannot show photos.” Failure scope and root cause are unconfirmed; do not assume this is only upload, only rendering, or CORS.

**Outcome (2026-12-11):** reproduced: a server started without the local store's key pair signed every photo link with a `~/.aws` profile's key, which the store refused (`403`). Fixed: the store and `:server:run` share the git-ignored `.env`, a local endpoint never uses a profile, and startup warns when the store won't serve the server; see the [2026-12-11 session entry](#2026-12-11--ft-146-restore-photo-display-and-verify-the-media-path-end-to-end).

**Acceptance criteria:**
- Reproduce with an existing profile photo and a newly selected/uploaded supported image. Distinguish selection/preview, presigned upload, finalize, attachment, media download, byte decoding and display.
- Compare a working control and an affected record in the same session; inspect request outcomes without exposing signed URLs, credentials or private images.
- Check storage availability, browser-reachable public endpoint, bucket/object readiness, origin-specific CORS, content types, expired URLs and image decoding as evidence warrants.
- Fix the proven application or configuration cause. Error messaging alone does not complete this story.
- Display photos on supported surfaces after save/reopen/reload; failed photos leave the person page usable with a working retry.
- Keep direct presigned S3 transfers, private-bucket authorization and living-person redaction. Never proxy image bytes through the API or widen access to solve display.
- Update setup documentation if configuration changes are required.

**Verification:** regression at the proven failing layer, storage integration and real-browser upload → display → reload using a synthetic image; existing-photo display, retry and hidden-person denial. Record platform/environment and any unavailable reproduction explicitly.

---
#### FT-147 — Draw ended partnerships with dotted lines

`Done · P2 · E11` · **Tracking:** [#66](https://github.com/jlvarona/family-tree/issues/66).

**Depends on:** Existing FT-113 partnership ending model and FT-115 selectable family lines; independent of FT-111/FT-112.

As a user viewing a tree with past and current partnerships, I can distinguish ended relationships from current ones at a glance.

User request (2026-12-04): use dotted lines for relationships that are not current, for example divorce followed by remarriage, to distinguish them from the current/final partnership.

**Acceptance criteria:**

- Draw an ended partnership's connector as a dotted line; draw a current partnership's connector as a solid line. Use the existing recorded ending status (end date or end reason), not union order, sex, age, a later marriage or an inferred divorce.
- Example: Ana + Pedro, recorded as ended by divorce, is dotted; Ana + Luis, with no recorded ending, is solid. Keep both partnerships, their children and all parentage intact.
- Keep distinct repeated partnerships between the same two people separate; each uses its own recorded status.
- Style the partnership connector only; do not mark parent/child descent as ended or change child relationship types.
- Make dotted ended connectors distinguishable from the existing longer dashed unsaved draft/drag previews. Selection, hover/focus, hit testing and family-details actions must remain usable.
- Carry recorded ending status through layout/render projections in every supported tree view without changing graph topology, card positions or grant/home-branch rules.
- Use only relationship metadata visible to the caller; do not reveal hidden ending dates/reasons through styling or infer an ending from private data.
- Provide accessible EN/ES identification of ended/current status so the distinction does not rely only on line appearance; ensure dots remain legible at supported zoom levels.
- Saving or reverting an ending updates the style after refresh; opening a tree offline uses its cached visible relationship data.

**Verification:**

- Projection/rendering tests for divorced + remarried, end reason without a date, end date without a reason, no recorded ending, repeated partnerships, hidden ending metadata and selection.
- Check ended dotted versus draft dashed connectors, unchanged child lines, pointer/keyboard family selection, save/reload and revert.
- Browser walkthrough at multiple zoom levels; shared/mobile checks where supported, with any iOS limits recorded.

Code inspection: TreeCanvas currently draws saved junction segments without a path effect; only draft/drag lines get a dash effect. No application change is included in this planning story.

**Outcome (2026-12-12):** built; see the session entry "FT-147 Draw ended partnerships with dotted lines". User decisions: a partnership with a hidden partner (ending withheld) is a lighter solid line named "Ending not shown"; a partnership with no recorded ending is named "Current".

#### FT-148 — End the Keycloak session when signing out on the web

`Done · P1 · E11` · **Tracking:** [#68](https://github.com/jlvarona/family-tree/issues/68).

**Depends on:** FT-005 web sign-in and sign-out; FT-141 Account panel; FT-116 open-layer history marker.

As someone signing out of the web app (possibly on a shared computer), I expect the next person who presses *Sign in* to be asked for credentials, not signed in silently as me.

Observed in the FT-121 walkthrough (2026-12-05, twice, Chrome): Account → *Sign out* returned to the app's own sign-in screen without visiting Keycloak's end-session page, and the next *Sign in* completed silently as the same user. Opening `…/protocol/openid-connect/logout` directly ended the session.

**Acceptance criteria:**

- *Sign out* clears local state first, then always reaches Keycloak's end-session endpoint with `id_token_hint` and `client_id`, from the Account panel and any other entry point, whatever history markers are open.
- After signing out, *Sign in* shows the Keycloak credentials form, and another account can sign in in the same browser.
- Nothing of the session stays in sessionStorage; FT-116's leave warning and open-marker behaviour are otherwise unchanged.
- If the end-session redirect can't be made (no ID token), the user is told the provider session may still be active.
- Android (Custom Tab) and iOS (`ASWebAuthenticationSession`) sign-out are checked for the same symptom; fixed or recorded.

**Verification:** a controller or bridge test that sign-out from an open layer navigates to the end-session URL and issues no history back; a browser check that signing out and pressing *Sign in* asks for credentials, then signing in as a second account.

Code inspection: `SessionManager.signOut` navigates to the end-session endpoint when it holds an ID token (`WindowBridge.navigate` → `location.assign`). *Sign out* is pressed inside the Account panel, an FT-116 Back layer with the `?open=1` marker; closing that layer may call `history.back()` and cancel the redirect. Unconfirmed; no application change in this planning story.

**Outcome (2026-12-06):** the lead was the cause; see the [2026-12-06 session entry](#2026-12-06--ft-148-end-the-keycloak-session-when-signing-out-on-the-web) for the fix, the no-ID-token message, the app inspection and the pending browser check.

#### FT-149 — Open the tree after accepting an invitation, even after an earlier refusal

`Done · P2 · E11` · **Tracking:** [#69](https://github.com/jlvarona/family-tree/issues/69).

**Depends on:** FT-011 web join page; FT-005 tree loading; FT-022 cache-aware loads on the apps.

As an invited relative, after I accept an invitation I see the tree straight away, even if I had already tried to open its link before joining.

Observed in the FT-121 walkthrough (2026-12-05, Chrome): the invitee opened the tree before accepting (server `403`, "You don't have permission to do this"), then accepted. The redeem returned `200`, but the app kept the same refusal and requested nothing until the tree was opened again from *My trees*; re-entering the same address didn't help.

**Acceptance criteria:**

- After a successful redeem, the tree, its bundle and capabilities load fresh; no earlier failure or cached answer is reused (web, and the apps' cache-aware loads).
- A refusal page for a tree (`403`/`404`) offers *Try again* and its way back, and opening the same tree again after the membership changes loads it again.
- No extra requests for other trees; FT-011's link handling (the token never in a route or the state) is unchanged.

**Verification:** a controller test (the tree read fails with `403`, the invitation is redeemed, the tree loads); a browser check of the observed sequence.

Code inspection: after redeeming, `FamilyTreeController` reloads the tree list and navigates to `Route.Tree`, which appears to reuse the earlier tree screen with its failed load. Unconfirmed; no application change in this planning story.

**Outcome (2026-12-28):** the lead was the cause; see the session entry "FT-149 Open the tree after accepting an invitation".

---
### E12 — Moving around the tree

**Tracking:** [Epic #85](https://github.com/jlvarona/family-tree/issues/85).

**Requested:** 2026-12-27. FT-150 through FT-153 and FT-155 are built. FT-154 is planned.

Anyone can reach every person in a tree larger than the window at a readable zoom, without
zooming out first.

| Report | Delivery story | Cause (code inspection) |
| --- | --- | --- |
| No panning on the web; someone outside the view is reachable only by zooming out | FT-150 | A mouse drag isn't handled, and no scrollbar shows that the canvas scrolls with the wheel |
| *Center tree here* doesn't bring the person to the middle | FT-151 | `centerOn` changes the root person (picker, root card's border, next branch view); nothing scrolls the canvas to them, and the whole-tree layout ignores the root |

**Confirmed decisions (user, 2026-12-27):**

- Dragging the canvas pans it in every direction. The wheel zooms at the pointer instead of
  scrolling. A trackpad's two-finger swipe reaches the browser as wheel events, so it zooms too.
- Centering moves the canvas and keeps the zoom. Ancestors, Descendants and Side still rebuild
  around the person first.
- The mini-map, keyboard panning, fit/steady zoom and finding a person are separate stories.

**Shared rules:** the canvas is shared code. Phones keep one-finger panning and pinch zoom; the
other changes apply where each story says. Moving the view never changes the selection, a
draft or any data, and adds no history entry of its own. The offset still survives hiding the
side panel (FT-129) and panes that replace the canvas (FT-115). Text and accessible labels are
in English and Spanish.

**Sequence:** FT-150 first: it adds the room around the tree and the zoom-at-a-point
calculation the others use. FT-151 follows. After those two, FT-152, FT-153 and FT-155 are
independent of each other; FT-153 and FT-154 use FT-151's centering, and FT-154 also waits for
FT-152's zoom controls.

#### FT-150 — Pan the tree by dragging and zoom with the wheel

`Done · P1 · E12` · **Tracking:** [#86](https://github.com/jlvarona/family-tree/issues/86) · **Depends on:** FT-115 hit testing, FT-116 handles, FT-129 offsets.

As someone viewing a large tree on the web, I drag the canvas to move around it at the zoom I'm reading at.

**Acceptance criteria:**

- Pressing the main mouse button on empty canvas, a line or a card and dragging moves the tree
  with the pointer, in both directions at once. The cursor shows a grab hand over empty canvas
  and a closed hand while dragging.
- A press that moves less than the drag threshold is still a click: selecting a person, dot or
  line, clearing the selection and "Which one?" work as before. A drag selects nothing.
- Dragging a connection handle still draws a connection (FT-116) and never pans. Panning also
  works while the relationship editor is open and while picking on the tree.
- There is room around the tree, so any person, also one at an edge or in a tree smaller than
  the window, can be moved to the middle; the tree can't be lost entirely out of view.
- The wheel zooms in or out continuously within the zoom limits, keeping the point under the
  pointer in place until the tree would leave the view. The visibility limit wins then: the
  offset is clamped so that part of the drawn tree stays visible, and the point under the
  pointer moves. The wheel doesn't scroll the canvas or zoom the browser page. Shift+wheel still
  moves sideways (implementation default, not a user decision).
- Over the side panel, menus and forms the wheel scrolls them as before.
- Touch is unchanged: one finger pans, two fingers zoom.

**Verification:** rendered `jvmTest` canvas tests for drag, click against drag, the handle,
the room at each edge, wheel zoom at a point (also at both zoom limits),
and a one-person tree zoomed from 50% to 150% with the pointer far from the card, which must
stay in view; the FT-129 offset tests
still pass. Chrome walkthrough with a tree larger than the window, with a mouse and a trackpad.

**Outcome (2026-12-27):** built; see the session entry "FT-150 Pan the tree by dragging and zoom
with the wheel". Still owed: a check with a physical trackpad.

#### FT-151 — Center the canvas on the chosen person

`Done · P1 · E12` · **Tracking:** [#87](https://github.com/jlvarona/family-tree/issues/87) · **Depends on:** FT-150 (room around the tree).

As someone who has chosen a person, I press *Center tree here* and see them in the middle of the canvas.

**Acceptance criteria:**

- *Center tree here* scrolls the canvas smoothly until the person's card is in the middle of
  the visible canvas (beside the side panel, not under it), at the current zoom.
- In Ancestors, Descendants and Side the view is rebuilt around the person, then centered once
  its layout is ready. In Whole tree the drawing stays and the canvas
  moves; the person still becomes the root as today (the *Centered on* picker, the root card's
  border and the person the next branch view opens on).
- Pressing it again after moving away centers again, although the root person hasn't changed.
- The *Centered on* / *Side of* picker, *Side of [parent]*, *Show in tree* on the person page and
  opening a link that names a root person center that person the same way.
- *Back to tree* keeps the place left behind, bringing the selected person into view only if hidden.
- Choosing a relative from the side panel's lists brings their card into view if it is drawn in
  the current view but off screen,
  like a family today (FT-115). Clicking a visible card moves nothing.
- A person not drawn in the current view, or removed meanwhile, moves nothing and shows no error.
  Dragging or the wheel stops a centering in progress.
- Works on phones, where the person sheet covers part of the canvas: center in the part left visible.

**Verification:** controller tests for a repeated request and each entry point; in Whole tree the root
changes as well as the position; rendered tests for a person at the middle and at each edge, at several zooms, in Whole tree and a branch view,
with the side panel shown and hidden. Chrome walkthrough of the reported case.

**Outcome (2026-12-27):** built; see the session entry "FT-151 Center the canvas on the chosen
person". Still owed: a check on an Android phone.

#### FT-152 — Fit the tree and keep the place while zooming

`Done · P2 · E12` · **Tracking:** [#88](https://github.com/jlvarona/family-tree/issues/88) · **Depends on:** FT-150 (zoom at a point).

As someone exploring a tree, I can see all of it with one press, and zooming doesn't lose my place.

**Acceptance criteria:**

- A *Fit* button beside the zoom buttons shows the whole drawn tree, centered with a margin. A
  small tree isn't enlarged beyond 100%.
- Fitting may go below today's 50% minimum when the tree needs it. How far, and what cards show
  when their text is unreadable, is settled in the story.
- The zoom buttons and the reset keep the middle of the canvas in place, and a pinch the point
  between the fingers, instead of the top-left corner. FT-150's visibility limit wins over both.
- *Fit* is on phones too, is named for screen readers and works from the keyboard. Nothing fits
  automatically: opening, saving and hiding the panel keep the zoom.

**Verification:** unit tests for the fit and anchoring calculations, including where the
visibility limit wins; rendered tests for small,
wide and tall trees and each zoom control; Chrome and Android checks.

**Outcome (2026-12-28):** built; see the session entry "FT-152 Fit the tree and keep the place
while zooming".

#### FT-153 — Find a person in the tree

`Done · P2 · E12` · **Tracking:** [#89](https://github.com/jlvarona/family-tree/issues/89) · **Depends on:** FT-151.

As someone looking for a relative, I type their name and the tree takes me to them.

**Acceptance criteria:**

- A *Find person* control on the tree screen searches everyone the viewer can see, by any part
  of the name and ignoring accents and case, reusing the relationship editor's person search.
  Results show dates when known, to tell namesakes apart.
- Choosing a result selects the person and centers them (FT-151). The view and its root person
  don't change.
- If they aren't in the current branch view, say so and offer *Show in whole tree*; never switch
  views silently.
- Private placeholders never appear in the results or reveal that a name exists.
- Works with the keyboard alone (open, arrows, Enter, Escape), with screen readers and on phones.
  It sends no request: the names are already in the loaded tree.
- Finding someone keeps an unsaved relationship draft (FT-129 rules).

**Verification:** search tests (accents, both surnames, namesakes, hidden people); controller
tests for a person inside and outside the view and with a draft open; Chrome walkthrough.

**Outcome (2026-12-29):** built; see the session entry "FT-153 Find a person in the tree".

#### FT-154 — Move around the tree with the keyboard

`To do · P2 · #23 · E12` · **Tracking:** [#90](https://github.com/jlvarona/family-tree/issues/90) · **Depends on:** FT-150, FT-151 (centering), FT-152 (zoom controls).

As someone using the keyboard, I can move around and zoom the tree without a pointer.

**Acceptance criteria:**

- With the focus on the canvas or a card, the arrow keys move the view by a step, Page Up and
  Page Down by most of a screen, Home centers the root person (or the selected person if there
  is none), and `+`, `-` and `0` zoom in, zoom out and reset.
- Tab still goes through cards, dots, lines and handles; a card, dot or line that takes the
  focus is brought into view if hidden.
- Keys typed in a field, menu or form never move the tree. Escape and browser Back behave as in
  FT-116, and browser shortcuts such as Ctrl+`+` stay the browser's.
- The shortcuts can be discovered from the screen and by a screen reader.
- Moving from relative to relative with the arrow keys is not part of this story.

**Verification:** rendered key tests with the focus on the canvas, a card and a text field;
Chrome keyboard-only walkthrough.

#### FT-155 — Mini-map of the tree

`Done · P2 · E12` · **Tracking:** [#91](https://github.com/jlvarona/family-tree/issues/91) · **Depends on:** FT-150.

As someone in a large tree, I see where I am in the whole drawing and jump elsewhere.

**Acceptance criteria:**

- On wider layouts a small map in a corner of the canvas shows the people drawn in the current
  view as shapes without names, marks the selected and root person, and outlines the visible area.
- Clicking the map centers the canvas there; dragging moves the view as the pointer moves. The
  outline follows panning, zooming and resizing.
- It hides itself when the whole tree is visible, and can be hidden and shown again; that choice
  is remembered on the device like *Show dates*.
- It never covers the zoom buttons, takes a connection drop or shows more than the canvas does
  about private people. Phones don't show it.
- Screen readers skip it: the keyboard (FT-154) and *Find person* (FT-153) cover the same need.
- Panning stays smooth on a large synthetic tree; record its size and the result.

**Verification:** unit tests for the map's scale and positions; rendered tests for click, drag,
hiding and the remembered choice; Chrome walkthrough on a large tree.

**Outcome (2026-12-30):** built; see the session entry "FT-155 Mini-map of the tree".

---

### E13 — User profile and account settings

**Goal**

Give every signed-in user one place to manage their own account, even
before they join a tree. The app always uses light colors.

**Delivery order**

[Settings and date format](#ft-158--open-settings-from-the-account-menu) and
[password change](#ft-160--change-my-password-from-settings) are done. Profile
editing (FT-161, done) came before the family anniversary calendar (FT-162, done).
The app keeps its current light theme. Appearance controls are deferred
and do not block any of these stories.

**Shared acceptance criteria**

- Cover web, Android and iOS. Use English and Spanish for text, accessible names
  and feedback. All actions stay reachable on a small screen and at large text
  sizes. Check focus order, keyboard operation where available and screen readers.
- Only the signed-in user can manage their account. Tree roles grant no additional
  access. Changing an account never edits a linked person, tree membership or grant.
  The app audits changes to account data without recording passwords or tokens.
- On mobile, a cached account remains readable offline with the usual notice.
  Explain which actions require a connection. Never queue offline writes. Ended
  sessions clear the account view and cached details before another user signs in.
- Verify each story on all three clients. Record missing device checks explicitly,
  including iOS checks that need a Mac. A phone-sized browser only covers web.

Only Settings and Sign out appear in the menu for now. Leave room to add actions
later. A language selector, account photo and native desktop host are outside E13.
The existing *Show dates* toggle stays with the tree.

#### FT-158 — Open Settings from the account menu

- **Priority** P2
- **Status** Done · E13 (2026-12-29, [session entry](#2026-12-29--ft-158-open-settings-from-the-account-menu))
- **Depends on** FT-141 (account date format), FT-148 (web sign-out)
- **Story** As a signed-in user, I want to see my account details and date preferences together, so I can check which account I am using and avoid confusing the day and month when entering family dates.

**Acceptance criteria**

- On every signed-in screen, opening **Account** offers **Settings** and **Sign out**.
  The menu contains no preference controls. Dismissing it returns focus to Account.
- **Settings** closes the menu and opens a dedicated screen. **Profile** shows my
  account display name and email even when I have no trees. Long values remain
  readable. While account details load, the screen indicates progress. A failed
  load offers a retry and a way back.
- **Date format** marks my saved choice and shows a sample for each option.
  Keep Automatic (device locale), day/month/year, month/day/year, year-month-day
  and month by name. The Automatic sample reflects the current device.
- A selection updates date display and entry immediately and persists across
  sign-ins and devices. Stored dates stay unchanged. A failed save restores the
  previous choice, announces the error and lets me try again.
- Back from Settings returns to the previous screen with the same tree view,
  zoom, position, selection and unsaved work. Web Escape and platform Back close
  one layer at a time. Changing date format never silently changes a draft date.
- Sign out remains reachable from the menu even if the account fails to load.
  On web it still ends the Keycloak session. Back cannot redisplay account details
  after sign-out.

#### FT-159 — Choose System, Light or Dark appearance

- **Priority** P3
- **Status** Draft · E13 · Deferred for a future enhancement, unscheduled
- **Depends on** FT-158
- **Story** As a user who switches devices, I want to choose how the app looks, so I can read the tree comfortably without configuring every device separately.

**Acceptance criteria**

- **Settings → Appearance** shows **System**, **Light** and **Dark** with my saved
  choice selected. Accounts without a preference, including older offline copies,
  default to System.
- System follows the current device, including changes while the app is open.
  Light and Dark stay fixed. Two devices with opposite system settings display
  different themes when the same account selects System.
- Changing the option immediately updates the signed-in app, including the
  tree canvas, person pages, forms, calendars and dialogs. Text, focus indicators,
  errors, selected cards, private people and relationship lines remain legible
  and distinguishable in both themes. Hosted Keycloak pages keep their own theme.
- The choice survives restart and appears on another device at the next account
  load. A failed save restores the prior choice and announces how to retry.
  A delayed response cannot undo newer date or appearance settings.
- An invalid choice is rejected without changing the account. Changing my
  preference leaves other accounts on the device unaffected.

#### FT-160 — Change my password from Settings

- **Priority** P2
- **Status** Done · E13 (2026-12-31, [session entry](#2026-12-31--ft-160-change-my-password-from-settings))
- **Depends on** FT-158, FT-003 (Keycloak identity)
- **Story** As a signed-in user, I want to go straight to the password change form, so I can replace a password I no longer trust without searching through account administration pages.

**Acceptance criteria**

- **Settings → Security → Change password** starts Keycloak's password change
  flow directly in the platform's sign-in browser. Keycloak handles any required
  reauthentication, password entry, policy feedback and confirmation.
- Passwords never pass through the app, its API, logs or audit records.
  A rejected password lets me correct the entry in Keycloak.
- After a successful change I return to Settings if still signed in. With a
  disposable test account, verify the new password works and the old one fails.
- Cancelling or dismissing the browser returns me to the app without claiming
  success. If the session has ended, the normal sign-in flow applies.
- If the action cannot start, explain the failure and allow retry or return.
  A stale return after sign-out cannot reopen the previous account.

#### FT-161 — Edit my account name and email through Keycloak

- **Priority** P2
- **Status** Done · E13 (2026-12-31, [session entry](#2026-12-31--ft-161-edit-my-account-name-and-email))
- **Depends on** FT-158, FT-003 (Keycloak identity)
- **Story** As a returning user, I want to correct my account name and email, so I can keep my contact details current without losing access to my trees.

**Acceptance criteria**

- **Settings → Profile → Edit profile** opens Keycloak for my account. I can
  change my name or email subject to the realm's permissions and verification
  requirements. Explain any field I cannot edit.
- After I return, Settings shows the confirmed name and email. The header shows
  the updated email wherever it displays one. Both changes survive a fresh sign-in,
  including for existing users whose name was copied only at account creation.
- A pending address is never presented as verified. An email-addressed invitation
  still requires the matching verified email. The same email on a different
  identity never links accounts or transfers access.
- Cancelling leaves unchanged fields intact. If refresh fails, explain that the
  latest details could not be confirmed and offer retry without resubmitting the
  edit. A delayed response from another session cannot revert a confirmed change.
- Changing both fields keeps the same account, preferences, memberships and access.
  A linked person's name stays unchanged.

---

## Database design

PostgreSQL 16. One schema. Every tenant-owned table carries `tree_id` (`union_child`
and `citation` since V2), and every reference between tenant-owned rows is a
composite `(id, tree_id)` foreign key, so a row can only point at rows in its own
tree. **One exception:** the polymorphic citation target (`target_type` +
`target_id`) has no foreign key. V2's preflight checked existing targets once, during
the migration; ongoing target validation is deferred to the application in FT-002.
Relationships go through `union_record` / `union_child`, never direct parent/child
columns on `person` (`AGENTS.md`: *"Union model"*). Source of truth, in order:
[`V1__init.sql`](../server/src/main/resources/db/migration/V1__init.sql),
[`V2__tree_scoped_references.sql`](../server/src/main/resources/db/migration/V2__tree_scoped_references.sql),
[`V3__account_oidc_identity.sql`](../server/src/main/resources/db/migration/V3__account_oidc_identity.sql),
[`V4__place_and_union_child_versions.sql`](../server/src/main/resources/db/migration/V4__place_and_union_child_versions.sql),
[`V5__union_child_version_sequence.sql`](../server/src/main/resources/db/migration/V5__union_child_version_sequence.sql),
[`V6__media.sql`](../server/src/main/resources/db/migration/V6__media.sql),
[`V7__grants.sql`](../server/src/main/resources/db/migration/V7__grants.sql),
[`V8__grant_side_direction.sql`](../server/src/main/resources/db/migration/V8__grant_side_direction.sql),
[`V9__invitations.sql`](../server/src/main/resources/db/migration/V9__invitations.sql) …
[`V13__union_end_reason_and_write_requests.sql`](../server/src/main/resources/db/migration/V13__union_end_reason_and_write_requests.sql),
[`V14__IsoDates.kt`](../server/src/main/kotlin/db/migration/V14__IsoDates.kt) (FT-140, a Kotlin
migration in `server/src/main/kotlin/db/migration`, found by Flyway on the classpath),
[`V15__account_date_format.sql`](../server/src/main/resources/db/migration/V15__account_date_format.sql) (FT-141),
[`V16__person_save_requests.sql`](../server/src/main/resources/db/migration/V16__person_save_requests.sql) (FT-132),
[`V17__per_parent_relationships.sql`](../server/src/main/resources/db/migration/V17__per_parent_relationships.sql) (FT-112),
[`V18__combined_relationship_proposals.sql`](../server/src/main/resources/db/migration/V18__combined_relationship_proposals.sql) (FT-122),
[`V19__account_profile_as_of.sql`](../server/src/main/resources/db/migration/V19__account_profile_as_of.sql) (FT-161).

### Entity-relationship diagram

```mermaid
erDiagram
    ACCOUNT {
        uuid id PK
        text oidc_issuer UK
        text oidc_subject UK
        text email
        text display_name
        text locale
        text date_format
        timestamptz profile_as_of
        timestamptz created_at
    }
    ACCOUNT_AUDIT {
        uuid id PK
        uuid account_id FK
        text field
        text before_value
        text after_value
        timestamptz at
    }
    TREE {
        uuid id PK
        text name
        uuid owner_account_id FK
        bigint version
        timestamptz created_at
    }
    MEMBERSHIP {
        uuid tree_id PK
        uuid account_id PK
        uuid person_id FK
        text status
        bigint version
    }
    PERSON {
        uuid id PK
        uuid tree_id FK
        text given_names
        text surname_paternal
        text surname_maternal
        text sex
        boolean is_living
        uuid profile_media_id
        text bio
        uuid created_by_account_id FK
        bigint version
    }
    PLACE {
        uuid id PK
        uuid tree_id FK
        text name
        text hierarchy
        double latitude
        double longitude
        bigint version
    }
    UNION_RECORD {
        uuid id PK
        uuid tree_id FK
        uuid partner1_id FK
        uuid partner2_id FK
        text type
        text start_date_text
        date start_date_earliest
        date start_date_latest
        bigint version
    }
    UNION_CHILD {
        uuid tree_id FK
        uuid union_id PK
        uuid child_id PK
        bigint version
    }
    UNION_CHILD_PARENT {
        uuid tree_id FK
        uuid union_id PK
        uuid child_id PK
        uuid parent_id PK
        text relation
    }
    EVENT {
        uuid id PK
        uuid tree_id FK
        uuid person_id FK
        uuid union_id FK
        text type
        text date_text
        date date_earliest
        uuid place_id FK
        text notes
        bigint version
    }
    SOURCE {
        uuid id PK
        uuid tree_id FK
        text title
        text type
        text author
        bigint version
    }
    CITATION {
        uuid id PK
        uuid tree_id FK
        uuid source_id FK
        text target_type
        uuid target_id
        text page
        smallint confidence
        uuid media_id FK
    }
    MEDIA {
        uuid id PK
        uuid tree_id FK
        text purpose
        text status
        text content_type
        bigint upload_byte_size
        text upload_key UK
        text storage_key UK
        bigint byte_size
        int width
        int height
        text sha256
        uuid uploaded_by_account_id FK
        bigint version
    }
    AUDIT_LOG {
        uuid id PK
        uuid tree_id FK
        uuid actor_account_id FK
        text entity_type
        text entity_id
        text action
        text before_json
        text after_json
        timestamptz at
    }
    ACCOUNT_IDENTITY_RESOLUTION {
        uuid id PK
        uuid account_id FK
        text oidc_issuer
        text oidc_subject
        text evidence
        uuid replaced_account_id
        text resolved_by
        timestamptz resolved_at
    }
    TREE_GRANT {
        uuid id PK
        uuid tree_id FK
        uuid account_id FK
        text role
        uuid anchor_person_id FK
        text direction
        int depth
        boolean include_partners
        bigint version
        uuid created_by_account_id FK
        timestamptz created_at
    }
    TREE_GRAPH_GENERATION {
        uuid tree_id PK
        bigint generation
    }
    GRANT_SCOPE {
        uuid grant_id PK
        uuid person_id PK
        uuid tree_id FK
    }
    GRANT_SCOPE_STATE {
        uuid grant_id PK
        uuid tree_id FK
        bigint grant_version
        bigint graph_generation
        timestamptz built_at
    }
    INVITATION {
        uuid id PK
        uuid tree_id FK
        bytea token_digest UK
        text email
        uuid person_id FK
        timestamptz expires_at
        uuid created_by_account_id FK
        timestamptz created_at
        bigint version
    }
    INVITATION_GRANT {
        uuid id PK
        uuid invitation_id FK
        uuid tree_id FK
        int ordinal
        text role
        uuid anchor_person_id FK
        text direction
        int depth
        boolean include_partners
    }

    ACCOUNT ||--o{ ACCOUNT_IDENTITY_RESOLUTION : resolved_by
    ACCOUNT ||--o{ TREE : owns
    ACCOUNT ||--o{ MEMBERSHIP : grants
    TREE ||--o{ MEMBERSHIP : has
    TREE ||--o{ PERSON : contains
    TREE ||--o{ PLACE : contains
    TREE ||--o{ UNION_RECORD : contains
    TREE ||--o{ EVENT : contains
    TREE ||--o{ SOURCE : contains
    TREE ||--o{ AUDIT_LOG : logs
    TREE ||--o{ UNION_CHILD : contains
    TREE ||--o{ CITATION : contains
    PERSON ||--o{ MEMBERSHIP : links_to
    PERSON ||--o{ UNION_RECORD : partners_in
    UNION_RECORD ||--o{ UNION_CHILD : has
    PERSON ||--o{ UNION_CHILD : child_in
    UNION_CHILD ||--o{ UNION_CHILD_PARENT : records
    PERSON ||--o{ UNION_CHILD_PARENT : parent_in
    PERSON ||--o{ EVENT : subject_of
    UNION_RECORD ||--o{ EVENT : subject_of
    PLACE ||--o{ EVENT : located_at
    SOURCE ||--o{ CITATION : cited_by
    ACCOUNT ||--o{ PERSON : created_by
    ACCOUNT ||--o{ AUDIT_LOG : acted_as
    TREE ||--o{ MEDIA : contains
    ACCOUNT ||--o{ MEDIA : uploaded
    MEDIA |o--o| PERSON : profile_photo_of
    MEDIA |o--o| CITATION : scan_of
    MEMBERSHIP ||--o{ TREE_GRANT : holds
    PERSON ||--o{ TREE_GRANT : anchors
    TREE ||--|| TREE_GRAPH_GENERATION : versioned_by
    TREE_GRANT ||--o{ GRANT_SCOPE : resolves_to
    TREE_GRANT ||--o| GRANT_SCOPE_STATE : stamped_by
    PERSON ||--o{ GRANT_SCOPE : covered_by
    TREE ||--o{ INVITATION : invites_to
    ACCOUNT ||--o{ INVITATION : created_by
    PERSON |o--o| INVITATION : links
    INVITATION ||--o{ INVITATION_GRANT : proposes
    PERSON ||--o{ INVITATION_GRANT : anchors
```

### Table reference

**`account`** — a login; *not* tenant-scoped (one person can belong to many trees).
Identified by `(oidc_issuer, oidc_subject)` (V3): unique as a pair, both or neither
set, and immutable once set (trigger `account_identity_immutable`). Both are null only
on legacy accounts awaiting resolution, which no request can reach. `email` and
`display_name` are profile data refreshed from the token, the address *not* unique since V3.
`profile_as_of` (V19, FT-161) is the issue time of the token they came from; only a later
one changes them (null, for accounts from before V19: the next token does). `locale` is constrained
to `en`/`es`. `date_format` (V15, FT-141) is the account's `DateFormat`: `AUTO` (default:
the platform locale decides), `DAY_MONTH_YEAR`, `MONTH_DAY_YEAR`, `YEAR_MONTH_DAY` or
`MONTH_NAME`.

**`account_audit`** (V15, FT-141) — the account's own changes, which can't go in the
tree-scoped `audit_log` (an account belongs to no tree): `account_id → account`, the
`field`, `before_value`, `after_value` and `at`. Immutable and append-only, written in the
change's transaction; `dateFormat` and, since FT-161, `displayName` and `email`.

**`account_identity_resolution`** (V3) — one row per legacy account an operator bound
with `resolve_legacy_account`: the identity, the evidence for the mapping, the
replaced empty account (if any, no FK since that row is deleted), the database user
and time. The view **`unbound_legacy_account`** lists accounts still awaiting
resolution, with what references them. Steps are in README "Resolving legacy accounts".

**`tree`** — the tenant boundary. `owner_account_id → account`. Carries `version` for
future optimistic-concurrency use.

**`person`** — `tree_id → tree`. Three-part name (`given_names`,
`surname_paternal`, `surname_maternal` — never concatenated). `sex` constrained to
`FEMALE`/`MALE`/`UNKNOWN`. `is_living` drives server-side redaction. `created_by_account_id`
is nullable because people without accounts (deceased relatives, children) can be
created by any contributor. Indexed on `tree_id`, plus three `gin`/`pg_trgm` trigram
indexes on the name columns backing the fuzzy duplicate-check.

**`place`** — `tree_id → tree`; shared within a tree, referenced by `event.place_id`.

**`change_proposal`** (V10, FT-014) — `tree_id → tree`; proposer and reviewer are
same-tree members (`(tree_id, account_id) → membership`). `operation` (13 values, one per
proposable write; V18 adds `CREATE_UNION_WITH_CHILD`, FT-122's new family with its child), `target_id` (text: person, union or event ID, `union:child`, or the
union of a new child link; null for other creates), `base_version`, `payload` (the write's
JSON body without `version`), `subject_ids uuid[]` (non-empty; no foreign keys), `reason`
(`OUTSIDE_BRANCH`/`WIDENS_REACH`/`REVEALS_PRIVATE`), `status`
(`PENDING`/`APPLIED`/`REJECTED`/`WITHDRAWN`), `reviewer_account_id`, `approved_fields`
(JSON list), `created_at`, `decided_at`, `version`. Checks tie `decided_at` to a
non-pending status, a reviewer to `APPLIED`/`REJECTED`, and `approved_fields` to
`APPLIED`. Indexed by `(tree_id, status, created_at desc)` and `(tree_id,
proposer_account_id)`. Rows are never deleted.

**Versions (FT-001).** `person`, `union_record`, `event` and `source` have had
`version` since V1; V4 added it to `place` and `union_child` (`not null default 1`, so
existing rows start at 1). Since V5, `union_child.version` comes from
`union_child_version_seq` on every insert and update, so a recreated link never reuses
a version. Every update is a conditional `UPDATE … WHERE version = ?`
that increments it in the same statement; a mismatch is a `409` with nothing written.
Deletes are conditional on the version too, and a record that another row in its tree
references (a foreign key, or a citation's polymorphic target) is not deleted (`409`);
no foreign key between real records cascades. The only cascades are V7's derived
grant-scope cache rows, which go with their person or grant. `tree.version` is still unused.

**`union_record`** (named to dodge the `UNION` SQL keyword) — `tree_id → tree`,
`partner1_id → person` (required), `partner2_id → person` (nullable — a union can be
recorded with one known partner). `type` constrained to
`MARRIED`/`PARTNERS`/`UNKNOWN` since V13 (FT-113; `DIVORCED` rows became `MARRIED` with
`end_reason = 'DIVORCE'`, end date and version unchanged). `end_reason` (V13, nullable) is
`UNKNOWN`/`DIVORCE`/`SEPARATION`/`DEATH`. A `check` forbids a union with the same
person as both partners. Dates are stored three ways per bound
(`*_text`, `*_earliest`, `*_latest`): since V14 (FT-140) `*_text` holds the ISO 8601 / EDTF
value (`1901-03-12`, `1890~`, `[..1901]`, `[1880..1885]`, `1880/1885` …; union, event and
source alike), with its sortable range beside it. Both partners must be in the union's tree (V2).
The `*_earliest`/`*_latest` columns (union, event, source) stay PostgreSQL `date`, but
Exposed maps them with `db/GedcomDateColumnType`. It writes a `date`-typed `PGobject`
holding PostgreSQL's own text (for example `4714-11-24 BC`) and reads through the
driver's typed `java.time.LocalDate` conversion. Exposed's javatime `date()` went through
`java.sql.Date` and legacy `Calendar` handling, so dates before the Gregorian cutover
shifted (`24 Nov -4713` was stored as `4713-01-01 BC` and returned as `-4713-11-23`).
Binding `LocalDate` directly fails too: pgjdbc 42.7.x writes anything before
`4713-01-01 BC` as `-infinity`. Rows written before FT-071 are left as stored.

**`write_request`** (V13, FT-113) — what a create sent with a client request ID did:
`(tree_id, account_id, request_id)` primary key, `operation` (`CREATE_UNION`, `ADD_CHILD`,
`CREATE_UNION_WITH_CHILD`; V16, FT-132: `CREATE_PERSON`, `SAVE_PERSON`), a SHA-256 `fingerprint`
of the operation, path target and body, and the `union_id`, `child_id` or `proposal_id` it
produced, or (V16) the `person_id` and the `proposal_ids` (`uuid[]`, one per queued part) of a
person save (not foreign keys: a removed record makes a retry a `409`; deleting or merging away
a person clears its `person_id`). Written in the write's transaction; rows older than 7 days
are deleted by the next claim in the tree (index `(tree_id, created_at)`).

**`union_child`** — the child's membership of a family; composite PK `(union_id, child_id)`.
`tree_id` (V2) is copied from the union; same-tree foreign keys require the union and the
child to be in that tree. V17 (FT-112) dropped its family-level `relation` and deleted every
existing link (user decision: test data; the proposals and retry records of child-link writes
went too, and the graph generation of trees with links advanced), and added the unique key
`(union_id, child_id, tree_id)` for its parent rows.

**`union_child_parent`** (V17, FT-112) — the child's relationship to one parent of the family:
PK `(union_id, child_id, parent_id)`, `relation` in `BIRTH`/`ADOPTED`/`STEP`/`FOSTER`
(Biological is `BIRTH`). A partner with no row is "Not specified". `(union_id, child_id,
tree_id)` references its link (`on delete cascade on update cascade`, so the rows go and move
with it), `(parent_id, tree_id)` a person of the same tree (`union_child_parent_parent_same_tree_fkey`,
a `409` `RECORD_REFERENCED` on deleting that person), and `parent_id <> child_id`. The service
keeps every parent a partner of the family; the rows change only with the link's version.

**`event`** — belongs to *exactly one* of `person_id` or `union_id` (enforced by a
`check` constraint, mirrored by `Event`'s `init` block in `:core`). `type` is one of 11
GEDCOM-style event kinds. Same three-column date encoding as `union_record`. The
person, union and place must all be in the event's tree (V2).

**`source`** — reusable across many facts. `type` is one of 11 kinds (vital record,
census, church record, newspaper, family bible, oral history, and since V12 (FT-062)
notarial, military, immigration and cemetery records; other), enforced by the named
check constraint `source_type_check`.

**`citation`** — ties one fact to one `source`. The polymorphic target is
`target_type` (`PERSON`/`EVENT`/`UNION`) plus `target_id`. The schema has no
target FK; FT-002's create route validates the target in the application
(`CitationTarget` in `:core`, `CitationTargetKind` in the server), resolving it and the
source in the citation's tree. `confidence` ranges from `0` to `3` (unreliable →
primary evidence). `tree_id` (V2) is set to the URL's tree, and a same-tree foreign key
keeps the source in that tree. V2's preflight also checked existing targets. A
same-tree citation blocks deleting its person, union or event (FT-001); the citation
writer locks the source and the target `FOR KEY SHARE` first (decisions table).
`media_id` (V6) is an optional scan: a same-tree foreign key to `media`, unique (one
citation per scan). FT-002 added no migration and no version column (citations have
no update or delete route yet).

**`media`** (V6, FT-008) — one uploaded image. `purpose` (`PROFILE_PHOTO` /
`CITATION_SCAN`) limits where it can be attached; `status` moves `PENDING` →
`READY` or `REJECTED`, both final, with `version` advancing. `content_type` is
JPEG or PNG; `upload_byte_size` (1 B–20 MiB) is the declared size the upload must
match. `upload_key` (`uploads/{tree}/{media}`) and `storage_key`
(`media/{tree}/{media}/{sha256}`) are generated by the server and never sent to
clients; checks require `storage_key`, `byte_size`, dimensions, `sha256` and
`finalized_at` exactly for `READY`. `person (profile_media_id, tree_id)` and
`citation (media_id, tree_id)` reference `(id, tree_id)`, so an image is only
attached inside its tree. Each media row is attached at most once:
`person_profile_media_id_key` (deferred to commit, so a merge can move the retired
person's photo to the survivor before deleting the retired row) and
`citation_media_id_key`. There is no media delete yet: a replaced, unchosen (merge)
or unused image stays stored, readable by the owner only. V6's preflight stops if
either column already had a value (none could, since no route set them).

**`membership`** — links an `account` to a `tree` and, once set, to that member's own
`person` (drives the home branch, `:core` `HomeBranch`). Composite PK
`(tree_id, account_id)`. A linked `person_id` must be in the same tree (V2), and since
V9 (FT-011) a person is linked to at most one membership of its tree
(`membership_tree_person_key`, partial unique index; V9's preflight stops on existing
duplicates) and `version` advances on every change (existing rows start at 1). Written
at tree creation (the owner), by invitation redemption and owner linking (FT-011, both
behind `INVITATIONS_ENABLED`), and by merges (FT-007).

**`invitation`** / **`invitation_grant`** (V9, FT-011) — a pending invitation and the
grants it proposes.
- `token_digest` is the SHA-256 (32 bytes, unique) of the 256-bit token; the token
  itself is never stored. `email` is a delivery address (3–254 characters), never an
  identity. `expires_at > created_at`.
- `(person_id, tree_id) → person` and `invitation_grant (anchor_person_id, tree_id) →
  person` are real same-tree references: they block a person delete (`409`) and a merge
  retiring that person (`409`). At most one pending invitation per person
  (`invitation_tree_person_key`).
- `invitation_grant` has the `tree_grant` role, direction and depth checks and an
  `ordinal`; `(invitation_id, tree_id) → invitation` cascades.
- A row exists only while pending: redemption copies the grants to `tree_grant`,
  links the membership and deletes it; revocation deletes it. History is in
  `audit_log` (entity `Invitation`, `DELETE` with `after` = `{outcome: ACCEPTED|REVOKED}`),
  which never holds the token, its digest or the email address.

**`tree_grant`** (V7, V8; FT-010) is a branch grant held by one membership. Named
`tree_grant` because `GRANT` is an SQL keyword.
- `(tree_id, account_id) → membership` makes it same-tree by construction. The
  membership can have any status.
- `role` is `ADMIN`/`BRANCH_OWNER`/`CONTRIBUTOR`/`VIEWER`; what each allows is
  FT-012's (`:core` `EditAuthority`). The schema still accepts ADMIN on any branch;
  `GrantService` and invitations refuse new ones that aren't `WHOLE_TREE`, and a stored
  one carries no authority.
  `direction` is `ANCESTORS`/`DESCENDANTS`/`SIDE`/`WHOLE_TREE` (`SIDE` since V8).
- `depth` is null (unlimited) or positive. It caps the generations of an ancestor or
  descendant branch, only the ascent of a side, and is ignored for a whole tree.
  `include_partners` is the fourth part of the branch.
- `(anchor_person_id, tree_id) → person (id, tree_id)` is a real reference. It blocks
  a person delete (`409`) and a merge that would retire the anchor (`409`).
- `version` advances on every update, which makes the cached scope stale.
- Written only by `GrantService` (owner-only, audited as `Grant`). No route yet.

**`tree_graph_generation`** (V7, FT-010) has one row per tree (backfilled, inserted
with each new tree). `generation` advances in the same transaction as every write
that can change a branch: people created or deleted, unions, child links and merges.

**`grant_scope`** / **`grant_scope_state`** (V7, FT-010) are the derived cache of a
grant's resolved person IDs. The state row records the `grant_version` and
`graph_generation` the scope was built from. A scope is served only while both are
still current; otherwise a snapshot read computes it without writing and
`GrantScopeService.refreshScope` rebuilds it. Both tables reference
`tree_grant (id, tree_id)`, and `grant_scope` also references `person (id, tree_id)`,
all `on delete cascade`. A scope person is therefore always in the grant's tree, and
cache rows never block a delete or count as a reference.

**`audit_log`** — immutable, append-only, written in the same transaction as the
mutation it describes. `before_json`/`after_json` are plain `text` holding
JSON-*encoded* snapshots, not Postgres `jsonb` — nothing queries into them yet, so
`jsonb`'s binding overhead with the JDBC driver wasn't worth it; revisit via a new
migration if that changes. Since V11 (FT-016) `audit_log_tree_at_idx (tree_id, at desc,
id desc)` serves the activity feed's order and keyset cursor, and `reverts_entry_id`
(nullable, `→ audit_log`) names the entry a revert undid (null on every other entry,
including all written before V11). The feed reads snapshots as text; it never queries
into them.

### Deliberate omissions (for now)

- **No row-level security yet.** `TreeService.getTreeForReader` requires an active
  membership in the requested tree; writes are authorized from grants inside their
  transaction (FT-012, `WriteAccess`), and owner-only operations still go through
  `TreeService.getTreeForWriter` (FT-068). Repositories filter every lookup by
  `tree_id`, and V2's same-tree foreign keys enforce referential isolation in the
  database (FT-065). FT-017 tracks RLS as a later defense-in-depth measure.
- **`change_proposal` (V10, FT-014) has no foreign keys to people.** Its subjects are a
  `uuid[]`, so a pending proposal never blocks a delete or merge; approval re-resolves
  everything in the tree. Proposals are created only while the sharing gate
  `INVITATIONS_ENABLED` is on (off by default). Grants and their resolved
  scopes exist since V7 (FT-010) and invitations since V9 (FT-011, off by default).
  Grants and home branches decide writes since FT-012; grants (not home branches) decide
  living-person read redaction since FT-013.
  FT-012 needed no migration.
- **No `media_tag` table yet.** FT-008 covers profile photos and citation scans; the
  per-person gallery and tagging several people in one photo (`MediaTag`) come later.
