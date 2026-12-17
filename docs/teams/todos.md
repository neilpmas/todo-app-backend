# Todos

**Owns:** `com.template.todos` (`TodosGrpcService`, `TodoService`, `TodoRepository`, `Todo`). Table: `app.todos`. Frontend: the `/api/todos` BFF routes and the web's task list (see the frontend's `docs/teams/todos.md`).

**Proto:** `src/main/proto/todos.proto` (package `todos.v1`, Java `com.template.todos.v1`). The frontend's `packages/proto/proto/todos/v1/todos.proto` must stay identical.

**RPCs** (`TodosGrpcService`): CreateTodo, GetTodos, CompleteTodo, DeleteTodo.

**Publishes:** the RPCs only. Nothing else in the backend calls Todos.

**May use:** the generated proto types (`todos.v1`), the current JWT from Spring Security (the user id is its `sub`).

**Tests:** `TodoServiceTest`, `TodoServiceIT` (Testcontainers; Docker must be running).
`./mvnw verify -Dtest='com/template/todos/**' -Dit.test='com/template/todos/**' -Dsurefire.failIfNoSpecifiedTests=false -Dfailsafe.failIfNoSpecifiedTests=false`

**Don't touch:** `auth`, `infrastructure`, `api`, the build and deploy files. A migration for `app.todos` is Todos'; Flyway's set-up is Platform's.

**Review checklist:**
- Every query is filtered by the caller's user id (`findByIdAndUserId`, `findAllByUserId`); no RPC takes a user id from the request.
- Another user's todo is `not_found`, the same as a missing one.
- A malformed id is `invalid_argument`, not `internal` (today it is `internal`: known gap).
- Title rules (required, trimmed, a maximum length) are the same here, in the BFF, in the web input and in the column.
- A proto change is additive, is made in both proto copies, and the backend deploys first.
- A migration works with the code running before it.
- List order is stable (today `findAllByUserId` has no `ORDER BY`: known gap).
