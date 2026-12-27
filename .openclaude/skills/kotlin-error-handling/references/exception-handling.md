# Handling Patterns and Logging

## The Single Handling Rule

An exception MUST be handled exactly once: either log it or rethrow it, never
both. Doing both causes duplicate log entries and makes debugging harder.

```kotlin
// ✗ Bad — logs AND rethrows (duplicate noise)
fun processOrder(id: String) {
    try {
        chargeCard(id)
    } catch (e: PaymentException) {
        logger.error("failed to charge card", e)
        throw IllegalStateException("charging card failed", e)
    }
}

// ✓ Good — rethrow with context, let the caller decide
fun processOrder(id: String) {
    try {
        chargeCard(id)
    } catch (e: PaymentException) {
        throw IllegalStateException("charging card failed", e)
    }
}

// ✓ Good — handle at the top level (HTTP boundary, main, etc.)
fun processOrder(id: String): Order {
    ...
}

// in the StatusPages handler:
exception<Exception> { call, cause ->
    logger.error("request failed: method={}, path={}", call.request.httpMethod, call.request.path, cause)
    call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "internal error"))
}
```

## Catch Specifics, Not Everything

```kotlin
// ✗ Bad — catches bugs, OOM, cancellation alike
try { risky() } catch (e: Throwable) { logger.warn("ignored", e) }

// ✗ Bad — empty catch = silent failure
try { risky() } catch (e: Exception) { }

// ✓ Good — catch what you can actually handle
try {
    parse(raw)
} catch (e: NumberFormatException) {
    throw IllegalArgumentException("parse PORT \"$raw\": not a number", e)
}
```

If you must catch broadly (e.g., at a plugin boundary that must not crash the
server), rethrow `CancellationException` and leave a comment stating why the
broad catch is safe.

## Coroutines

- An unhandled exception in a child coroutine cancels its parent scope — that
  is the design; do not fight it with empty catches.
- `CoroutineExceptionHandler` belongs only at root scopes (e.g., `main`), never
  in library or request-handling code.
- Never swallow `CancellationException`: it is how structured concurrency stops
  work.

```kotlin
// ✗ Bad — cancellation lost, the coroutine keeps running after scope cancel
try { withTimeout(1.seconds) { work() } } catch (e: Exception) { log("failed") }

// ✓ Good — timeout handled, cancellation still propagates
try {
    withTimeout(1.seconds) { work() }
} catch (e: TimeoutCancellationException) {
    log.warn("work timed out")
}
```

For "recover or default" on a cancellable operation, use the coroutine APIs:

```kotlin
val value = runCancellable { risky() }  // or: coroutineScope { ... }
    .catch { if (it is CancellationException) throw it; emit(default) }
```

## Panic/Recover Analog: Uncaught Exceptions

The JVM has no `recover`; an uncaught exception on a thread invokes the
thread's `UncaughtExceptionHandler`. For request handling, install a central
StatusPages `exception` handler instead of wrapping every route in
`try/catch` — one place maps every unexpected exception to a 500 and logs it
once.

## Logging Exceptions with SLF4J

Use parameterized messages. Keep the message stable and put variable data in
placeholders; pass the exception as the **last** argument so it is rendered as
a stack trace, not a string.

```kotlin
logger.error("request failed: method={}, path={}, request_id={}",
    call.request.httpMethod, call.request.path, requestId, cause)
```

Guidelines:

- Log at the boundary where the exception is handled, not at every layer.
- Use levels deliberately: `DEBUG` for diagnostics, `INFO` for normal events,
  `WARN` for recoverable problems, `ERROR` for failed operations.
- Never log secrets, tokens, passwords, or PII.
- Do not put high-cardinality values into the stable message; pass them as
  parameters.
- Translate internal exceptions into user-facing messages at the transport
  boundary; log the technical detail separately.
