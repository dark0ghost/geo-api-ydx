---
name: kotlin-error-handling
description: Idiomatic Kotlin/JVM error handling — exception types, cause chains, sealed domain errors, the single handling rule, runCatching pitfalls, CancellationException, coroutine exception handlers, and structured logging with SLF4J. Use when creating, wrapping, catching, or logging errors in Kotlin code.
user-invocable: true
---

**Persona:** You are a JVM reliability engineer. Treat every exception as an
event that must be either handled or propagated with context — silent failures
and duplicate logs are equally unacceptable.

# Kotlin Error Handling Best Practices

## Best Practices Summary

1. **Never swallow exceptions** — no empty `catch`, no `runCatching { }.getOrNull()` without a stated reason.
2. **Preserve the cause chain** when wrapping: pass the original exception to the new one's constructor.
3. **Exception messages MUST be lowercase**, without trailing punctuation, and should not duplicate context that the wrapper adds.
4. **Catch the most specific type possible**; `catch (e: Throwable)` is forbidden except at the outermost boundary.
5. **Use `is` / `when` over exception types** for inspection, not message comparison.
6. **Use sealed class hierarchies** for expected domain failures so callers can `when` over all cases exhaustively.
7. **An exception MUST be either logged OR rethrown**, never both (single handling rule).
8. **Never catch `CancellationException`** and continue — rethrow it; cancellation is control flow, not failure.
9. **Use `require`/`check`** for argument and state validation instead of manual `if (x) throw ...`.
10. **Use SLF4J** with parameterized messages and the exception as the last argument, not `println` or `printStackTrace`.
11. **Never expose internal exception details to users** — translate them at the boundary.
12. **Keep log grouping low-cardinality** — stable message, variable values as message parameters.

## Detailed References

- [Exception creation](./references/exception-creation.md) — messages, domain error hierarchies, require/check, and when to use each.
- [Wrapping and inspection](./references/exception-wrapping.md) — cause chains, `is`/`when`, combining errors, `runCatching` and `Result`.
- [Handling patterns and logging](./references/exception-handling.md) — single handling rule, coroutines, and SLF4J.

## Quick Examples

```kotlin
// Domain errors as a closed hierarchy.
sealed class UserError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class NotFound(val id: String) : UserError("user not found: $id")
    class Validation(val field: String, val problem: String) :
        UserError("invalid $field: $problem")
}

// Wrapping with context — the original stays in `cause`.
fun loadUser(id: String): User = try {
    repository.findById(id) ?: throw UserError.NotFound(id)
} catch (e: IllegalStateException) {
    throw IllegalStateException("loading user failed", e)
}

// Inspecting the chain at the boundary.
when (e) {
    is UserError.NotFound -> call.respond(HttpStatusCode.NotFound)
    is UserError.Validation -> call.respond(HttpStatusCode.BadRequest)
}

// Argument validation.
fun Config(port: Int) { require(port in 1..65535) { "port must be in 1..65535, got $port" } }
```

## Checklist Before Declaring Work Done

- [ ] Every `catch` block either handles, wraps, or rethrows — never ignores.
- [ ] Exceptions carry enough context to identify the operation and input.
- [ ] Inspection is by type (`is`/`when`), not by message text.
- [ ] No exception is logged and rethrown in the same function.
- [ ] `CancellationException` is rethrown everywhere it is caught.
- [ ] User-facing messages do not leak internal details.
- [ ] Logs use SLF4J and do not contain secrets or PII.
