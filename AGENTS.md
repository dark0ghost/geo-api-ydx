# AGENTS.md

Instructions for the AI agent. The human clarifies requirements, approves the
design and plan, and verifies the result; the agent writes code according to the
spec and plan.

## 1. Process (mandatory)

- Work through superpowers skills. Before any code — `brainstorming`, then
  `writing-plans`.
- Write code only according to an approved plan: `executing-plans` and
  `test-driven-development`.
- Before claiming "done" — `verification-before-completion`.
- On a bug or failing test — `systematic-debugging`.
- Do not write code until the spec and plan are approved by the human.
- The spec must contain two sections:
  - "Open Questions": every question is addressed to the interviewer; when an
    answer is received, record it next to the question.
  - "Done when": verifiable completion criteria.
- A task is not done until `make check` is green and every "Done when" item is
  closed.
- Artifacts: specs in `docs/superpowers/specs/`, plans in
  `docs/superpowers/plans/`.

## 2. Commands and structure

Commands:

- `make build` — build.
- `make test` — run tests.
- `make check` — ktlint (style) and tests via `./gradlew check`; the main
  completion criterion.
- `make fmt` — format sources with ktlint.
- `make run` — run the HTTP server.
- `make setup` — install the superpowers plugin into the project.
- `make doctor` — check local tooling.
- `make help` — list targets.

Structure:

- `src/main/kotlin/org/template/firstai/Main.kt` — `main` only: wiring and
  startup.
- `src/main/kotlin/org/template/firstai/<domain>/` — business logic without
  knowledge of transport or the database.
- `src/main/kotlin/org/template/firstai/transport/http/` — Ktor routing and
  error mapping.
- `src/main/kotlin/org/template/firstai/config/` — configuration from env.
- `src/test/kotlin/` — tests mirror the main source layout.
- `docs/conventions.md` — Kotlin rules; read the section you are touching.
- `.openclaude/agents/kotlin-expert.md` — dedicated agent for Kotlin/JVM
  reviews and focused expertise after plan approval.

## 3. Boundaries

- Do not expand the task beyond the spec. Anything outside the spec goes to
  "Open Questions".
- When something is ambiguous, ask instead of guessing.
- New dependencies — only with a reason stated out loud.
- Do not commit secrets or `.env`.
- Commits follow Conventional Commits, one commit per logical task.
