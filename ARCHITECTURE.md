# Architecture

The todo app's backend is one Spring Boot app (WebFlux, Connect over gRPC services), one Postgres schema (`app`) on Neon, deployed to Fly.io. It is split between **two teams**, so that each can change its part without the other. The same two teams own the matching parts of [todo-app-frontend](https://github.com/neilpmas/todo-app-frontend) (its proto copy, BFF routes and web pages); see its `ARCHITECTURE.md`.

The test for the split: could each team, or each parallel agent session, change its part without touching the other's files? A team owns a slice end to end, never a layer.

## Teams and modules

| Module (package) | Team | Owns | May use |
|---|---|---|---|
| `todos` | Todos | todos: create, list, complete, delete; the `TodosService` RPCs and their proto | the generated proto types; Spring Security's current JWT |
| `auth` | Platform | sign-in: the JWT resource server and which paths need a token (`SecurityConfig`) | nothing |
| `infrastructure` | Platform | migrations (Flyway after the server binds) and the migration gate, request logging | nothing |
| `api` | Platform | health, and `TemplateService` (server info, a template leftover) | the generated proto types |
| `grpc.v1`, `todos.v1` | (generated) | proto types, published as `@NamedInterface("v1")` | — |
| `domain` | — | empty, a template leftover | — |

Platform is the shell: it gates (sign-in, the migration gate) and runs the app (logging, health, migrations, deploy). It holds no todo logic. Todos depends on nothing of Platform's in code; it relies on Platform having authenticated the request.

`ModularityTest` (Spring Modulith) fails the build on a cycle or a reach into another module's internals.

## How a call flows

```
web → BFF (/api/todos, the user's access token) → Connect /connect/todos.v1.TodosService/<Rpc>
        │ Platform: SecurityConfig (JWT), MigrationGateWebFilter, RequestLoggingFilter
        ▼
     todos.TodosGrpcService       proto request → user id (JWT sub) → domain call → proto response
        ▼
     todos.TodoService            business rules
        ▼
     todos.TodoRepository         R2DBC over app.todos, always filtered by user_id
```

- Every `/connect/**` call needs a valid JWT (`SecurityConfig`); only `/actuator/health` and `/health` are open.
- Until migrations finish, `MigrationGateWebFilter` parks Connect calls, then returns `unavailable` (HTTP 503, `Retry-After`) if they don't.
- Each gRPC service maps its own errors to statuses. Todos returns `not_found` for a todo that is missing **or belongs to someone else**, so ids can't be probed, and `unauthenticated` when there is no JWT.

## Tables by team

| Team | Tables |
|---|---|
| Todos | `app.todos` |
| Platform | `flyway_schema_history` (Flyway's own) |

A team's SQL names only its own tables. There is one Flyway history in `src/main/resources/db/migration`.

## Changing things

- **One team per PR.** A PR that crosses teams says so in its title.
- **Proto:** `src/main/proto/todos.proto` is Todos', `src/main/proto/template/v1/service.proto` Platform's. The frontend keeps an identical copy of each (`packages/proto/proto/`): change both in the same pair of PRs. Changes are additive (new fields and RPCs, never renumbered or removed while the old side is live), and the backend deploys first.
- **Migrations:** the backend deploys on its own while the old frontend and the old backend may still be running, so a migration must work with the code before it (expand, then contract in a later PR).
- **Who reviews what:** each team's brief in [`docs/teams/`](docs/teams/) has its own review checklist.

## Known gaps (from the 2026-12-17 integration review)

- No `TableOwnershipTest` yet, and nothing checks the two proto copies stay identical.
- A bad todo id (not a UUID) reaches `UUID.fromString` and comes back as `internal`, not `invalid_argument`.
