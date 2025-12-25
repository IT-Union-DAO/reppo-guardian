package su.dunkan.reppo

import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import org.koin.ktor.ext.get
import su.dunkan.reppo.config.EnvironmentConfig
import java.lang.management.ManagementFactory
import java.util.concurrent.atomic.AtomicBoolean

// Global flag to indicate if the application is ready
val isApplicationReady = AtomicBoolean(false)

fun Application.configureSerialization() {
    install(ContentNegotiation) {
        json()
    }
    routing {
        get("/") {
            call.respondText("Hello World!")
        }
        get("/json") {
            call.respond(mapOf("hello" to "world"))
        }
        // Health check endpoint with detailed information
        get("/health") {
            val environmentConfig = call.application.get<EnvironmentConfig>()
            
            val runtime = Runtime.getRuntime()
            val memoryMXBean = ManagementFactory.getMemoryMXBean()
            
            val healthInfo = mapOf<String, Any>(
                "status" to "healthy",
                "timestamp" to System.currentTimeMillis(),
                "version" to (this@configureSerialization.environment.config.propertyOrNull("ktor.version")?.getString() ?: "unknown"),
                "memory" to mapOf<String, Any>(
                    "heapUsedMB" to (memoryMXBean.heapMemoryUsage.used / (1024 * 1024)).toInt(),
                    "heapMaxMB" to (memoryMXBean.heapMemoryUsage.max / (1024 * 1024)).toInt(),
                    "heapCommittedMB" to (memoryMXBean.heapMemoryUsage.committed / (1024 * 1024)).toInt(),
                    "nonHeapUsedMB" to (memoryMXBean.nonHeapMemoryUsage.used / (1024 * 1024)).toInt()
                ),
                "runtime" to mapOf<String, Any>(
                    "availableProcessors" to runtime.availableProcessors(),
                    "freeMemoryMB" to (runtime.freeMemory() / (1024 * 1024)).toInt(),
                    "totalMemoryMB" to (runtime.totalMemory() / (1024 * 1024)).toInt(),
                    "maxMemoryMB" to (runtime.maxMemory() / (1024 * 1024)).toInt()
                ),
                "environment" to mapOf<String, Any>(
                    "discordBotConfigured" to (!environmentConfig?.discordBotToken.isNullOrBlank()),
                    "openRouterConfigured" to (!environmentConfig?.openRouterApiKey.isNullOrBlank()),
                    "encryptionKeyConfigured" to (!environmentConfig?.settingsEncryptionKey.isNullOrBlank())
                )
            )
            call.respond(healthInfo)
        }
        // Readiness probe endpoint
        get("/ready") {
            if (isApplicationReady.get()) {
                call.respond(mapOf("status" to "ready", "timestamp" to System.currentTimeMillis()))
            } else {
                call.respond(
                    io.ktor.http.HttpStatusCode.ServiceUnavailable,
                    mapOf("status" to "not ready", "timestamp" to System.currentTimeMillis())
                )
            }
        }
    }
}
