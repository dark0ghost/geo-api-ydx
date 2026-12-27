package org.template.firstai.transport.http

import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.Json
import org.template.firstai.commercial.CommercialVenue
import org.template.firstai.commercial.FakeVenueRepository
import org.template.firstai.commercial.NearestVenuesService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RouterTest {
    private val json = Json.Default

    private fun serviceWithVenues(count: Int): NearestVenuesService =
        NearestVenuesService(
            FakeVenueRepository(
                (1..count).map { id ->
                    CommercialVenue(
                        id = id.toLong(),
                        name = "venue-$id",
                        lat = 0.0,
                        lng = id.toDouble() / 1000.0,
                    )
                },
            ),
        )

    @Test
    fun `healthz responds with ok`() =
        testApplication {
            application { configureRouting(serviceWithVenues(0)) }

            val response = client.get("/healthz")

            assertEquals(HttpStatusCode.OK, response.status)
            assertEquals("""{"status":"ok"}""", response.bodyAsText())
            assertTrue(
                (response.headers["Content-Type"] ?: "").startsWith("application/json"),
                "Content-Type = ${response.headers["Content-Type"]}, want application/json",
            )
        }

    @Test
    fun `wrong method on healthz is method not allowed`() =
        testApplication {
            application { configureRouting(serviceWithVenues(0)) }

            val response = client.post("/healthz")

            assertEquals(HttpStatusCode.MethodNotAllowed, response.status)
        }

    @Test
    fun `unknown path is not found`() =
        testApplication {
            application { configureRouting(serviceWithVenues(0)) }

            val response = client.get("/missing")

            assertEquals(HttpStatusCode.NotFound, response.status)
        }

    @Test
    fun `nearest returns exactly 100 venues sorted by distance`() =
        testApplication {
            application { configureRouting(serviceWithVenues(120)) }

            val response = client.get("/api/v1/commercial-venues/nearest?lat=0&lng=0")
            val body = json.decodeFromString<NearestResponse>(response.bodyAsText())

            assertEquals(HttpStatusCode.OK, response.status)
            assertTrue(
                (response.headers["Content-Type"] ?: "").startsWith("application/json"),
                "Content-Type = ${response.headers["Content-Type"]}, want application/json",
            )
            assertEquals(100, body.items.size)
            assertEquals((1L..100L).toList(), body.items.map { it.id })
            assertEquals(body.items.map { it.distance }.sorted(), body.items.map { it.distance })
            assertTrue(body.items.all { it.distance >= 0 && it.id >= 1 && it.name.isNotEmpty() })
        }

    private data class InvalidCase(
        val name: String,
        val url: String,
        val wantParams: List<String>,
    )

    @Test
    fun `nearest rejects invalid coordinates with problem+json`() {
        val cases =
            listOf(
                InvalidCase("missing lat", "/api/v1/commercial-venues/nearest?lng=0", listOf("lat")),
                InvalidCase("lat out of range", "/api/v1/commercial-venues/nearest?lat=91&lng=0", listOf("lat")),
                InvalidCase("lng not a number", "/api/v1/commercial-venues/nearest?lat=0&lng=abc", listOf("lng")),
                InvalidCase("lat NaN", "/api/v1/commercial-venues/nearest?lat=NaN&lng=0", listOf("lat")),
                InvalidCase("both missing", "/api/v1/commercial-venues/nearest", listOf("lat", "lng")),
            )

        for (case in cases) {
            testApplication {
                application { configureRouting(serviceWithVenues(0)) }

                val response = client.get(case.url)
                val body = json.decodeFromString<ValidationErrorProblem>(response.bodyAsText())

                assertEquals(HttpStatusCode.BadRequest, response.status, case.name)
                assertTrue(
                    (response.headers["Content-Type"] ?: "").startsWith("application/problem+json"),
                    "${case.name}: Content-Type = ${response.headers["Content-Type"]}, want application/problem+json",
                )
                assertEquals(400, body.status, case.name)
                assertEquals(case.wantParams, body.errors.map { it.param }, case.name)
            }
        }
    }

    @Test
    fun `nearest returns problem+json 500 without internal details`() =
        testApplication {
            application {
                configureRouting(
                    NearestVenuesService(
                        FakeVenueRepository(failure = IllegalStateException("secret-db-detail")),
                    ),
                )
            }

            val response = client.get("/api/v1/commercial-venues/nearest?lat=0&lng=0")
            val bodyText = response.bodyAsText()

            assertEquals(HttpStatusCode.InternalServerError, response.status)
            assertTrue(
                (response.headers["Content-Type"] ?: "").startsWith("application/problem+json"),
                "Content-Type = ${response.headers["Content-Type"]}, want application/problem+json",
            )
            assertFalse(bodyText.contains("secret-db-detail"), "500 body leaked internal detail: $bodyText")
            assertEquals(500, json.decodeFromString<Problem>(bodyText).status)
        }
}
