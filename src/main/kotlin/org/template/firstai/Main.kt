package org.template.firstai

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import org.slf4j.LoggerFactory
import org.template.firstai.commercial.NearestVenuesService
import org.template.firstai.config.Config
import org.template.firstai.infrastructure.postgis.PostgisVenueRepository
import org.template.firstai.transport.http.configureRouting
import kotlin.system.exitProcess

private val logger = LoggerFactory.getLogger("org.template.firstai.Main")

fun main() {
    val cfg =
        try {
            Config.load()
        } catch (e: IllegalArgumentException) {
            logger.error("application failed: {}", e.message)
            exitProcess(1)
        }

    val dataSource =
        HikariDataSource(
            HikariConfig().apply {
                jdbcUrl = cfg.dbUrl
                username = cfg.dbUser
                password = cfg.dbPassword
                maximumPoolSize = cfg.dbPoolSize
            },
        )
    val service = NearestVenuesService(PostgisVenueRepository(dataSource))

    val server =
        embeddedServer(Netty, port = cfg.port) {
            configureRouting(service)
        }

    Runtime.getRuntime().addShutdownHook(
        Thread {
            logger.info("shutdown signal received")
            try {
                server.stop(
                    gracePeriodMillis = cfg.shutdownGracePeriod.toMillis(),
                    timeoutMillis = cfg.shutdownTimeout.toMillis(),
                )
                logger.info("http server stopped")
                dataSource.close()
            } catch (e: Exception) {
                logger.error("shutdown http server failed: {}", e.message, e)
            }
        },
    )

    logger.info("http server starting: port={}", cfg.port)
    try {
        server.start(wait = true)
    } catch (e: Exception) {
        logger.error("application failed: {}", e.message, e)
        exitProcess(1)
    }
}
