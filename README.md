# Family Tree

A multi-tenant family-tree SaaS: a family builds one private, shared tree — people,
photos, life stories, source citations — and invites relatives to view or edit only the
branches they belong to. "Any person can be the focal point" (ancestors, descendants,
maternal/paternal side, re-centre on anyone) and "stories first" (a rich bio, a life
timeline, a photo gallery, not just names and dates) are the two things meant to set
this apart from a plain genealogy chart tool.

Kotlin Multiplatform end to end: one `:core` module of domain rules, validation and DTOs
shared by the Ktor server and every Compose Multiplatform client (Android, iOS, desktop,
web). See [ARCHITECTURE.md](ARCHITECTURE.md) for the module map and core concepts,
[docs/concept-architecture.md](docs/concept-architecture.md) for full product scope and
the decisions log, and [docs/delivery-log.md](docs/delivery-log.md) for what's actually
been built so far and the current database design.

**Status:** Phase 1 ("Foundations") is underway — accounts, trees, people, unions,
events, sources and the ancestor/descendant graph queries exist behind a real Postgres +
Keycloak backend. The web client (Compose for Web, JS and Wasm) signs in with Keycloak
and covers the owner workflow and the full, ancestor and descendant tree views
([Running the web client](#running-the-web-client)). Android and iOS mount the shared
client; iOS still awaits a Mac build and device validation. Native desktop still shows
the starter screen. See the delivery log for the exact cut line.

## Repository layout

| Module | What it is |
| --- | --- |
| [`core/`](./core/src) | Domain types, DTOs, validation, ISO 8601 / EDTF dates (parsing, conversion, display), name formatting — pure Kotlin, no I/O, shared by every target. Start in [`commonMain`](./core/src/commonMain/kotlin). |
| [`server/`](./server/src/main/kotlin) | The Ktor server: routing, Postgres persistence (Exposed + Flyway), Keycloak OIDC auth. |
| [`app/shared/`](./app/shared/src) | Compose Multiplatform UI, view models, API client — shared by Android/iOS/desktop/web. [`commonMain`](./app/shared/src/commonMain/kotlin) first; platform folders (`androidMain`, `iosMain`, `jvmMain`, `jsMain`, `wasmJsMain`) only for `expect`/`actual` code, and `webMain` (shared by JS and Wasm) for the browser wiring. |
| [`app/androidApp/`](./app/androidApp), [`app/desktopApp/`](./app/desktopApp), [`app/webApp/`](./app/webApp), [`app/iosApp/`](./app/iosApp) | Thin per-platform entry points. |
| [`docs/`](./docs) | Product concept, decisions log, delivery log, desktop mockups. |
| [`ops/keycloak/`](./ops/keycloak) | The seeded Keycloak realm used by local dev. |
| [`.railway/`](.railway/README.md), [`ops/railway/`](ops/railway/) | Railway project definition, runbook, production Dockerfiles, proxy and web realm. |

## Deploying to Railway

Follow the [Railway deployment runbook](.railway/README.md) to set up the dedicated
`family-tree` project in the existing Mappy Roadmap workspace. Only the Railway account
and workspace are shared. The project UUID and two HTTPS origins are intentionally
blank until provisioning. No deployment runs when you validate the definition.

```powershell
# From the repository root with Node 24 and npm
Push-Location .railway
npm ci --ignore-scripts
npm run check
Pop-Location
```

Before planning or applying from Windows, run the
[PowerShell preflight](.railway/README.md#windows-powershell-preflight) in that
session so the Railway SDK can find `railway.exe`.

See the [deployment architecture](ARCHITECTURE.md#infrastructure) for the network
boundaries. Keep the development realm, local credentials and Compose files local.

## Prerequisites

- **JDK 21** — Gradle's toolchain auto-provisions it (via `gradle/gradle-daemon-jvm.properties`); you don't need to install it yourself.
- **Docker Desktop** — runs the local Postgres and Keycloak used by the server and its tests.
- **Android Studio** (only for the Android app) and an Android SDK; point `local.properties` (git-ignored) at it.
- **Xcode on macOS** (only for the iOS app).
- On Windows, use `gradlew.bat`, or `./gradlew` from Git Bash — all commands below are written for Git Bash/macOS/Linux shells.

## Building

```bash
# One module at a time is faster while iterating (first run is slow; build/config cache speeds up the rest):
./gradlew :core:jvmTest          # :core compiles for every target as a side effect of this
./gradlew :server:compileKotlin

# The full cross-target build (compiles Android/iOS/JS/Wasm too — needs the Android SDK and, for iOS targets, macOS):
./gradlew build
```

## Setting up the database (and Keycloak)

Local dev runs a real Postgres and a real Keycloak — never a bypass login or an
in-memory stand-in, so dev exercises the same code paths as production. There are two
ways to get the Postgres side; pick whichever matches your machine.

**Option A — bundled containers**

If another project uses port 5432 or 8081, choose
[other host ports](#using-other-host-ports-ft-064).

```bash
# Start Postgres 16 and the same Keycloak version as Railway
docker compose up -d postgres keycloak

# Check they're healthy / see what they're doing
docker compose ps
docker logs -f family-tree-postgres
docker logs -f family-tree-keycloak

# Tear down (add -v to also wipe the Postgres volume for a totally clean slate)
docker compose down
docker compose down -v
```

**Option B — reuse a Postgres container another project already has running** (same
host, same port 5432 — starting `docker compose up postgres` here with the default port
would just fail to bind it). Create a dedicated role and database for this project inside it:

```bash
# Replace <container> and <admin-user>/<admin-db> with the other project's values
docker exec <container> psql -U <admin-user> -d <admin-db> -c \
  "CREATE ROLE family_tree LOGIN PASSWORD 'family_tree';"
docker exec <container> psql -U <admin-user> -d <admin-db> -c \
  "CREATE DATABASE family_tree OWNER family_tree;"

# Verify
docker exec <container> psql -U family_tree -d family_tree -c "\conninfo"
```

With a role/database both named `family_tree`, the server's defaults (below) work with
no environment variables set, as long as the shared instance is reachable on
`localhost:5432`. If it's on a different host/port, set `DB_URL` accordingly.

Either way, Keycloak still needs to come from somewhere — either `docker compose up -d
keycloak` here, or another running instance with its own realm, in which case point
`OIDC_ISSUER`/`OIDC_JWKS_URI` (below) at it instead of the one seeded in this repo.

There is no separate "run migrations" command — the server runs every pending Flyway
migration from [`server/src/main/resources/db/migration`](./server/src/main/resources/db/migration)
automatically on startup (`DatabaseConfig.migrate(...)` in `Application.kt`), against
whatever Postgres `DB_URL`/`DB_USER`/`DB_PASSWORD` point at (see below). It's safe to
restart the server repeatedly — already-applied migrations are a no-op. **Never edit an
applied migration file** — add a new `V<n>__description.sql` instead.

`V17__per_parent_relationships.sql` (FT-112) **deletes every existing child link** (who is
whose child), with the change proposals and retry records of child-link writes, because the
data so far is test data and the family-level relationship can't be split per parent. People
and families stay; re-link the children in the app after upgrading.

Keycloak comes up with a seeded `family-tree` realm
([`ops/keycloak/realm-export.json`](./ops/keycloak/realm-export.json)):

- Admin console: http://localhost:8081 (`admin` / `admin`)
- A public client `family-tree-web` for the browser and desktop apps, a public client
  `family-tree-android` for the Android app (FT-020: PKCE S256, redirect URI
  `com.moxietech.familytree:/oauth/callback`, the same audience mapper), and a
  bearer-only resource-server client `family-tree-server` that stands for the API
- An audience mapper on `family-tree-web` (`family-tree-api-audience`) that adds
  `family-tree-server` to the `aud` of its access tokens (not its ID tokens)
- A seeded dev user: `dev@example.com` / `devpassword`

The server accepts only access tokens whose `aud` contains `OIDC_AUDIENCE` (default
`family-tree-server`), signed by a key from `OIDC_JWKS_URI`, issued by `OIDC_ISSUER`,
and not expired. ID tokens, refresh tokens, tokens without the API audience and tokens
without an expiry get `401`.

### Branded Keycloak pages (FT-123)

The `family-tree` login theme in [`ops/keycloak/themes/family-tree`](ops/keycloak/themes/family-tree)
uses the app's green-and-cream palette, a family-tree mark and English/Spanish copy.
It inherits `keycloak.v2` forms and scripts. Android's Custom Tab, the iOS sign-in
sheet and web sign-in all use the same realm theme; no app rebuild is needed. Browser
controls remain visible on mobile. This changes the hosted pages, not the native
welcome screen, admin console or account console.

For a **fresh local realm**, Docker Compose mounts the theme read-only and the realm
import selects it, enables English and Spanish, and defaults to English. The language
picker can switch languages; Keycloak also accepts the OIDC `ui_locales` hint.

For an **existing realm**, `--import-realm` does not update its settings:

1. Install the theme directory at `/opt/keycloak/themes/family-tree` in the Keycloak
   deployment. In Docker, add the same read-only volume as `docker-compose.yml`, or
   package the directory in your Keycloak image. Keep the existing deployment's
   database and configuration. Do not recreate a container with an embedded database
   just to install the theme. If you use another project's Keycloak, update its
   deployment rather than starting this project's service on the same port.
2. In the admin console, select the `family-tree` realm → Realm settings → Themes →
   Login theme → `family-tree`, then save. Leave the other theme selections alone.
3. In Realm settings → Localization, enable internationalization, add `en` and `es`
   as supported locales, and select `en` as the default. Set the realm display name
   to `Family Tree` under General if desired.
4. Open a fresh sign-in from the app. Check English, Spanish, password visibility,
   invalid-password feedback and a successful sign-in on desktop and a phone. Existing
   sessions may skip the login page; sign out to see it.

Edit `login/resources/css/family-tree.css` for colors/layout, the two
`login/messages/messages_*.properties` files for copy, and `login/resources/img` for
the mark/favicon. Assets are local; the theme loads no external fonts or trackers.
Recovery, registration and MFA pages inherit Keycloak's behavior and appear only
when enabled in that realm; this change does not enable those features or configure
email delivery. To roll back, select the previous login theme in Realm settings.

Compose uses Keycloak 26.7.1 (`keycloak.v2`, PatternFly 5), matching the
[Railway base image](ops/railway/auth.Dockerfile). Update both image tags together
and check the theme and enabled sign-in flows on upgrade. Compose can recreate
Keycloak when the image changes. Export any local users or realm changes you need
to keep before running `docker compose up`. The bundled container has no data volume.

During local theme development only, add
`--spi-theme-static-max-age=-1 --spi-theme-cache-themes=false
--spi-theme-cache-templates=false` to `start-dev` and reload the page after edits;
keep production caching enabled. See [Keycloak's theme guide](https://www.keycloak.org/ui-customization/themes).

The theme deliberately stays light even when the OS prefers dark. Its status colors,
alert text/backgrounds, borders, focus and disabled states are pinned as well; setting
CSS `color-scheme` alone does not stop Keycloak's inherited dark-mode script.
The templates and authentication scripts remain inherited.

Scope, platform behavior and acceptance evidence are recorded in
[FT-123](docs/delivery-log.md#ft-123--brand-the-hosted-keycloak-sign-in-pages).
Existing-realm deployment is tracked separately in
[FT-124](docs/delivery-log.md#ft-124--roll-out-the-login-theme-to-an-existing-keycloak-realm),
with device walkthroughs in [FT-125 (Android)](docs/delivery-log.md#ft-125--validate-themed-sign-in-on-android)
and [FT-126 (iOS)](docs/delivery-log.md#ft-126--validate-themed-sign-in-on-ios).
Those follow-ups are drafts for review. The theme has been tested in disposable
Keycloak instances and a browser phone viewport, not in an Android Custom Tab or an
iOS authentication sheet. No existing realm has been updated by this PR.

### Updating an existing local realm (FT-067)

`--import-realm` skips a realm that already exists, so a Keycloak started before
FT-067 doesn't have the audience mapper, and the API rejects its tokens with `401`.
Either recreate the container, or add the mapper in place.

- **Recreate** (the bundled `family-tree-keycloak` container keeps its data inside the
  container, so this drops any users or changes made in the admin console):

  ```bash
  docker compose up -d --force-recreate keycloak
  ```

- **Add the mapper in place** with the admin CLI inside the Keycloak container
  (replace `family-tree-keycloak` if your container has another name; in Git Bash on
  Windows, run `export MSYS_NO_PATHCONV=1` first so `/opt/...` isn't rewritten):

  ```bash
  KC=family-tree-keycloak
  docker exec $KC /opt/keycloak/bin/kcadm.sh config credentials \
    --server http://localhost:8080 --realm master --user admin --password admin
  WEB_ID=$(docker exec $KC /opt/keycloak/bin/kcadm.sh get clients -r family-tree \
    -q clientId=family-tree-web --fields id --format csv --noquotes)
  docker exec $KC /opt/keycloak/bin/kcadm.sh create clients/$WEB_ID/protocol-mappers/models \
    -r family-tree -s name=family-tree-api-audience -s protocol=openid-connect \
    -s protocolMapper=oidc-audience-mapper \
    -s 'config."included.client.audience"=family-tree-server' \
    -s 'config."access.token.claim"=true' -s 'config."id.token.claim"=false' \
    -s 'config."introspection.token.claim"=true'
  ```

  In the admin console the same change is: realm `family-tree` → Clients →
  `family-tree-web` → Client scopes → `family-tree-web-dedicated` → Add mapper → By
  configuration → Audience; name `family-tree-api-audience`, included client audience
  `family-tree-server`, "Add to access token" on, "Add to ID token" off.

Sign in again afterwards (tokens issued before the change don't carry the audience) and
check the new access token's `aud` includes `family-tree-server`.

Other Keycloak installations need the same mapper on whichever client the apps sign in
with; if the API's client ID there isn't `family-tree-server`, set `OIDC_AUDIENCE` to it.

### Accounts and identities (FT-003)

The server finds the caller's account by the access token's verified issuer (`iss`)
and subject (`sub`); Keycloak's subject is the user's ID. The first request from a
new identity creates its account. The `name` and `email` claims are stored as profile data and
refreshed from later tokens (FT-161): only one issued after the stored details were
changes them, so a session with an older token never brings former details back. The
address is not unique and never selects or links an account, so a new identity using an old or current address gets a new,
empty account. Changing `OIDC_ISSUER` (for example a new realm URL) means every user
is a new identity, so treat it as a migration.

### Resolving legacy accounts

Accounts created before migration `V3__account_oidc_identity.sql` were keyed by email.
V3 keeps their IDs, trees, memberships, people and audit entries, but leaves them
**unbound**: no token reaches them, and signing in with the same email creates a
separate, empty account. An operator binds each one from an authoritative mapping.

1. **List them.** Connect with `psql` as the schema owner (the role Flyway migrates
   with, `family_tree` locally) and run:

   ```sql
   select * from unbound_legacy_account order by created_at;
   ```

   Each row shows the account ID, its legacy email and display name, and how many
   trees it owns, memberships it has, people it created and audit entries it wrote.
   Rows with no trees and no memberships can stay unbound.

2. **Build the mapping.** For each account to restore, find the provider user who
   held it and take that user's ID (Keycloak admin console → realm → Users → user →
   ID, or `kcadm.sh get users -r family-tree -q username=...`). The issuer is the
   exact `OIDC_ISSUER` value. **A matching email alone is not evidence**: the
   address may have been reassigned. Confirm the link with the account holder
   through a channel you already trust (for example the tree owner vouching for a
   relative, or the person confirming the trees they own), and record where the
   confirmation came from.

3. **Apply it in one transaction**, one call per account:

   ```sql
   begin;
   select resolve_legacy_account(
       '<account id>'::uuid,
       'http://localhost:8081/realms/family-tree',   -- OIDC_ISSUER
       '<keycloak user id>',                         -- sub
       'Confirmed by <who>, <how>, <date>; ticket <id>'
   );
   -- ...more calls...
   commit;
   ```

   Any failed call aborts the transaction and nothing is bound. The function
   refuses, without changes, when the account doesn't exist, is already bound to a
   different identity, or the identity already belongs to another account. Calling
   it again with the same account and identity is a no-op, so a mapping script can be
   re-run. Each binding is recorded in `account_identity_resolution` (identity,
   evidence, database user, time). A binding can't be changed afterwards; a trigger
   rejects direct updates to `oidc_issuer`/`oidc_subject`.

4. **If the person already signed in after the upgrade**, step 3 fails because their
   identity already has a new account. If that account is empty (owns no tree, has no
   membership, created no person, wrote no audit entry), add
   `p_replace_unused_account => true` as a fifth argument. The function deletes the
   empty account and binds the legacy one in the same transaction, recording the
   deleted ID as `replaced_account_id`. If the new account isn't empty, it still
   fails. Decide case by case which data to keep; the function never merges
   accounts.

5. **Check** that the account no longer appears in `unbound_legacy_account`, and
   that the person sees their trees after signing in again.

The server never calls `resolve_legacy_account`. Execute rights are revoked from
`public`, so only the schema owner, or a role it grants execute to, can run it.

Server configuration is all environment variables, defaulting to the values above —
nothing to set for local dev, only for pointing at something else:

| Variable | Default |
| --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/family_tree` |
| `DB_USER` | `family_tree` |
| `DB_PASSWORD` | `family_tree` |
| `OIDC_ISSUER` | `http://localhost:8081/realms/family-tree` |
| `OIDC_JWKS_URI` | `${OIDC_ISSUER}/protocol/openid-connect/certs` |
| `OIDC_AUDIENCE` | `family-tree-server` (the value an access token's `aud` must contain) |
| `MEDIA_S3_ENDPOINT` | `http://127.0.0.1:8333` (the local `s3` service). Set it to an empty value for Amazon S3 |
| `MEDIA_S3_PUBLIC_ENDPOINT` | `MEDIA_S3_ENDPOINT` (the host presigned URLs name; the browser must reach it) |
| `MEDIA_S3_BUCKET` / `MEDIA_S3_REGION` | `family-tree-media` / `us-east-1` |
| `MEDIA_S3_PATH_STYLE` | `true` when an endpoint is set, otherwise `false` |
| `MEDIA_S3_CREATE_BUCKET` | `false`. Local only: at startup, create the bucket and put `MEDIA_S3_CORS_ORIGINS` as its CORS rules. Requires an explicit `MEDIA_S3_ENDPOINT` |
| `MEDIA_S3_CORS_ORIGINS` | none (comma-separated browser origins, e.g. `http://localhost:3000`; `*` is refused) |
| `MEDIA_MAX_CONCURRENT_VERIFICATIONS` | `2` (finalizations holding image buffers at once: upload read, verification and cleaned write) |
| `AWS_ACCESS_KEY_ID` / `AWS_SECRET_ACCESS_KEY` | none. With an endpoint (the local store) only these two, from the environment or `.env` (`:server:run` reads them there), never a `~/.aws` profile. For Amazon S3 the AWS SDK's default credential chain, which ends with the task role |

### Using other host ports (FT-064)

Set the host ports below to run the bundled containers alongside another project.
Use your shell or a git-ignored `.env` file next to `docker-compose.yml`. Shell
settings take precedence. An unset or empty variable uses the default.

| Variable | Default host port | Container port |
| --- | --- | --- |
| `FAMILY_TREE_POSTGRES_PORT` | `5432` | `5432` |
| `FAMILY_TREE_KEYCLOAK_PORT` | `8081` | `8080` |

This PowerShell example publishes PostgreSQL on 15432 and Keycloak on 18081.

```powershell
$env:FAMILY_TREE_POSTGRES_PORT = "15432"
$env:FAMILY_TREE_KEYCLOAK_PORT = "18081"
docker compose config postgres keycloak
docker compose up -d postgres keycloak

$env:DB_URL = "jdbc:postgresql://localhost:15432/family_tree"
$env:OIDC_ISSUER = "http://localhost:18081/realms/family-tree"
Remove-Item Env:OIDC_JWKS_URI -ErrorAction SilentlyContinue
.\gradlew.bat :server:run
```

Set the web client's `issuer` in its local [runtime config](#running-the-web-client) to
`http://localhost:18081/realms/family-tree`. Start the web app in a second terminal
with `.\gradlew.bat :app:webApp:wasmJsBrowserDevelopmentRun`. Use the exact same
`localhost` issuer URL for the browser, API and token requests. The JWKS URL defaults
to the configured issuer when `OIDC_JWKS_URI` is unset.

The issuer is part of each account's identity. A different Keycloak port gives
tokens a different issuer. Use a fresh development database when moving an
existing stack to a different issuer. See
[Accounts and identities](#accounts-and-identities-ft-003) for existing data.

## Photo storage

FT-008 photo uploads never pass through the API. The owner's browser asks the API for a
presigned `PUT`, sends the file straight to the object store, then asks the API to
finalize it. The server reads the upload, checks it is exactly the declared size and a
complete JPEG or PNG (every pixel decoded), removes location and other hidden metadata
(Exif and GPS, XMP, IPTC, comments, JFIF/JFXX thumbnails, PNG text chunks; the Exif
orientation is kept), stores the cleaned file under a server-generated key and only then
marks it readable. Readers get a 5-minute presigned `GET`, only for images whose person
or citation they may see. Unverified uploads (`uploads/…`) are never presigned for
reading.

**Locally** the `s3` service in `docker-compose.yml` (SeaweedFS `weed mini`,
`ghcr.io/chrislusf/seaweedfs:4.54`, on `127.0.0.1:8333`) stands in for S3. It checks
signatures and keeps the bucket private. It is **opt-in** through the `media` Compose
profile, so `docker compose up -d` still starts only Postgres and Keycloak. Choose any
local-only credentials and put them in a git-ignored `.env` file next to
`docker-compose.yml`. Docker Compose reads it for the store, and `:server:run` hands the
same file to the server, which reads the two values (and `MEDIA_S3_BUCKET`) with
Compose's rules (comments after a value, quotes, `export`), so the server signs with the
store's own key whichever shell or IDE starts either of them. A variable set in the
environment takes precedence over `.env` for both. Write values plainly or in single
quotes: a value with a backslash, or a `$` outside single quotes, is one Compose rewrites,
so the server ignores it and its startup warning says which. Without both of them SeaweedFS would accept
unsigned requests, so the service's entry point refuses to start and exits with
`family-tree-s3: set AWS_ACCESS_KEY_ID and AWS_SECRET_ACCESS_KEY …` (see
`docker compose logs s3`). The check runs inside the container, so the missing
variables never stop the other services.

```dotenv
# .env (git-ignored): local-only values, never real AWS keys
AWS_ACCESS_KEY_ID=local-dev-only
AWS_SECRET_ACCESS_KEY=<any random string>
```

```powershell
docker compose --profile media up -d s3   # creates the private bucket family-tree-media
$env:MEDIA_S3_CREATE_BUCKET = "true"
$env:MEDIA_S3_CORS_ORIGINS = "http://localhost:3000"
.\gradlew.bat :server:run                 # puts the bucket's CORS rules, then serves
```

The store keeps the bucket's CORS rules, so later runs need only `.\gradlew.bat
:server:run` (set the two variables again to change the origins).

**When photos fail (FT-146).** With an endpoint the server signs only with
`AWS_ACCESS_KEY_ID` / `AWS_SECRET_ACCESS_KEY` from its environment or `.env`, never with
a `~/.aws` profile. Before FT-146, a server started from a shell without the store's key
pair signed with a profile's key (another account's): the store refused every upload and
image with `403`, and pages said "The photo couldn't be loaded". At startup the server
now checks the store and logs one `PhotoStorage` warning when it has no key pair, the
store refuses it, the bucket is missing or the store isn't running, saying what to do; it
keeps serving everything else. With `MEDIA_S3_CREATE_BUCKET=true` the bucket and CORS
bootstrap runs only when the store accepts the server.

After changing the credentials in `.env`, recreate the store with
`docker compose --profile media up -d --force-recreate s3` and restart the server. `MEDIA_S3_CREATE_BUCKET=true`
only works with an explicit `MEDIA_S3_ENDPOINT` (the default is the local store): with
the endpoint empty (Amazon S3) the server refuses to start rather than create buckets
or replace CORS rules in AWS.

**Checking the guard.** With the credentials unset in a fresh shell and no `.env`, `docker compose
--profile media up -d s3` must leave the container exited with the message above, and
`curl -X PUT --data x http://127.0.0.1:8333/family-tree-media/probe` must fail to
connect. With them set, the same unsigned `PUT` must get `403`.

**Browser CORS.** The browser `PUT`s and `GET`s across origins (page on
`http://localhost:3000`, store on `http://127.0.0.1:8333`), so the bucket needs CORS
rules. The server bootstraps them through the S3 API (`PutBucketCors`) when
`MEDIA_S3_CREATE_BUCKET=true`: origins from `MEDIA_S3_CORS_ORIGINS`, methods `PUT` and
`GET`, header `content-type`, `ETag` exposed, 600 s max age. The API itself still has no
CORS. If the page shows "The photo couldn't be sent to photo storage", check the
server's startup log for a `PhotoStorage` warning first, then the browser console for a
CORS error. The same goes for "The photo couldn't be loaded" on the page of a person who
has a photo: the store isn't running (it is opt-in, `--profile media`), the server's key
pair isn't the store's (the warning says so), or its CORS rules don't name the page's
origin (open the app on exactly that origin, `http://localhost:3000`, not
`http://127.0.0.1:3000`). Before FT-134 that
failure escaped as an uncaught "Failed to fetch" error with a stack trace, every time,
for exactly the people with a photo.

**Railway** uses a [private S3-compatible bucket](.railway/README.md#4-variables-and-storage).
**For Amazon S3**, use a private S3 bucket with Block Public
Access, default encryption, the same CORS rules for the production origin, and a
lifecycle rule expiring `uploads/` after one day (it removes uploads that were never
finalized or whose cleanup failed). The task role needs `s3:PutObject`,
`s3:GetObject` and `s3:DeleteObject` on the bucket's objects. Set `MEDIA_S3_ENDPOINT`
empty, `MEDIA_S3_BUCKET` and `MEDIA_S3_REGION`; never set `MEDIA_S3_CREATE_BUCKET`.

## Invitations

Invitations, member linking, grant management, and change proposals are **off by default**.
Set `INVITATIONS_ENABLED=true` to enable the verified sharing workflow together.
While off, the invitation, member, and grant routes aren't
installed: every caller, signed in or not, gets the plain `404` of an unknown route, and
nothing is read or written. The settings are:

| Variable | Default | Meaning |
| --- | --- | --- |
| `INVITATIONS_ENABLED` | `false` | `true` turns the routes on (the server logs a warning). Anything but `true`/`false` stops the server. |
| `INVITATION_DEFAULT_TTL_HOURS` | `168` | Lifetime when a request names none. |
| `INVITATION_MAX_TTL_HOURS` | `720` | Longest lifetime a request may ask for. |
| `INVITATION_MAIL_TRANSPORT` | `none` | `none`: email invitations are refused (`400`); share the link. `capture`: each email is written as `{invitationId}.eml` to `INVITATION_MAIL_CAPTURE_DIR`. There is no SMTP or SES transport; nothing leaves the machine. |
| `INVITATION_MAIL_CAPTURE_DIR` | — | Required with `capture`. The files hold live tokens: keep the directory private and outside the repo. |
| `INVITATION_ACCEPT_URL` | — | The web client's address, e.g. `http://localhost:3000/`; required with a transport. Links are `{url}#/trees/{treeId}/join?token=…` (tree and token in the fragment, which browsers don't send to servers), returned as `link` on create and mailed. Without it, share the tree ID and token yourself. |
| `INVITATION_MAIL_FROM` | `invitations@family-tree.invalid` | `From:` of captured mail. |

```powershell
$env:INVITATIONS_ENABLED = "true"
$env:INVITATION_MAIL_TRANSPORT = "capture"
$env:INVITATION_MAIL_CAPTURE_DIR = "$env:TEMP\family-tree-mail"
$env:INVITATION_ACCEPT_URL = "http://localhost:3000/"
.\gradlew.bat :server:run
```

Managing access requires the tree's active owner or a whole-tree admin. Member
linking requires the active owner.

- `POST /api/v1/trees/{treeId}/invitations` with `{personId?, email?, grants: [{role, anchorPersonId, direction, depth?, includePartners}], expiresInHours?, locale?}` →
  `201 {invitation, token, delivery, link}`. The token is shown once; only its SHA-256 digest is stored.
  A person already linked to a member or promised to another pending invitation (expired
  ones included) is a `409`.
- `GET /api/v1/trees/{treeId}/invitations` — pending invitations (`expired: true`
  once past their time), never tokens.
- `DELETE /api/v1/trees/{treeId}/invitations/{id}?version=N` — revoke, expired
  ones included; this releases the person and anchors it holds, so the owner can replace it.
- `POST /api/v1/trees/{treeId}/invitations/redeem` with `{"token": "…"}` (any signed-in
  account) — accept a link invitation: the caller's account (by token issuer and subject,
  never by email) becomes an active member linked to the invitation's person, with the
  proposed grants. The token works once and only in its own tree; anything else is the
  same `404`. An email-addressed invitation also needs the caller's access token to carry
  that address as `email` with `email_verified: true` (compared trimmed and
  with ASCII case folded); otherwise a generic `409`, and the invitation stays open for the
  right account.
- `GET /api/v1/trees/{treeId}/members` and `PUT /api/v1/trees/{treeId}/members/{accountId}/person`
  with `{personId|null, version}` — list members and link or unlink their person.
- `GET` and `POST /api/v1/trees/{treeId}/grants` list and create grants. Create takes
  `{accountId, role, anchorPersonId, direction, depth?, includePartners}`. Use `PUT`
  on `{grantId}` with the replacement definition and current `version`, or `DELETE`
  on `{grantId}?version=N`. An `ADMIN` grant requires `WHOLE_TREE`.

**Accepting in the browser.** Open the link (from the create response's `link` or the
captured `.eml`) in the web client with a second, disposable Keycloak user. For an
email invitation, give that user the invited address and tick "Email verified" in
Keycloak; Keycloak's default `email` scope puts `email_verified` in access tokens. The page
signs in if needed, then shows "Accept invitation"; accepting opens the tree. The owner
has no web UI for creating invitations yet: create them with `curl` and the owner's
access token as in "Running a local copy end to end".

## Change proposals

Change proposals (FT-014) are the second half of sharing and have no setting of their
own: `INVITATIONS_ENABLED=true` (above) turns on invitations and proposals together.
With it off (the default), production keeps FT-012's `403` for edits outside a member's
branches and the routes below don't exist. With it on, a contributor's person, union,
child-link, event or citation write outside their live reach is queued (`202 Accepted`
with the proposal) instead of refused.

- `GET /api/v1/trees/{treeId}/capabilities`: what the caller may do in the tree
  (`canEdit`, `canWriteTreeWide`, `canReview`, `proposals`), for showing controls.
- `GET /api/v1/trees/{treeId}/proposals` and `GET …/proposals/{proposalId}`: the
  proposals the caller made or may review. A reviewer is the tree owner, or a branch
  owner whose BRANCH_OWNER grants cover every person the change affects. Stored values
  appear only for people the caller can see.
- `POST …/proposals/{proposalId}/approve` with `{version, fields?}` (`fields` are
  `ProposalField` names such as `GIVEN_NAMES` or `UNION_DATES`; omitted means all):
  applies the approved fields through the same write, as the reviewer. A target changed
  since the proposal is a `409` and the proposal stays pending. Only the tree owner can
  approve a change that would let its author edit or see more.
- `POST …/proposals/{proposalId}/reject` with `{version}` (reviewers) and
  `POST …/proposals/{proposalId}/withdraw` with `{version}` (the proposer).

In the web client, contributors get Add person and the relationship editor (*Connect to…*,
*Add partner / parent / child / sibling*) on the tree screen. A queued relationship closes
the editor with "Submitted for approval" and isn't drawn. "Change proposals" in the
toolbar (or the notice) opens the review panel.

## Running a local copy end to end

```bash
# 1. Bring up Postgres + Keycloak
docker compose up -d postgres keycloak

# 2. Start the server (migrates the DB on boot, then listens on :8080)
./gradlew :server:run

# 3. In another shell, get a real access token for the seeded dev user
TOKEN=$(curl -s http://localhost:8081/realms/family-tree/protocol/openid-connect/token \
  -d "grant_type=password" -d "client_id=family-tree-web" \
  -d "username=dev@example.com" -d "password=devpassword" \
  | sed -n 's/.*"access_token":"\([^"]*\)".*/\1/p')

# 4. Call the API
curl http://localhost:8080/api/v1/me -H "Authorization: Bearer $TOKEN"
curl -X POST http://localhost:8080/api/v1/trees -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" -d '{"name":"My Family"}'
```

See [docs/delivery-log.md](docs/delivery-log.md) for the full route list.

## Running the clients

- **Server:** `./gradlew :server:run` (see above — needs Postgres + Keycloak running first)
- **Desktop app:**
    - Hot reload: `./gradlew :app:desktopApp:hotRun --auto`
    - Standard run: `./gradlew :app:desktopApp:run`
- **Web app:** see [Running the web client](#running-the-web-client) (needs the server
  and Keycloak running)
    - Wasm target (faster, modern browsers): `./gradlew :app:webApp:wasmJsBrowserDevelopmentRun`
    - JS target (slower, supports older browsers): `./gradlew :app:webApp:jsBrowserDevelopmentRun`
- **Android app:** see [Running the Android app](#running-the-android-app) (needs the server
  and Keycloak running, and the `family-tree-android` client in the realm)
- **iOS app:** see [Running the iOS app](#running-the-ios-app) (a Mac with Xcode, the server
  and Keycloak running, and the `family-tree-ios` client in the realm)

Or use the run configurations in your IDE's toolbar instead of the CLI for any of these.

## Running the web client

The web client (FT-005) is Compose for Web on both web targets. Shared state, API client,
sign-in and tree layout live in `app/shared`; `app/webApp` only mounts
`FamilyTreeWebApp()`.

```bash
# 1. Keycloak with the repo realm (or your own; see "Setting up the database")
docker compose up -d keycloak

# 2. The API on :8080
./gradlew :server:run

# 3. The web client on http://localhost:3000 (pick one target)
./gradlew :app:webApp:wasmJsBrowserDevelopmentRun
./gradlew :app:webApp:jsBrowserDevelopmentRun
```

Open http://localhost:3000 and sign in as `dev@example.com` / `devpassword`.

**Dev server and API routing.** [`app/webApp/webpack.config.d/devServer.js`](./app/webApp/webpack.config.d/devServer.js)
serves the app on port 3000 (Kotlin's default, 8080, is the API's) and proxies `/api`
to `http://localhost:8080`. The browser calls the API on its own origin, so the server
needs no CORS settings. On Railway, [Caddy](ops/railway/Caddyfile) serves the
static bundle and proxies `/api/*` to the private Ktor service on the same origin.

**Configuration** is read at startup from `config.json` next to `index.html`
([`app/webApp/src/webMain/resources/config.json`](./app/webApp/src/webMain/resources/config.json)),
so each deployment can supply its own file without a rebuild. Nothing in it is secret.

| Key | Default | Meaning |
| --- | --- | --- |
| `issuer` | `http://localhost:8081/realms/family-tree` | The realm URL as the browser reaches it. It must equal the API's `OIDC_ISSUER`, because Keycloak puts the URL the browser used into the token's `iss`. |
| `clientId` | `family-tree-web` | The realm's public browser client. |
| `apiBaseUrl` | `""` | Empty means the page's origin (the proxy above). |

If your Keycloak runs elsewhere (for example on another port because 8081 is taken), change
`issuer` here and `OIDC_ISSUER` for the server together (see
[Using other host ports](#using-other-host-ports-ft-064)).
Use HTTPS for the app, Keycloak and API in production. Loopback URLs can use HTTP for local development.

**Sign-in.** The client uses Keycloak's authorization code flow with PKCE (S256) and the
existing `family-tree-web` client and its API audience mapper (FT-067); the realm isn't
changed.
- Web Crypto generates `state`, `nonce` and the verifier and computes the S256 challenge.
  The client keeps the one-time request in `sessionStorage` and removes it when the
  fragment callback arrives. It checks for a single matching `state` before exchanging
  the code, removes callback parameters from the address bar and checks the returned ID
  token's issuer, audience, expiry and nonce before starting a session.
- Tokens are held in memory only; nothing is put in `localStorage` and nothing is logged.
  After a reload, a `sessionStorage` flag tells the app to ask Keycloak again with
  `prompt=none`, which signs the tab back in while the Keycloak session lasts and returns
  to the same page.
- The access token is refreshed before it expires and once after an API `401`. If the
  refresh token is rejected, or Keycloak's session has ended at reload, the app drops all
  tree data and shows "Your session has expired".
- **Sign out** clears the tab, then opens Keycloak's end-session endpoint with
  `id_token_hint`. The realm lists no post-logout redirect URI for `family-tree-web`,
  so Keycloak shows its own "logged out" page; open http://localhost:3000 again from
  there.
- Another origin needs to be added to the client's redirect URIs and web origins by a
  realm administrator. The repo realm allows `http://localhost:3000/*` and
  `http://localhost:8080/*`.

**Language.** The UI follows the browser's preferred language: Spanish for `es`,
English otherwise. To check the Spanish strings, put Spanish first in the browser's
language settings and reload.

**Manual check (FT-005 acceptance).** With a fresh tree:
1. Sign in, create a tree and add three people. Select one parent and choose *Add child*:
   pick the other parent (*Search the tree…* or *Pick on tree*), the child and the
   relationship to the family (*Biological*), then *Save*. The relationship editor's full
   scenario list (S1–S22) is in [docs/design/relationship-editing.md](docs/design/relationship-editing.md#7-walkthrough-scenarios-ft-121-release-checks);
   the Milestone A walkthrough results are in [FT-121](docs/delivery-log.md#ft-121--relationship-workflow-walkthrough-per-milestone).
2. Reload. The tab signs back in and the full tree shows the parents joined, with the
   child below.
   Drag the canvas with the mouse to move around it, and turn the wheel to zoom at the
   pointer (FT-150; Shift+wheel moves sideways). *Fit*, under the zoom buttons, shows the
   whole tree (FT-152).
   In a window 600 px or wider, the mini-map in the bottom left corner (FT-155) outlines what you see: click it to go
   there, drag it to move, or hide it. It goes away while the whole tree is visible.
   *Find person* (FT-153): type part of a name, without accents if you like, move with the
   arrow keys and press Enter; the person is selected and centered. In a branch view, someone
   who isn't in it is offered in the whole tree. Escape closes the search.
   *Account* → *Settings* (FT-158) shows your account name and email and the date format; each
   choice applies at once. Escape or the browser's back button returns to the tree as you left it.
   *Change password* there (FT-160) opens Keycloak's own form and returns to Settings; *Cancel* on it
   changes nothing. *Edit profile* (FT-161) does the same for the name and email: back in Settings
   both are the new ones, and a new address is marked as not verified. Use a disposable account
   for both, as the seeded user is used elsewhere here.
3. Select the child, choose *Center tree here* (the canvas glides until they are in the middle;
   drag away and press it again, FT-151), then *Ancestors*; select a parent and
   switch to *Descendants*. Reload in each view and confirm it comes back.
   Side views (FT-015): choose *Side*, then pick a parent in *Side of*. The canvas shows
   that parent, their ancestors, all of those ancestors' descendants and direct partners;
   the other parent appears only as a partner, without their own parents. Reload, use
   the browser's back button between two anchors, and pick another person to recentre.
   Then select a child and use *Side of {parent}* under *Family sides* for each parent:
   each opens that parent's side with the child still selected (adoptive, step and
   foster parents are labelled and listed after birth parents).
   Bloodline (FT-157): choose *Bloodline*, then a person in *Bloodline of* (or *Bloodline of
   {name}* in the panel). Only blood relatives are drawn, each child under their biological
   parents alone; a line above the tree counts the *Not specified* relationships left out.
   Calendar (FT-162): give someone a birth date with today's day and month, zoom in, drag the tree and
   select a person, then choose *Calendar*. The month opens on today with that birthday listed; try *Week*,
   *Today* and the arrows, open the person and choose *Back to calendar*. The view's own chip then
   shows the tree in the same place and zoom with the same person selected.
   Activity (FT-016): as the owner add a person and link them as a child, then choose
   *Activity*. *Revert* the child link: the child leaves the tree's union and a new entry
   says it reverted an earlier one; *Revert* that entry to link the child again. Reverting
   the person's creation while they're still linked is refused with a message; *Show older
   changes* pages back to the tree's creation. A member who isn't the owner or a
   whole-tree admin sees no *Activity* button.
4. Select a person and *Open page*; reload the page, then *Back to tree*. Without the reload,
   the tree is where you left it (FT-151).
5. Photos (FT-008, needs [Photo storage](#photo-storage)): on a person page choose
   *Add photo*, pick a JPEG or PNG, and check it appears (also after reload), then
   *Change photo* and *Remove photo*.
6. Empty and failure states: a new tree shows the empty state; stopping the server shows
   the "can't be reached" message with *Try again*.
7. Expiry: end the session in the Keycloak admin console (Users → dev user → Sessions →
   Sign out) and wait for the next refresh (up to 15 minutes), or reload. The app returns
   to sign-in with the expired message and shows no tree data.

## Running the Android app

The Android app (FT-020) is the same client as the web: sign-in, trees, the tree views,
the person page, proposals and activity, with phone layouts below 600 dp wide (tablets
keep the desktop layout). It signs in with a Chrome Custom Tab against the public
`family-tree-android` Keycloak client and keeps the refresh token encrypted with an
Android Keystore key, so it stays signed in across restarts until the Keycloak session
ends; *Sign out* forgets it.

```bash
# 1. Keycloak with the repo realm (a realm imported before FT-020 needs the
#    family-tree-android client added: see below)
# 2. The API on :8080, with the photo store if you want photos (see "Photo storage":
#    the s3 service and its variables, in the same shell as the server)
./gradlew :server:run

# 3. An emulator or device (API 24+), with the host's ports forwarded, so the app reaches
#    Keycloak, the API and the photo store as localhost and the token issuer matches
#    OIDC_ISSUER (forward again after every emulator restart)
adb reverse tcp:8081 tcp:8081
adb reverse tcp:8080 tcp:8080
adb reverse tcp:8333 tcp:8333

# 4. Build and install the debug app
./gradlew :app:androidApp:installDebug
```

The defaults are the local stack: issuer `http://localhost:8081/realms/family-tree`,
client `family-tree-android`, API `http://localhost:8080`. Override them with Gradle
properties (`familyTree.android.issuer`, `familyTree.android.clientId`,
`familyTree.android.apiBaseUrl`, e.g. in `~/.gradle/gradle.properties`, or with `-P` on
the command line), for example when this stack's Keycloak or API use other host ports
(see "Using other host ports"). Plain HTTP is allowed only to `localhost`, `127.0.0.1` and
`10.0.2.2`, in debug builds; a release build needs HTTPS values, or it shows its
configuration error.

**Adding the client to an existing realm.** Re-import `ops/keycloak/realm-export.json`,
or in the admin console create the client `family-tree-android` in the `family-tree`
realm: public (client authentication off), standard flow only, valid redirect and
post-logout redirect URI `com.moxietech.familytree:/oauth/callback`, PKCE method `S256`.
Then add its audience mapper (*Client scopes* → `family-tree-android-dedicated` →
*Configure a new mapper* → *Audience*): included client audience `family-tree-server`
(or your `OIDC_AUDIENCE`), added to the access token. Without it the sign-in succeeds but
the API rejects every token (`401`), and the app returns to the sign-in screen with "Your
session has expired".

The photo store's presigned links name `127.0.0.1:8333`, so photos need that port
forwarded too; without the store or the forward, uploads fail and photos don't show.
On an emulator, drag an image onto its window to put it in Downloads, where the photo
picker finds it.

Manual check:

1. Launch the app: the sign-in screen. *Sign in* opens Keycloak in a browser tab; sign in
   as `dev@example.com` and the app opens on your trees. Closing the tab instead returns
   to the sign-in screen.
2. Open a tree: the canvas fills the screen; scroll with one finger, pinch to zoom, and
   press *Fit* to see the whole tree.
   Tap a person: their summary opens in a bottom sheet (*Open page*, *Center tree here*,
   *Side of …*); swipe it down or press Back to close it.
   Swipe the row of views sideways to *Calendar* (FT-162). It also opens in airplane mode, under the
   offline notice, once the tree has been viewed.
3. Back walks the screens you visited (person page, tree, tree list), closing an open
   pane (proposals, activity, merge) first, and leaves the app from the tree list.
4. Stop the app (swipe it away) and start it again: it opens signed in. Turn on airplane
   mode and start it: it stays signed in and shows the "can't be reached" message with
   *Try again*.
   In *Settings*, *Change password* (FT-160) opens Keycloak in the browser tab. Finishing, *Cancel* and
   closing the tab all return to Settings, still signed in; only finishing says the password changed.
   *Edit profile* (FT-161) works the same way and then shows the new name and email.
5. On a person page, *Add photo* opens the system photo picker; a JPEG or PNG within
   20 MiB is uploaded. *Take photo* (FT-023) opens the system camera app (no permission
   prompt: the app has no camera permission); the shot is shrunk to at most 2048 px and
   uploaded the same way, and nothing is saved to the gallery. The emulator's back camera
   is a virtual room (`hw.camera.back=virtualscene`); move around in it with the mouse and
   WASD while holding Alt.
6. *Sign out* forgets the session (a restart shows the sign-in screen) and ends the
   Keycloak session in a browser tab.

Invitation links still open in the browser and are accepted on the web; the tree then
appears in the app's tree list (decisions table, "Android client (FT-020)").

**Offline (FT-022, Android and iOS).** Everything you've viewed while online stays readable
without a connection: the tree list, opened trees and their views, person pages (timeline,
sources, citations) and profile photos (up to 50 MB). The app always asks the server first.
When the server can't be reached, it shows the saved copy with a banner, "Offline: showing
what was saved on …", and *Try again*. Edits need the connection. The saved data belongs to
the signed-in account: it is deleted on sign-out, when the session ends or another account
signs in, and for a tree you can no longer open. To try it on the emulator, open a tree, then
`adb reverse --remove tcp:8080` (the server is now unreachable) and restart the app. Restore
the forward and press *Try again*.

## Running the iOS app

The iOS app (FT-021) is the same client again, with the Android app's phone layouts. It
signs in through an `ASWebAuthenticationSession` sheet against the public
`family-tree-ios` Keycloak client and keeps the refresh token in the Keychain (this device
only), so it stays signed in across restarts until the Keycloak session ends. It needs a
Mac with Xcode; it was written on Windows and **hasn't been built or run yet** (no macOS
CI job for now), so expect to fix small compile issues the first time.

```bash
# 1. Keycloak with the repo realm. A realm imported before FT-021 needs the
#    family-tree-ios client: re-import, or create it like family-tree-android (see
#    "Adding the client to an existing realm" above) with client ID family-tree-ios,
#    including the family-tree-server audience mapper.
# 2. The API on :8080, with the photo store for photos (see "Photo storage")
./gradlew :server:run

# 3. Open app/iosApp in Xcode, pick an iPhone simulator and Run. The build phase runs
#    ./gradlew :app:shared:embedAndSignAppleFrameworkForXcode.
open app/iosApp/iosApp.xcodeproj
```

The simulator shares the Mac's network, so the defaults (issuer
`http://localhost:8081/realms/family-tree`, API `http://localhost:8080`, photo store
`127.0.0.1:8333`) work without forwarding. Change them in
`app/iosApp/Configuration/Config.local.xcconfig` (git-ignored), for example
`FT_API_BASE_URL = https:/$()/api.example.com` (`//` starts a comment in an xcconfig).
A physical device needs HTTPS addresses it can reach and your `TEAM_ID` in
`Config.xcconfig`. Plain HTTP is accepted only to loopback (the app's own check), and App
Transport Security allows only local networking.

Manual check (the Android steps, adapted):

1. Launch: the sign-in screen. *Sign in* asks to use Keycloak to sign in, then opens it in a
   sheet; sign in as `dev@example.com` / `devpassword` and the app opens on your trees.
   *Cancel* in the sheet returns to the sign-in screen.
2. Open a tree: scroll with one finger, pinch to zoom (Option-drag in the simulator). Tap a
   person: the bottom sheet; swipe it down to close it. The toolbar row scrolls sideways
   to *Add person* and *Connect to…*. The views' row ends with *Calendar* (FT-162), whose week starts on the
   day chosen in the device's *Language & Region* settings.
3. Swipe from the left edge: closes an open pane or the bottom sheet first, then goes back
   a screen (person page, tree, tree list). *My trees* and *Back to tree* do the same.
4. Quit the app (swipe it away) and start it again: it opens signed in. With the Mac's
   network off it stays signed in and shows the "can't be reached" message.
   In *Settings*, *Change password* (FT-160) opens Keycloak in the sheet. Finishing, *Cancel* and
   closing the sheet all return to Settings, still signed in; only finishing says the password changed.
   *Edit profile* (FT-161) works the same way and then shows the new name and email.
5. On a person page, *Add photo* opens the photo picker; a JPEG or PNG within 20 MiB is
   uploaded as it is, an iPhone (HEIC) photo as JPEG. Drag an image onto the simulator
   to add it to Photos. *Take photo* (FT-023) appears only on a device with a camera (the
   simulator has none): the first time it asks for camera access, then the shot is shrunk
   to at most 2048 px, sent as JPEG and not saved to Photos.
6. *Sign out* forgets the session and ends the Keycloak session in the sheet; a restart
   shows the sign-in screen. Deleting and reinstalling the app also starts signed out.

## Running tests

```bash
./gradlew :core:jvmTest                        # :core domain/validation/format logic
./gradlew :server:test                          # server routing tests + Testcontainers Postgres integration test
./gradlew :app:shared:jvmTest                   # shared client logic on the JVM: sign-in, API client, routes, layout, controller, rendered canvas (Compose UI test)
./gradlew :app:shared:wasmJsTest                # the same common tests on Wasm
./gradlew :app:shared:jsTest                     # the same common tests on JS
./gradlew :app:shared:testAndroidHostTest       # Android shared code
./gradlew :app:shared:iosSimulatorArm64Test     # iOS shared code (macOS only)

./gradlew check                                 # everything above, the intended full gate (slow; prefer the targeted commands while iterating)
```

`:server:test` needs a running Docker engine. Testcontainers starts a disposable
`postgres:16` container and applies the Flyway migrations. A Docker discovery
failure fails the test. The graph integration test was verified on Windows with
Docker Desktop (Engine 29.7.2) and Testcontainers 1.21.4. The Postgres-backed suites
are `GraphIntegrationTest`, `TenantIsolationTest` (cross-tree access, FT-065),
`MembershipAccessTest` (active membership and owner-only writes, FT-068),
`LivingPrivacyTest` (living-person privacy across responses, FT-066),
`PlaceAuditTest` (place creation and its audit entry commit or roll back together, FT-069),
`OidcAccessTokenTest` (token audience, type and expiry through the production
verifier with a test JWKS, FT-067), `AccountIdentityTest` (accounts keyed by issuer and
subject: parallel first logins, email changes and reused emails, FT-003),
`LegacyAccountBackfillTest` (V3 on pre-FT-003 data, listing and resolving legacy
accounts, FT-003), `TreeScopedMigrationTest` (V2 migration preflight and backfill) and
`AuthenticatedAccessTest` (FT-072: tenant isolation, living-person privacy, membership
and owner-only writes over HTTP, through the production module and verifier with
test-signed access tokens for two owners, an active non-owner and an invitee) and
`PersonMergeTest` (FT-007: duplicate-person merges over HTTP, including authorization,
cross-tree IDs, versions, graph conflicts, audit rollback and races with event and
citation writers), `MediaMigrationTest` (V6 on existing data and its preflight, FT-008),
`MediaRoutesTest` (FT-008: presign, direct upload, finalize, retry, rejection,
privacy-scoped downloads, citation scans, merge photo choice and lock order),
`GrantsMigrationTest` (V6 data through V7 and V8: generation backfill, same-tree grant
and scope constraints, anchors versus cache rows, FT-010) and `GrantScopeTest`
(FT-010: branch resolution against the `:core` rules for every direction, side
branches, cycles including `Int.MAX_VALUE` depth under a local statement timeout,
tenant isolation, snapshot reads, cache invalidation after graph changes and merges,
grant writes and races between rebuilds, graph writers, deletes and merges),
`InvitationsMigrationTest` (V8 data through V9: membership versions, one member per
person, invitation and proposed-grant constraints and its preflight, FT-011) and
`InvitationTest` (FT-011 with disposable accounts: absent routes while off, anonymous
and signed in; the owner policy; a link invitation redeemed once over HTTP with no token
or digest in request logs or audit; another tree's token; expired, revoked and malformed
tokens; expiry while waiting for the row lock; replacing an expired invitation;
conflicts; local `.eml` mail capture; email claims over HTTP (wrong, aliased,
unverified, `false` and string `"true"` refused with no writes, then the verified match
claims it once); delete and merge blocks; concurrent redemptions,
redemption against revocation, and invitation create against owner linking for one
person; person linking and home branches).

`MediaRoutesTest` also starts a disposable `ghcr.io/chrislusf/seaweedfs:4.54`
(`weed mini`) on a random loopback port with random credentials, so presigned
signatures, private-bucket denial and the CORS preflight are checked against a real
S3-compatible service. Try another image with `-PobjectStoreImage=<image:tag>`.
`ImageSanitizerTest` and `MediaSettingsTest` (the bootstrap endpoint guard) need no
containers. The Compose guard on the local store is checked by hand (see "Checking the
guard" under [Photo storage](#photo-storage)).

`KeycloakBrowserTokenTest` lives in the isolated `server/src/keycloakTest` source set,
run only by the explicit `:server:keycloakTest` task. It starts a disposable Keycloak 26 and Postgres
on random ports (nothing already running is touched), imports
`ops/keycloak/realm-export.json` and the `family-tree` theme, checks both languages,
theme assets and invalid-password feedback, signs the dev user in to `family-tree-web` with
authorization code + PKCE, and sends the tokens to the API: the access token gets
`200`, the ID token and an `admin-cli` token without the API audience get `401`.

The suite always runs all seven authentication/theme checks, including the browser
matrix, the password change (FT-160: cancelled, corrected and completed for a user made
for it, then the old and the new password tried) and the profile edit (FT-161: cancelled, a
taken address, saved, then what the API says of the account with old and new tokens). First install Chromium, then run the dedicated task
(use `gradlew.bat` on Windows):

```bash
./gradlew :server:installKeycloakTestBrowser
./gradlew :server:keycloakTest
```

On a Linux CI runner, add `-PplaywrightWithDeps=true` to the install task to install
Chromium's OS dependencies. Browser installation is explicit. Playwright and its
large driver bundle belong only to `keycloakTestImplementation`; ordinary `:server:test`
and `check` do not resolve them, discover the live suite, or install/launch a browser.
The dedicated task is not attached to `check`, has no assumption-based skip flags,
and regenerates its live results and screenshots on every explicit invocation.
Playwright's version is in the Gradle catalog. The former `-PkeycloakIt` and
`-PkeycloakBrowserIt` flags are replaced by this separate task.
The live suite defaults to the base image in `ops/railway/auth.Dockerfile`.
To try a candidate upgrade locally, append
`"-PkeycloakImage=quay.io/keycloak/keycloak:<tag>"` to the test command,
replacing `<tag>` with the candidate version.

The browser matrix covers English/Spanish, 360/1280 px widths and light/dark system
preferences. It submits invalid credentials to the inherited form, measures error
text contrast (at least 4.5:1), checks password visibility, focus, overflow, hover and
disabled states, and probes the loaded PatternFly danger/warning/success/info alert
styles. Alert probes are styling fixtures, not tests of enabled recovery/MFA flows.
The same computed component colors must be used in both color preferences.
Screenshots of the real invalid-password pages are saved under
`server/build/reports/keycloak-theme/<version>/`; computed contrast measurements
are recorded in the JUnit test output. No credentials or tokens are captured.
Dedicated reports are under `server/build/reports/tests/keycloakTest/` and
`server/build/test-results/keycloakTest/`. To confirm dependency isolation:

```bash
./gradlew :server:dependencyInsight --dependency playwright --configuration testRuntimeClasspath
```

This must report no matching dependencies; `keycloakTestRuntimeClasspath` contains
Playwright instead.

**Gradle fails with `PKIX path building failed` or can't resolve plugins?** HTTPS
scanning in some antivirus products (AVG, Avast and others) re-signs TLS traffic with
a root certificate that Windows trusts but Java doesn't. Tell Java to use the Windows
certificate store, then refresh dependencies once to clear the failed downloads:

```powershell
$env:JAVA_TOOL_OPTIONS = "-Djavax.net.ssl.trustStoreType=Windows-ROOT"
.\gradlew.bat --stop
.\gradlew.bat :server:test --refresh-dependencies
```

Set `JAVA_TOOL_OPTIONS` permanently in your user environment variables if you don't
want to set it in each shell.

Run the graph integration test on its own:

```powershell
.\gradlew.bat :server:test --tests "*GraphIntegrationTest"
```

```bash
bash ./gradlew :server:test --tests "*GraphIntegrationTest"
```

Per-module HTML test reports: `<module>/build/reports/tests/test/index.html`. Raw JUnit
XML: `<module>/build/test-results/test/*.xml`.

### Continuous integration

[`.github/workflows/ci.yml`](.github/workflows/ci.yml) runs on every pull request
targeting `main`, with no path filters. Its single job, the **`Core and server tests`**
check, runs on `ubuntu-24.04` (Docker Engine for Testcontainers) with Azul JDK 21, the
daemon JVM in `gradle/gradle-daemon-jvm.properties`:

```bash
bash ./gradlew --no-daemon --stacktrace :core:jvmTest :server:test
```

The workflow's token is read-only (`contents: read`), checkout doesn't keep
credentials, and the actions are GitHub's own (`actions/checkout`,
`actions/setup-java`) pinned to full commit SHAs. Every database is a disposable PostgreSQL 16 container and every
token is signed by a key generated for that test run.

The separate **Keycloak theme tests** job checks that Compose resolves the same
Keycloak image as Railway, then runs live sign-in and Chromium checks once on that
version. Changes to either image definition, the theme, realm, authentication code,
tests, build or workflow trigger the job, as does manual workflow dispatch.
It uses disposable containers and the repository's seeded test realm.
Other pull requests retain the usual core/server checks without installing Chromium.
The theme job verifies that the live suite and browser case actually executed with
no skipped tests and all eight screenshots. It uploads HTML/JUnit reports and the
screenshots as `keycloak-theme-<version>-attempt-<n>` artifacts, retained for 14 days,
including available evidence after a test failure.

The [main ruleset](https://github.com/jlvarona/family-tree/rules/27332094) requires
**`Core and server tests`** from GitHub Actions before merging.

## Contributing

Open a separate pull request into `main` for each completed story. Include relevant
documentation updates and test results, and leave the PR open for review before
merging. See the [story review workflow](AGENTS.md#story-review-workflow).

## Logs

- **Server logs** go to stdout of whatever shell ran `./gradlew :server:run` — there's
  no separate log file. Format and level are configured in
  [`server/src/main/resources/logback.xml`](./server/src/main/resources/logback.xml);
  it defaults to `INFO`: startup, Flyway, and one status line per request (method, path,
  status, duration), without bodies, tokens, or SQL. For local debugging, opt in for a
  single process with `FAMILY_TREE_LOG_LEVEL=DEBUG` (or `TRACE`) in that shell, e.g.
  `$env:FAMILY_TREE_LOG_LEVEL = "DEBUG"` in PowerShell. Verbose levels log SQL with bind
  values (names, dates, places, notes) and HTTP traces, so never set them in shared or
  deployed environments.
- **Flyway migration output** reports applied migrations and the final status in the
  same server stdout during startup.
- **Postgres / Keycloak container logs:** `docker logs family-tree-postgres` /
  `docker logs family-tree-keycloak` (`-f` to follow). `docker compose logs -f` follows
  both at once.
- **Test output:** Gradle prints failures to the console; full logs (including anything
  written via logback during the test run) are in
  `<module>/build/test-results/test/TEST-*.xml` and the HTML report linked above.

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html),
[Compose Multiplatform](https://kotlinlang.org/compose-multiplatform/),
[Kotlin/Wasm](https://kotl.in/wasm/)…

We would appreciate your feedback on Compose/Web and Kotlin/Wasm in the public Slack
channel [#compose-web](https://slack-chats.kotlinlang.org/c/compose-web). If you face any issues, please report them
on [YouTrack](https://youtrack.jetbrains.com/newIssue?project=CMP).
