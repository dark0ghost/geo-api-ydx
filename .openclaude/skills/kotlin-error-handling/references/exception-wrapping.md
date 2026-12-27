# Wrapping and Inspection

## Wrapping with Context

Preserve the original exception as `cause` when translating or adding context.
The chain is what makes production stack traces readable — a lost cause is an
un-debuggable error.

```kotlin
// ✓ Good — wraps with context, preserves the chain
fun getUser(id: String): User {
    val row = try {
        repository.findById(id)
    } catch (e: SQLException) {
        throw IllegalStateException("getting user $id: storage failure", e)
    } ?: throw UserError.NotFound(id)
    return row.toUser()
}
```

### Breaking the chain: `cause` vs no `cause`

Keep the chain inside your module so operations teams can unwrap everything.
At a public boundary (an API response, a CLI message) translate the exception
into a user-facing type; the log written at that boundary keeps the technical
detail.

```kotlin
// Transport boundary — translate, do not leak internals to clients.
try {
    val user = service.getUser(id)
    call.respond(user)
} catch (e: UserError.NotFound) {
    call.respond(HttpStatusCode.NotFound, mapOf("error" to "not found"))
} // internal exceptions are mapped centrally in StatusPages
```

## Inspecting Exceptions: `is` / `when`

### Match against domain error types

```kotlin
// ✗ Bad — message comparison breaks on any wording change
if (e.message?.contains("not found") == true) { }

// ✓ Good — type-based, exhaustive over a sealed hierarchy
when (e) {
    is UserError.NotFound    -> respondNotFound(e.id)
    is UserError.Validation  -> respondBadRequest(e.field, e.problem)
}
```

A sealed hierarchy makes this `when` exhaustive: add a new case and the
compiler points at every boundary that must handle it.

### Walking the cause chain

`e.cause` holds the wrapped exception. For "does any cause in the chain match",
walk it explicitly — Kotlin has no `errors.Is` builtin:

```kotlin
tailrec fun Throwable.hasCauseOf(target: Class<out Throwable>): Boolean =
    when {
        target.isInstance(this) -> true
        cause != null           -> cause!!.hasCauseOf(target)
        else                    -> false
    }

if (e.hasCauseOf(CancellationException::class.java)) { ... }
```

## Combining Errors

Kotlin has no `errors.Join`. For multiple independent failures, collect into a
composite exception and keep the originals as suppressed:

```kotlin
fun closeAll(resources: List<AutoCloseable>) {
    val failures = mutableListOf<Exception>()
    for (r in resources) {
        try { r.close() } catch (e: Exception) { failures += e }
    }
    if (failures.isNotEmpty()) {
        val composite = IllegalStateException("closing ${failures.size} resources failed")
        failures.forEach(composite::addSuppressed)
        throw composite
    }
}
```

`addSuppressed` is the JVM-native way to carry several failures at once — all
of them appear in the stack trace and in log output.

## `runCatching` and `Result`

`runCatching` catches `Throwable` — including `CancellationException`,
`OutOfMemoryError`, and `InterruptedException` — which makes it dangerous in
coroutine code and generally. Two rules:

1. Prefer plain `try/catch` with a specific exception type.
2. If you use `runCatching`, handle the `Result` explicitly and never return
   `getOrNull()` silently.

```kotlin
// ✗ Bad — swallows every failure, including cancellation
val user = runCatching { loadUser(id) }.getOrNull()

// ✓ Good — explicit handling of a specific failure
val user = runCatching { loadUser(id) }
    .onFailure { if (it is CancellationException) throw it }
    .getOrNull()
    ?: throw UserError.NotFound(id)
```

`Result` is also contagious: once a function returns it, callers tend to
propagate it upward. Reserve it for boundaries where a caller genuinely needs
"success or failure" as a value; everywhere else, throw.
