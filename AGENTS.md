# AGENTS.md

Instructions for AI coding agents (Claude Code, Codex, Junie, etc.) working in this repository.

## Read first

1. [ARCHITECTURE.md](ARCHITECTURE.md) — modules, core concepts, permission rules.
2. [docs/concept-architecture.md](docs/concept-architecture.md) — product scope, data model, decisions log, roadmap.
3. [docs/mockups/](docs/mockups/) — desktop tree view and person page (layout reference; they render only on the design canvas).
4. [docs/delivery-log.md](docs/delivery-log.md) — what's actually been built so far, session by session, and the current DB design. Add an entry here at the end of a session that changes what's built; don't let it drift from the code.

Before committing a change, review all affected documentation. Update the README for setup, commands, or
test requirements, the architecture and decisions docs for design changes, and the delivery log for
shipped work, verification, schema changes, or backlog status. Include the relevant documentation
updates in the commit that changes the behavior.

## Project status

The Phase 1 server foundation and shared domain model are implemented. The web client (FT-005)
signs in with Keycloak and covers the owner workflow, tree views, the person page (FT-006, with
read-only source citations) and profile photo upload through presigned URLs (FT-008). Phase 2 has started: grants
and their cached branch scopes are stored and resolved (FT-010), and since FT-012 they and the home branch decide
server-side writes (FT-014 queues out-of-branch edits as proposals when sharing is enabled), and since FT-013 grants
also decide which living people a member sees (the home branch reveals no one; clients render the server's `redacted`
flag). Invitations, account-to-person linking and home branches (FT-011) exist server-side,
with a web join page for invitation links, behind the default-off `INVITATIONS_ENABLED` sharing gate.
Change proposals (FT-014) queue out-of-branch and scope-widening writes for the tree owner or the
branch owner of every affected person (only the tree owner approves an expansion of the author's access), as the
second half of the default-off `INVITATIONS_ENABLED` sharing gate; the web tree screen has a small proposal panel. FT-015 adds side views for an explicitly
chosen anchor (`GET …/people/{id}/side`, the web *Side* view) and "Side of [parent]" shortcuts, one per recorded
parent, so the user picks the parent and nothing infers mother or father. FT-016 adds the activity feed for the tree owner and
whole-tree admins (`GET …/activity`, the web *Activity* pane) and reverts a record's latest change through the same
write checks (`POST …/activity/{entryId}/revert`). FT-020 brings the same client to Android (Custom Tab sign-in
with a Keystore-encrypted session, phone layouts below 600 dp), and FT-021 to iOS (an `ASWebAuthenticationSession` sign-in sheet with the session in the Keychain; written on Windows, so not yet built on a Mac); FT-022 keeps what was viewed readable offline on both (read-only, with a banner), and FT-023 adds *Take photo* for profile photos on both; desktop still uses the starter UI. FT-113 saves a new family and a child link in one step, makes every relationship create retry-safe with a client request ID, checks cycles and biological parents in `:core`, and replaces the `DIVORCED` type with an end reason; FT-114 replaces *Link child* with one relationship editor (Connect to…, Add partner / parent / child / sibling) on the tree screen and the person page; FT-115 makes families and child lines selectable targets on the tree, draws a draft relationship as a dashed preview, and adds the drop logic the drag gestures of FT-116–FT-118 will use. FT-120 opens a family's details from its line or a person's *Families* list, with the edits, *Remove from family* and *Remove partnership* (a partnership with children is refused; no person is ever deleted), and *View relationship* for an existing connection. FT-116 adds, on the web, a connection handle to drag or press on the selected, hovered or focused card, browser Back and Escape that close one thing at a time (Forward never replays), a leave prompt for an unsaved draft, focus return and screen-reader announcements. FT-117 makes the phone editor a bottom sheet over the tree, names the source while picking on the tree, gives the handle a 48 dp touch area, and lets Android's predictive Back leave the app when nothing is open. FT-129 lets the web tree screen's side panel be hidden and shown again, keeping an unsaved relationship draft for *Resume editing*. FT-134 keeps web network failures (which Ktor reports as `kotlin.Error`, not an `Exception`) inside their operation: a person whose photo can't be fetched opens normally, failed pages offer Try again and a way back, and anything unhandled shows a standard message instead of a stack trace. FT-130 keeps the relationship editor's heading and Save/Cancel fixed while its questions scroll, at small window heights and large zoom. FT-140 stores and exchanges every date as ISO 8601 / EDTF, validated by `:core` `IsoDates` on the server (a `400` otherwise) and in the editor, and shown in words in the app's language. FT-141 adds an account date format (Automatic from the platform's language and region, or day/month/year, month/day/year, year-month-day, month by name), chosen in Settings (from the Account menu) and stored on the account. FT-131 adds the date input: typed in that format and the app's language, including uncertain dates, or picked on an inline calendar. FT-132 records optional birth and death dates (as BIRTH/DEATH events) when adding a person and in a new Edit person form on the person page, saved with the person as one retry-safe unit (queued part by part when it needs approval). FT-133 shows those dates on tree cards (full where they fit, years otherwise) from the whole-tree bundle, with a remembered *Show dates* toggle. FT-148 makes web sign-out always reach Keycloak's end-session page, also from an open panel (the history marker is unmarked in place instead of going Back, which cancelled the redirect). FT-144 keeps the web date calendar's month heading and day names on the days it shows (Material3's web formatter used the browser's zone, so behind UTC 13 March 1971 opened under "February 1971"). See [the delivery log](docs/delivery-log.md) for the current backlog and verification.

Current roadmap phase: **1. Foundations** — accounts, trees, people, unions, events, sources; full-tree and
ancestor/descendant views on web; photo upload.

## Stack

- Keep local development and CI as close to production as practical. Match deployed
  service versions and defaults when upgrading, and document necessary differences.
  Keep credentials, data and test resources isolated from production.
- Kotlin 2.4, Gradle (Kotlin DSL) with version catalog `gradle/libs.versions.toml`. Add every dependency there, never inline versions.
- Server: Ktor 3 (Netty), logback, kotlinx.serialization, PostgreSQL, Exposed, Flyway, and Keycloak OIDC.
  Integration tests use Testcontainers. AWS SDK integrations are planned for S3, SES, and SQS.
- Clients: Compose Multiplatform 1.12, Material 3, Ktor client (JS engine on web), kotlinx.serialization. SQLDelight (mobile offline cache, FT-022). Planned: Coil (images).
- Targets: Android, iOS (arm64 + simulator), JVM desktop, JS + Wasm web, JVM server.

## Commands

On Windows use `gradlew.bat` instead of `./gradlew`.

| Task | Command |
| --- | --- |
| Server | `./gradlew :server:run` |
| Desktop app | `./gradlew :app:desktopApp:run` (hot reload: `:app:desktopApp:hotRun --auto`) |
| Web (Wasm) | `./gradlew :app:webApp:wasmJsBrowserDevelopmentRun` |
| Android | `./gradlew :app:androidApp:assembleDebug` |
| iOS | open `app/iosApp` in Xcode |
| Server tests | `./gradlew :server:test` |
| Core tests (JVM) | `./gradlew :core:jvmTest` |
| Shared tests | `./gradlew :app:shared:jvmTest` (also `:app:shared:wasmJsTest`, `:app:shared:testAndroidHostTest`) |
| All checks | `./gradlew check` |

Run the relevant tests before saying a change is done.

## Where code goes

- Domain rules shared by server and clients (branch resolution, permission checks, date parsing, name formatting, duplicate scoring, validation) → `:core` commonMain, pure Kotlin, no I/O, fully unit tested.
- API DTOs → `:core` (`com.moxietech.family_tree.api`), `@Serializable`.
- Server features → `:server`, package `com.moxietech.family_tree.server.<feature>` with `routes` / `service` / `repository`.
- UI, view models, API client, tree layout → `:app:shared` commonMain. Platform code only in the matching `*Main` source set via `expect`/`actual`.
- Platform app modules stay thin entry points.

## Non-negotiable rules

- **Tenant isolation**: every table has `tree_id`; every query filters by it. Never return data across trees.
- **Permissions are enforced on the server.** Client-side checks are for UI only. Use the `:core` permission functions so server and UI agree.
- **Living-person privacy**: living people outside the caller's grants are redacted server-side ("Private", no dates/photos/bio).
- **Every write is audited** (actor, entity, before, after).
- **Out-of-branch edits become ChangeProposals**, never direct writes.
- **Union model**: relationships go through `Union` / `UnionChild`; do not add direct parent/child columns on Person.
- **Names**: store `given_names`, `surname_paternal`, `surname_maternal`; format via `:core`, never by string concatenation in UI.
- **i18n**: no hard-coded user-facing strings; Spanish and English resources from the start.
- **Media**: clients upload to S3 via presigned URLs; never stream file bytes through the API.
- **Migrations**: schema changes only through new Flyway migration files; never edit an applied migration.
- No secrets in the repo; use env vars / AWS Secrets Manager. `local.properties` is git-ignored.

## Story review workflow

- Track epics and stories only in [the delivery log](docs/delivery-log.md#story-status).
  Do not create, update or rely on GitHub issues for project tracking. Existing
  issue links are historical. Use FT IDs in branches, commits and pull requests.
  Keep the linked status table, totals, epic summaries and story details in sync.
- Start each story on a dedicated branch based on `main`. Include the story ID in
  the branch name and pull request title when one exists.
- Commit the implementation, tests, and affected documentation on the story branch.
  Run the relevant checks, push the branch, and open one pull request per completed
  story targeting `main`. Include what changed, why, and how it was verified.
- Share the pull request link and leave it open for review. Merge into `main` only
  after review and explicit authorization.

## Conventions

- Kotlin official code style (`kotlin.code.style=official`).
- Coroutines for all I/O; no blocking calls on request threads.
- Prefer small, focused files; one feature per package.
- Tests: `kotlin.test` in common code; Ktor `testApplication` for routes; Testcontainers Postgres for repositories.
- Commit messages: imperative, short subject, body explaining why.

## When unsure

Check the decisions table in `docs/concept-architecture.md`. If a decision is not recorded there, ask the user
rather than guessing, and record the answer in that table.
