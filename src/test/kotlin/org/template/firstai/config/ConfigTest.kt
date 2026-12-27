package org.template.firstai.config

import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ConfigTest {
    private data class Case(
        val name: String,
        val env: Map<String, String> = emptyMap(),
        val want: Config? = null,
        val wantErrPart: String? = null,
    )

    @Test
    fun `load applies defaults, overrides, and rejects invalid values`() {
        val cases =
            listOf(
                Case(
                    name = "defaults",
                    want =
                        Config(
                            port = 8080,
                            shutdownGracePeriod = Duration.ofSeconds(1),
                            shutdownTimeout = Duration.ofSeconds(10),
                        ),
                ),
                Case(
                    name = "overrides",
                    env =
                        mapOf(
                            "PORT" to "9090",
                            "HTTP_SHUTDOWN_GRACE_PERIOD" to "500ms",
                            "HTTP_SHUTDOWN_TIMEOUT" to "5s",
                        ),
                    want =
                        Config(
                            port = 9090,
                            shutdownGracePeriod = Duration.ofMillis(500),
                            shutdownTimeout = Duration.ofSeconds(5),
                        ),
                ),
                Case(
                    name = "db overrides",
                    env =
                        mapOf(
                            "DB_URL" to "jdbc:postgresql://db:5432/commercial",
                            "DB_USER" to "svc",
                            "DB_PASSWORD" to "secret",
                            "DB_POOL_SIZE" to "50",
                        ),
                    want =
                        Config(
                            port = 8080,
                            shutdownGracePeriod = Duration.ofSeconds(1),
                            shutdownTimeout = Duration.ofSeconds(10),
                            dbUrl = "jdbc:postgresql://db:5432/commercial",
                            dbUser = "svc",
                            dbPassword = "secret",
                            dbPoolSize = 50,
                        ),
                ),
                Case(name = "invalid port", env = mapOf("PORT" to "not-a-number"), wantErrPart = "parse PORT"),
                Case(name = "port out of range", env = mapOf("PORT" to "70000"), wantErrPart = "validate PORT"),
                Case(
                    name = "invalid duration",
                    env = mapOf("HTTP_SHUTDOWN_TIMEOUT" to "soon"),
                    wantErrPart = "parse HTTP_SHUTDOWN_TIMEOUT",
                ),
                Case(
                    name = "non-positive duration",
                    env = mapOf("HTTP_SHUTDOWN_GRACE_PERIOD" to "0s"),
                    wantErrPart = "validate HTTP_SHUTDOWN_GRACE_PERIOD",
                ),
            )

        for (case in cases) {
            val lookup = { key: String -> case.env[key] }

            if (case.wantErrPart != null) {
                val error = assertFailsWith<IllegalArgumentException> { Config.load(lookup) }
                assertTrue(
                    error.message!!.contains(case.wantErrPart),
                    "${case.name}: message = ${error.message}, want it to contain \"${case.wantErrPart}\"",
                )
                continue
            }

            assertEquals(case.want, Config.load(lookup), case.name)
        }
    }

    @Test
    fun `load throws IllegalArgumentException on invalid input`() {
        val env = mapOf("PORT" to "0")

        val error = assertFailsWith<IllegalArgumentException> { Config.load { key -> env[key] } }

        assertTrue(error.message!!.contains("validate PORT"))
    }
}
