package org.template.firstai.config

import java.time.Duration

private const val DEFAULT_PORT = 8080
private const val DEFAULT_DB_URL = "jdbc:postgresql://localhost:5432/commercial"
private const val DEFAULT_DB_USER = "app"
private const val DEFAULT_DB_PASSWORD = "app"
private const val DEFAULT_DB_POOL_SIZE = 20
private val DEFAULT_SHUTDOWN_GRACE_PERIOD: Duration = Duration.ofSeconds(1)
private val DEFAULT_SHUTDOWN_TIMEOUT: Duration = Duration.ofSeconds(10)

/**
 * Config holds the application settings loaded from the environment.
 *
 * Duration variables accept Go-style values: `500ms`, `10s`, `2m`, `1h`.
 */
data class Config(
    val port: Int,
    val shutdownGracePeriod: Duration,
    val shutdownTimeout: Duration,
    val dbUrl: String = DEFAULT_DB_URL,
    val dbUser: String = DEFAULT_DB_USER,
    val dbPassword: String = DEFAULT_DB_PASSWORD,
    val dbPoolSize: Int = DEFAULT_DB_POOL_SIZE,
) {
    companion object {
        /**
         * Load reads configuration from environment variables and applies defaults.
         * Invalid or out-of-range values throw [IllegalArgumentException] at startup.
         */
        fun load(lookup: (key: String) -> String? = System::getenv): Config {
            val port =
                lookup("PORT")
                    ?.let { raw ->
                        val parsed =
                            raw.toIntOrNull()
                                ?: throw IllegalArgumentException("parse PORT \"$raw\": not a number")
                        require(parsed in 1..65535) {
                            "validate PORT \"$raw\": must be between 1 and 65535"
                        }
                        parsed
                    }
                    ?: DEFAULT_PORT

            val shutdownGracePeriod = duration(lookup, "HTTP_SHUTDOWN_GRACE_PERIOD", DEFAULT_SHUTDOWN_GRACE_PERIOD)
            val shutdownTimeout = duration(lookup, "HTTP_SHUTDOWN_TIMEOUT", DEFAULT_SHUTDOWN_TIMEOUT)

            val dbPoolSize =
                lookup("DB_POOL_SIZE")
                    ?.let { raw ->
                        val parsed =
                            raw.toIntOrNull()
                                ?: throw IllegalArgumentException("parse DB_POOL_SIZE \"$raw\": not a number")
                        require(parsed in 1..1024) {
                            "validate DB_POOL_SIZE \"$raw\": must be between 1 and 1024"
                        }
                        parsed
                    }
                    ?: DEFAULT_DB_POOL_SIZE

            return Config(
                port = port,
                shutdownGracePeriod = shutdownGracePeriod,
                shutdownTimeout = shutdownTimeout,
                dbUrl = lookup("DB_URL") ?: DEFAULT_DB_URL,
                dbUser = lookup("DB_USER") ?: DEFAULT_DB_USER,
                dbPassword = lookup("DB_PASSWORD") ?: DEFAULT_DB_PASSWORD,
                dbPoolSize = dbPoolSize,
            )
        }

        private fun duration(
            lookup: (key: String) -> String?,
            key: String,
            fallback: Duration,
        ): Duration {
            val raw = lookup(key) ?: return fallback
            val parsed = parseDuration(key, raw)
            require(!parsed.isZero && !parsed.isNegative) {
                "validate $key \"$raw\": must be positive"
            }
            return parsed
        }

        private fun parseDuration(
            key: String,
            raw: String,
        ): Duration {
            val match =
                Regex("""^(\d+)(ms|s|m|h)$""").find(raw)
                    ?: throw IllegalArgumentException("parse $key \"$raw\": not a duration")
            val (number, unit) = match.destructured
            val value = number.toLong()
            return when (unit) {
                "ms" -> Duration.ofMillis(value)
                "s" -> Duration.ofSeconds(value)
                "m" -> Duration.ofMinutes(value)
                "h" -> Duration.ofHours(value)
                else -> throw IllegalArgumentException("parse $key \"$raw\": unknown unit \"$unit\"")
            }
        }
    }
}
