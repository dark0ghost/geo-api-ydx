# Kotlin Conventions

A short reference. Read only the section you are working with.

## Errors and exceptions

- Kotlin has no error values: a failing operation throws. Use specific
  exception types, never a bare `RuntimeException` with a message.
- Add context when rethrowing: throw a new exception with the original as
  `cause`. Do not lose the chain.
- Inspect with `is` / `when` over the exception type, not by comparing
  messages.
- Keep domain errors in one place in the package: a sealed class hierarchy
  (`sealed class DomainError`) or dedicated exception types.
- Do not swallow exceptions: no empty `catch`, no `runCatching { }.getOrNull()`
  without a stated reason. `catch (e: Throwable)` is forbidden except at the
  outermost boundary.
- An exception is either logged OR rethrown, never both (single handling rule).
- Do not throw for expected control flow in hot paths; return `null` or a
  sealed result and let the caller decide.

## Nullability

- Nullable types are the Kotlin replacement for "absent result": return
  `T?` instead of `null`-wrapped wrappers.
- No `!!`. Use `?:` with an explicit fallback or a precise exception message.
- Prefer `require()` for argument validation and `check()` for state
  validation; both throw `IllegalArgumentException` / `IllegalStateException`.

## Coroutines

- Every coroutine has an owner and a scope with a clear lifecycle.
- No `GlobalScope`. Launch inside a scope owned by the caller
  (`coroutineScope { }`, an engine-managed scope, or a `CoroutineScope` field).
- Do not block inside coroutines: no `Thread.sleep`, no blocking I/O without
  `withContext(Dispatchers.IO)`.
- Cancellation must propagate: do not catch `CancellationException` and
  continue; rethrow it.
- Pass a dispatcher explicitly where it matters; do not assume the ambient one.

## HTTP (Ktor)

- Routes are thin: parse input, call a domain function, map the result to a
  response.
- Map exceptions to HTTP responses in one place (StatusPages or an install
  hook), not in every handler.
- Do not let Ktor types (`ApplicationCall`) leak below the transport layer.
- No frameworks on top of Ktor; no DI framework, database driver, or code
  generation without a requirement in the spec.

## Interfaces

- Define an interface on the consumer side, not the implementation side.
- 1–3 members; a large interface is a sign of unnecessary coupling.
- Do not create an interface in advance "for the future"; an `open`/`fun` on a
  class is enough until a second implementation exists.

## Logs

- Use SLF4J (`LoggerFactory.getLogger`) with a console (logback) backend.
- Use parameterized messages: `logger.info("http server starting: {}", addr)`;
  do not build strings with `+` or templates in the log call.
- Do not log secrets, tokens, or PII.
- Log an exception once, at the boundary where it is handled, and pass the
  exception object as the last argument — not only its message.

## Configuration

- Environment variables only.
- Set defaults in code and validate at startup.
- Do not read env in business logic; pass in a ready `Config` object.

## Tests

- Table-driven tests: a list of cases + a single `check` loop, or
  JUnit `@ParameterizedTest`.
- HTTP — via `testApplication { }` from `ktor-server-test-host`.
- Test business logic without a database or network.
- Run everything: `make test`.
