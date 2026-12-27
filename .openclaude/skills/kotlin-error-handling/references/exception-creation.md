# Exception Creation

## Exceptions, Not Error Values

Kotlin has no multi-value returns like Go's `(T, error)`: a failing operation
throws, and the compiler cannot force callers to catch it. This makes the
choice of exception type the contract — so make it precise.

```kotlin
// ✗ Bad — vague type, message used as the only signal
throw RuntimeException("user $id not found")

// ✗ Bad — catching everything to "be safe"
try { doWork() } catch (e: Exception) { }

// ✓ Good — a precise type callers can match on
throw UserError.NotFound(id)
```

## Message Conventions

Exception messages MUST be lowercase, without trailing punctuation, and should
not duplicate context that a wrapper will add.

```kotlin
// ✗ Bad — capitalized, punctuation, redundant prefix
throw IllegalArgumentException("UserService: failed to fetch user!")

// ✓ Good — lowercase, no punctuation, concise
throw IllegalArgumentException("port must be in 1..65535, got $raw")
```

When exceptions are wrapped through multiple layers, each layer adds its own
prefix to the message and keeps the original as `cause`, producing a chain:

```
creating order -> charging card -> connecting to payment gateway -> connection refused
```

## Creating Domain Errors

### Sealed hierarchies — expected domain failures

Use a sealed class when callers need to `when` over all failure cases
exhaustively:

```kotlin
sealed class UserError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class NotFound(val id: String) : UserError("user not found: $id")
    class Validation(val field: String, val problem: String) :
        UserError("validation failed on ${field}: ${problem}")
}
```

### Standard exceptions — programming and usage errors

| Situation | Exception | Example |
| --- | --- | --- |
| Caller needs to match a domain condition | Sealed `DomainError` subclass | `UserError.NotFound(id)` |
| Argument from another layer is invalid | `IllegalArgumentException` via `require` | `require(port in 1..65535)` |
| Object is in the wrong state | `IllegalStateException` via `check` | `check(initialized) { "client not initialized" }` |
| Operation is unsupported | `UnsupportedOperationException` | `throw UnsupportedOperationException("read-only store")` |
| Failure is purely informational, not matched on | Wrapping exception with `cause` | `IllegalStateException("connecting to db", e)` |

### `require` / `check` — validation without ceremony

```kotlin
fun Config(rawPort: String?) {
    val port = rawPort?.toIntOrNull()
        ?: throw IllegalArgumentException("parse PORT \"$rawPort\": not a number")
    require(port in 1..65535) { "validate PORT \"$rawPort\": must be between 1 and 65535" }
}
```

`require` throws `IllegalArgumentException`, `check` throws
`IllegalStateException` — both take a lazy lambda for the message, so string
building only happens on failure.

### Custom types that carry structured data

When callers need data out of the failure (a field name, an id), define
properties on the exception class — they survive the throw/catch round trip,
unlike message text:

```kotlin
class ValidationError(val field: String, val problem: String) :
    IllegalArgumentException("validation failed on ${field}: ${problem}")
```

## Low-Cardinality Messages

APM and log aggregation tools group events by message or exception
fingerprint. When the stable message contains variable data, every unique
combination can create a separate group — dashboards become noisy and alerting
breaks.

```kotlin
// ✗ Bad at the log boundary — each file/line combo can create a unique group
logger.error("error in $path at line $line of the csv", e)

// ✓ Good — stable message, variable data as parameters
logger.error("csv parsing failed", e)  // context via structured arguments
logger.error("csv parsing failed: path={}, line={}", path, line, e)
```
