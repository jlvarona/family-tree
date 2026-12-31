# Deploy Family Tree on Railway

Use the existing Railway account for Mappy Roadmap in **jlvarona's Projects**.
Create a **separate project named `family-tree`** with its own `production` environment.
`capable-essence` belongs to Mappy Roadmap. Never link this checkout to it, import
its inventory, or reuse its databases, domains, identity provider, tokens or storage.

This repository contains a deployment definition. The project ID and HTTPS origins
in [target.ts](target.ts) start empty so an unconfigured checkout cannot apply it.
Running a new stack incurs Railway usage. Review the workspace plan, volume quota,
budget alerts and backup options before provisioning.

## What runs where

```mermaid
flowchart LR
  Browser -->|HTTPS| Web["web · Caddy + Compose Wasm"]
  Browser -->|HTTPS · OIDC with PKCE| Auth["auth · Keycloak"]
  subgraph FT["family-tree / production"]
    Web -->|"/api/* · private HTTP"| API["api · Ktor"]
    API -->|JDBC| DB[("app-db · PostgreSQL 16")]
    Auth -->|JDBC| Users[("auth-db · PostgreSQL 16")]
    API -->|HTTPS · signing keys| Auth
    API -->|verify and finalize| Photos[("photos · private bucket")]
  end
  Browser -->|presigned HTTPS PUT and GET| Photos
```

Railway terminates public TLS on **web** and **auth**. Keep the API and both
databases private, with no public domains or TCP proxies. Use a new dual-stack
private network since Ktor listens on IPv4. The API fetches keys from the
public HTTPS issuer. The browser sends bearer tokens to its own origin under
`/api/`. Caddy forwards the full path and authorization header. Photo bytes go
directly to object storage. The local Compose stack remains independent.

| Service | Source from repository root or registry | Image start and verification |
| --- | --- | --- |
| `web` | [web.Dockerfile](../ops/railway/web.Dockerfile) | Caddy on 8080, `/` within 60 s. [Caddyfile](../ops/railway/Caddyfile) serves the Wasm distribution and runtime config. |
| `api` | [api.Dockerfile](../ops/railway/api.Dockerfile) | `/opt/family-tree/bin/server` on 8080. Flyway runs before listen. `/health/live` within 300 s verifies startup only. |
| `auth` | [auth.Dockerfile](../ops/railway/auth.Dockerfile) | Keycloak 26.7.1, `start --optimized --import-realm` on 8080. Verify discovery below. No public management port or Railway probe. |
| `app-db`, `auth-db` | `postgres:16` | One private instance each on 5432. Separate 500 MB starting volumes at `/var/lib/postgresql/data`, required at startup. Monitor and expand before full. |
| `photos` | Railway S3-compatible bucket | `sjc` (San Jose). Check residency before creation. Expire only `uploads/` after one day. Keep finalized `media/` objects. |

Each service runs one replica with up to five restarts on failure. This is a
single-instance deployment. Plan for maintenance windows. Service placement uses
the Railway default. Check placement and latency before admitting users. The three
application services build from `jlvarona/family-tree`, branch `main`, root `/`.
Each sets both its Dockerfile builder path and `RAILWAY_DOCKERFILE_PATH`.
Leave dashboard build/start overrides and legacy Config File paths empty.

## 1. Prepare the tools and source

Use Node 24, npm, the [Railway CLI](https://docs.railway.com/cli) with TypeScript
IaC support and access to the existing workspace. CLI 5.91.2 was used for local
command inspection. Install a current CLI if your version lacks secret generators
or bucket policies. Grant Railway's GitHub app access to `jlvarona/family-tree`.
Wait for the Dockerfiles to reach `main` before connecting the production source.

Run from the Family Tree repository root in PowerShell. The checks use a
synthetic target and run offline after installing the dependencies. On Windows
they also test executable discovery with a temporary npm directory.

```powershell
Push-Location .railway
npm ci --ignore-scripts
npm run check
Pop-Location
```

### Windows PowerShell preflight

Run this once per PowerShell session before using Railway. Stay in that
session for planning and applying changes.

```powershell
.\.railway\prepare-cli.ps1
Get-Command railway.exe
node -e "console.log(require('node:child_process').execFileSync('railway',['--version'],{encoding:'utf8'}))"
```

Expect the path to `railway.exe` and the installed CLI version. Stop if either
check fails. PowerShell can run npm's launchers even when the SDK cannot start
the executable directly. This can produce a misleading minimum-version error.
[prepare-cli.ps1](prepare-cli.ps1) keeps any native CLI already on `PATH`.
Otherwise it checks for `@railway/cli/bin/railway.exe` under `npm root -g` and
prepends that directory to the current session's `PATH` only. If the binary
is missing, install the CLI or add its native directory and repeat the check.

### Local image checks

To check the images locally with Docker Desktop running, use the repository root
as the context. The allowlist in [.dockerignore](../.dockerignore) excludes local
credentials, dev realm, caches and Git history.

```powershell
docker build -f ops/railway/api.Dockerfile -t family-tree-api:test .
docker build -f ops/railway/auth.Dockerfile -t family-tree-auth:test .
docker build -f ops/railway/web.Dockerfile -t family-tree-web:test .
```

## 2. Create the isolated project once

```powershell
railway whoami
railway list
```

If signed out, run `railway login` with the same account and check again. Confirm
the workspace contains `capable-essence`. If `family-tree` already exists, verify
its ID and use `railway link --project <family-tree-id> --environment production`.
Skip creation of resources that already exist. Stop if the existing project
contains other resources. This file manages the **whole environment**.

For a fresh installation only, create and link the new project.

```powershell
railway init --name family-tree --workspace "jlvarona's Projects" --json
railway status
```

Record the new project UUID. Confirm the active project and environment are
`family-tree` and `production` before continuing. Create two empty services to
reserve stable origins **before** the first realm import. These CLI commands use
the active link and run outside the guard in `railway.ts`.

```powershell
railway add --service web
railway add --service auth
railway domain --service web --port 8080
railway domain --service auth --port 8080
railway status
```

In [target.ts](target.ts) set `projectId` to the new UUID, `webOrigin` to the web
URL and `authOrigin` to the Keycloak URL. Include `https://` on both, with no
trailing slash or path. Leave `bootstrapAdmin: true` for first launch only.
These three identifiers are public. Keep the filled target under version control
through review so operators use the same values. Keep all passwords out of git.
Repeat the checks in step 1 after filling in the target.

Railway retains generated service domains outside the IaC file. If using custom
domains instead, configure them for port 8080, complete DNS and certificate
validation and declare them in the corresponding service networking configuration
before planning. Choose the permanent issuer now. Accounts are keyed by issuer and
subject. A later issuer change needs an explicit account migration.

## 3. Review and apply

In a new Windows session, repeat the [PowerShell preflight](#windows-powershell-preflight)
before either command.

```powershell
railway status
railway config plan --environment production
```

Check the selected UUID, source branch, names and paths. Expect the two empty
services to gain sources, plus `api`, two Postgres services, two distinct volumes
and one bucket. Verify the generated domains survive, secret generators are
recognized, the mount paths match, and there are **no deletions**. Stop on any
unexplained replacement, password change, public database or unrelated resource.
Keep values redacted. Do not force a destructive apply.

```powershell
railway config apply --environment production
```

Confirm the fresh plan interactively. Inspect deployments in the dashboard.
Verify both databases are ready, then Keycloak and the API, then web. If a cold
start exhausts retries before its database is ready, redeploy that dependent service
after checking the connection settings. Verify the deployed commit and build logs
for all three images. A successful plan or apply alone does not confirm readiness.

## 4. Variables and storage

[railway.ts](railway.ts) manages service variables. Use references so the actual
credentials stay in Railway. The two database names and usernames are identical
inside **separate instances** with independently generated passwords.

| Scope | Variables and settings |
| --- | --- |
| All application services | `PORT=8080` matches each image listener. Change image, port and routing together. |
| Each database | `POSTGRES_DB=family_tree`, `POSTGRES_USER=family_tree`, `PGDATA=/var/lib/postgresql/data/pgdata`. Railway generates a separate 48-character `POSTGRES_PASSWORD` once per service. |
| `api` | `DB_URL=jdbc:postgresql://app-db.railway.internal:5432/family_tree`. `DB_USER` and `DB_PASSWORD` reference `app-db`. |
| `auth` | `KC_DB=postgres`, `KC_DB_URL=jdbc:postgresql://auth-db.railway.internal:5432/family_tree`. `KC_DB_USERNAME` and `KC_DB_PASSWORD` reference `auth-db`. |
| `auth` ingress | `KC_HOSTNAME` is the auth HTTPS origin, `WEB_ORIGIN` is the web HTTPS origin. `KC_HTTP_ENABLED=true`, `KC_HTTP_PORT=8080`, `KC_PROXY_HEADERS=xforwarded` for the TLS-terminating proxy. |
| `auth` first boot | `KC_BOOTSTRAP_ADMIN_USERNAME=bootstrap` and generated `KC_BOOTSTRAP_ADMIN_PASSWORD`. Retire both below. |
| `api` and `web` | `OIDC_ISSUER=<authOrigin>/realms/family-tree`, identical everywhere. Leave `OIDC_JWKS_URI` unset so Ktor uses the issuer's `/protocol/openid-connect/certs` endpoint. `OIDC_AUDIENCE=family-tree-server` on the API. |
| `web` | `API_HOST` references the API's `RAILWAY_PRIVATE_DOMAIN`. Public `/config.json` contains only issuer, `clientId=family-tree-web` and empty `apiBaseUrl`. |
| `api` photos | `MEDIA_S3_BUCKET`, `MEDIA_S3_REGION`, `MEDIA_S3_ENDPOINT` reference `photos` outputs `BUCKET`, `REGION`, `ENDPOINT`. `AWS_ACCESS_KEY_ID` and `AWS_SECRET_ACCESS_KEY` reference `ACCESS_KEY_ID` and `SECRET_ACCESS_KEY` from that bucket. No AWS account required. |
| `api` photo options | `MEDIA_S3_PATH_STYLE=false` for new virtual-hosted buckets, `MEDIA_S3_CREATE_BUCKET=false`. Leave `MEDIA_S3_PUBLIC_ENDPOINT` and `MEDIA_S3_CORS_ORIGINS` unset. `MEDIA_MAX_CONCURRENT_VERIFICATIONS` defaults to 2. |
| `api` sharing | `INVITATIONS_ENABLED=false`, `INVITATION_ACCEPT_URL=<webOrigin>/`. Mail defaults to `none`. Review [sharing behavior](../README.md#invitations) before enabling. No SMTP, SES or capture directory is configured. |

Check the deployed bucket's Settings. The [IaC reference](https://docs.railway.com/infrastructure-as-code/reference)
documents `corsRules` and `expiryRules` ahead of the pinned SDK's types. Verify
the web origin alone can issue browser `GET` and `PUT` with `Content-Type` and
that only `uploads/` expires after one day. If your CLI omits either policy,
set it explicitly in the bucket settings and verify again before admitting users.
See [Railway Buckets](https://docs.railway.com/storage-buckets) for credentials,
URL styles and lifecycle management.

## 5. Complete authentication and check the release

1. Open `<authOrigin>/admin/`. Read the temporary password privately from the
   `auth` service's Variables tab. Sign in to `master` as `bootstrap`, create
   a named permanent administrator, require MFA and verify access in a separate
   session. Delete the temporary Keycloak account. Set `bootstrapAdmin: false`,
   review and apply again. The expected removals are the two bootstrap variables.
2. In the `family-tree` realm create an ordinary user with email, first and last
   names and a temporary password. Verify email ownership before marking it verified.
   Users can change their name and email from the app's Settings (FT-161). The realm sends no
   mail, so a changed address stays unverified until you check it and tick *Email verified*
   again; until then it claims no email invitation. Turn on *Verify email* only after
   configuring the realm's mail server: without one, Keycloak shows an error instead of
   finishing the edit.
   Self-registration and password grants are disabled. The [production realm](../ops/railway/family-tree-realm.json)
   seeds no users. It supports the web client at `<webOrigin>/` with S256 PKCE,
   the API audience mapper and the English/Spanish theme. Mobile clients need
   separate production client registration before use.
3. Check the public endpoints from the repository root.

```powershell
$web = 'https://REPLACE-WITH-WEB-HOST'
$auth = 'https://REPLACE-WITH-AUTH-HOST'
$config = Invoke-RestMethod "$web/config.json"
$oidc = Invoke-RestMethod "$auth/realms/family-tree/.well-known/openid-configuration"
if ($config.issuer -ne "$auth/realms/family-tree" -or $oidc.issuer -ne $config.issuer -or
    $config.clientId -ne 'family-tree-web' -or $config.apiBaseUrl -ne '') { throw 'Check OIDC configuration' }
curl.exe -fsS -o NUL -w "%{http_code}" "$web/"                     # 200
curl.exe -sS -o NUL -w "%{http_code}" "$web/api/v1/me"             # 401
curl.exe -sS -o NUL -w "%{http_code}" "$web/health/live"           # 404
```

4. Sign in at the web root. Check that `/api/v1/me` succeeds, create a disposable
   tree and person, upload a photo and reload. Verify the image remains visible
   and sign out. Avoid copying bearer tokens or presigned URLs into logs or tickets.
5. Verify daily backups on **both** database volumes and arrange a separate protected
   copy of finalized photos. Test restoration in isolation before using real data.
   Monitor volume use, service memory, restarts, errors and public availability.

## Updates, recovery and troubleshooting

- GitHub pushes to the connected branch trigger application builds. Changes to the
  infrastructure definition require another reviewed `railway config plan` and
  `railway config apply`. There is no automatic apply job. Follow
  [step 3](#3-review-and-apply) for the preflight and project check.
  Out-of-band variables need an explicit declaration or `preserve()` in
  code before the next apply. See [CLI configuration](https://docs.railway.com/cli/config).
- Before migrations or upgrades record working deployment IDs and take backups.
  For an app-only failure redeploy the last compatible image in Railway and revert
  the offending source through review. Roll back infrastructure using the prior
  definition and inspect its plan. Flyway and Keycloak migrations persist across
  image rollback. Use a forward fix or tested coordinated restore for incompatible
  schemas. Never recreate a volume to fix a failed deployment.
- For a `502` check image path, private DNS, port and service logs. For a `401`
  compare discovery and runtime issuer, API audience, email claim and signing keys.
  A redirect error usually means a mismatch in `WEB_ORIGIN` or the exact root URI.
  [Keycloak startup import](https://www.keycloak.org/server/importExport) skips
  existing realms. Edit live clients deliberately in the Admin Console and update
  the seed for future installs. Never reset production with the local dev realm.
- For failed photos inspect CORS preflight, bucket region, virtual-hosted URLs
  and credential references. For database authentication errors remember that
  PostgreSQL uses `POSTGRES_PASSWORD` to initialize an empty volume. Coordinate
  role password changes with updating the Railway secret and restarting clients.
  Changing only the container variable does not rotate an existing database password.
