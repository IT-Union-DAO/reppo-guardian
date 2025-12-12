package su.dunkan.reppo

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.server.application.*
import io.ktor.server.netty.*
import org.jetbrains.exposed.v1.jdbc.Database
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.KoinApplication
import org.koin.core.annotation.Module
import org.koin.dsl.includes
import org.koin.ksp.generated.koinConfiguration
import org.koin.ktor.ext.inject
import org.koin.ktor.plugin.Koin
import org.koin.logger.slf4jLogger
import su.dunkan.su.dunkan.reppo.configureSerialization


@Module
@ComponentScan("su.dunkan.reppo**")
@Configuration
class AppModule

@KoinApplication(modules = [AppModule::class])
object KoinUserApplication

private val logger = KotlinLogging.logger {}

fun main(args: Array<String>) = EngineMain.main(args);
//fun main(args: Array<String>) = runBlocking {
//    try {
//        logger.info { "Starting application with Koin dependency injection..." }
//
//        // Initialize database first (before Koin)
//        logger.info { "Initializing database..." }
//        Database.connect()
//        Database.runMigrations()
//        logger.info { "Database initialized successfully" }
//
//        // Start Koin with application module
//        logger.info { "Starting Koin dependency injection..." }
//        val koinApplication = org.koin.core.context.startKoin {
//            modules(appModule)
//            logger(org.koin.core.logger.Level.INFO)
//        }
//
//        // Get configuration provider to validate config
//        val configurationProvider = koinApplication.koin.get<ConfigurationProvider>()
//        val appConfig = configurationProvider.loadConfig()
//
//        // Validate configuration
//        if (!configurationProvider.validateConfig(appConfig)) {
//            logger.error { "Configuration validation failed. Please check environment variables." }
//            return@runBlocking
//        }
//
//        logger.info { "Configuration loaded and validated successfully" }
//
//        // Get Discord bot manager from Koin and start it
//        val botManager = koinApplication.koin.get<DiscordBotManager>()
//        logger.info { "Starting Discord bot manager..." }
//        botManager.start()
//
//        // Keep the application running
//        logger.info { "Application started successfully. Press Ctrl+C to stop." }
//
//    } catch (e: Exception) {
//        logger.error(e) { "Application failed to start: ${e.message}" }
//    }
//}

fun Application.module() {
    // Install Koin for Ktor (if using Ktor web server features)
    install(Koin) {
        slf4jLogger()
        includes(KoinUserApplication.koinConfiguration())
    }

    val db by inject<Database>()
    db.dialect
    configureSerialization()
//    configureRouting()
}
