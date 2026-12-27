package org.template.firstai.transport.http

import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory
import org.template.firstai.commercial.NearestVenuesService

private val logger = LoggerFactory.getLogger("org.template.firstai.transport.http.Router")
private val json = Json.Default

private const val HEALTHZ_BODY = """{"status":"ok"}"""
private const val LAT_MIN = -90.0
private const val LAT_MAX = 90.0
private const val LNG_MIN = -180.0
private const val LNG_MAX = 180.0

/** Carries query-parameter validation failures to the single error-mapping place below. */
private class ValidationException(
    val errors: List<ParamError>,
) : Exception("validation failed: ${errors.joinToString { it.param }}")

/** Configures the application routes. */
fun Application.configureRouting(service: NearestVenuesService) {
    install(ContentNegotiation) {
        json(json)
    }
    install(StatusPages) {
        exception<ValidationException> { call, cause ->
            call.respondText(
                json.encodeToString(ValidationErrorProblem(errors = cause.errors)),
                ContentType("application", "problem+json"),
                HttpStatusCode.BadRequest,
            )
        }
        // Outermost boundary: log once, respond without internal details.
        exception<Throwable> { call, cause ->
            if (cause is CancellationException) throw cause
            logger.error("unhandled error", cause)
            call.respondText(
                json.encodeToString(Problem()),
                ContentType("application", "problem+json"),
                HttpStatusCode.InternalServerError,
            )
        }
    }
    routing {
        get("/healthz") {
            call.respondText(HEALTHZ_BODY, ContentType.Application.Json)
        }
        get("/api/v1/commercial-venues/nearest") {
            val lat = coordinateParam(call.request.queryParameters["lat"], "lat", LAT_MIN, LAT_MAX)
            val lng = coordinateParam(call.request.queryParameters["lng"], "lng", LNG_MIN, LNG_MAX)
            val errors = listOfNotNull(lat.error, lng.error)
            if (errors.isNotEmpty()) throw ValidationException(errors)

            val venues = service.nearest(checkNotNull(lat.value), checkNotNull(lng.value))
            call.respond(NearestResponse(venues.map(CommercialVenueDto::from)))
        }
    }
}

private data class CoordinateParse(
    val value: Double?,
    val error: ParamError?,
)

private fun coordinateParam(
    raw: String?,
    name: String,
    min: Double,
    max: Double,
): CoordinateParse {
    if (raw == null) return CoordinateParse(null, ParamError(name, "is required"))
    val parsed = raw.toDoubleOrNull()
    if (parsed == null || !parsed.isFinite()) {
        return CoordinateParse(null, ParamError(name, "must be a number"))
    }
    if (parsed !in min..max) {
        return CoordinateParse(null, ParamError(name, "must be between ${formatBound(min)} and ${formatBound(max)}"))
    }
    return CoordinateParse(parsed, null)
}

private fun formatBound(value: Double): String = value.toInt().toString()
