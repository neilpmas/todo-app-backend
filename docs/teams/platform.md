# Platform

**Owns:** `com.template.auth` (`SecurityConfig`), `com.template.infrastructure` (`DatabaseMigrationRunner`, `FlywayConfig`, `MigrationGateWebFilter`, `RequestLoggingFilter`), `com.template.api` (`HealthController`, `TemplateGrpcService`), `Application`, `application.yml`, `pom.xml`, `Dockerfile`, `fly.toml`, `.github/` (CI, Deploy, backup, Dependabot), and the Flyway set-up. Table: `flyway_schema_history`. Frontend: sign-in, the shell and the BFF plumbing (see the frontend's `docs/teams/platform.md`).

**Proto:** `src/main/proto/template/v1/service.proto` (package `template.v1`). The frontend's `packages/proto/proto/template/v1/service.proto` must stay identical.

**RPCs** (`TemplateGrpcService`): GetServerInfo.

**Publishes:** an authenticated request (a valid JWT in the security context) on every `/connect/**` call, and the migration gate's `unavailable` while migrations run. Todos relies on both.

**May use:** nothing of Todos'.

**Tests:** `ModularityTest`, `HealthControllerTest`, `ConnectEndpointTest` / `ConnectEndpointIT`, `DatabaseMigrationRunnerTest`, `MigrationGateWebFilterTest`, `FlywayPostBindMigrationIT`, `ApplicationIT`, `AbstractIntegrationTest` (shared IT set-up).
`./mvnw verify` (all of it: Platform's changes can affect everyone; Docker must be running).

**Don't touch:** `com.template.todos` and `app.todos`.

**Review checklist:**
- Every path except health needs a JWT; a new open path is a deliberate decision, written in `SecurityConfig`.
- The JWT's issuer and audience match what the BFF asks Auth0 for (`AUTH0_AUDIENCE`); a change here breaks every call (and the web then loops through sign-in).
- Migrations: Flyway runs after the server binds; the gate covers every Connect path; the Fly health check doesn't go green before the gate opens (unconfirmed: see the 2026-12-17 integration review).
- Request logs carry the request id; no log carries a token or a todo's title (todo logs carry the user id and todo id only).
- Deploy: CI must pass on `main` before Deploy; the deploy concurrency group stays; secrets stay in GitHub and Fly, not in the repo.
- `ModularityTest` still passes, and no new top-level package appears without an owner in `ARCHITECTURE.md`.
