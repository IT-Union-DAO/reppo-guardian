package su.dunkan

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.server.application.*
import org.koin.ktor.ext.koin
import org.koin.ktor.ext.koin.get
import su.dunkan.config.ApplicationConfiguration
import su.dunkan.database.DatabaseInitializer
import su.dunkan.di.ApplicationLifecycleManager
import su.dunkan.discord.DiscordBot
import su.dunkan.discord.DiscordBotManager
import su.dunkan.llm.KoogLLMClassifier
import su.dunkan.llm.MessageClassifierInterface
import su.dunkan.shadow.ShadowCopyManager
import su.dunkan.logging.JsonlLogger
import su.dunkan.verification.VerificationManager
import kotlinx.coroutines.runBlocking

private val logger = KotlinLogging.logger {}

fun main(args: Array<String>): Unit = io.ktor.server.netty.EngineMain.main(args)

fun Application.module() {
    // Install Koin modules
    installKoinModules()
    
    // Configure Ktor
    configureSerialization()
    configureRouting()
    
    // Initialize application components
    initializeApplication()
}

/**
 * Installs all Koin dependency injection modules.
 */
private fun Application.installKoinModules() {
    logger.info { "Installing Koin dependency injection modules" }
    
    koin {
        modules(
            su.dunkan.di.applicationModule,
            su.dunkan.di.databaseModule,
            su.dunkan.di.configurationModule,
            su.dunkan.di.exceptionHandlingModule
        )
    }
}

/**
 * Initializes application components using dependency injection.
 */
private fun Application.initializeApplication() {
    logger.info { "Initializing application components" }
    
    try {
        // Get dependencies from Koin
        val lifecycleManager = get<ApplicationLifecycleManager>()
        val configuration = get<ApplicationConfiguration>()
        val databaseInitializer = get<DatabaseInitializer>()
        
        // Initialize application lifecycle
        lifecycleManager.initialize(this)
        
        // Validate configuration
        val summary = configuration.getConfigurationSummary()
        if (!summary.isProductionReady) {
            logger.warn { 
                "Configuration not production ready: " +
                "discord=${summary.discordReady}, " +
                "llm=${summary.llmReady}, " +
                "logging=${summary.loggingReady}, " +
                "database=${summary.databaseReady}" 
            }
        } else {
            logger.info { "Configuration validation passed" }
        }
        
        // Initialize Discord bot and related components
        initializeDiscordComponents()
        
        logger.info { "Application initialization completed successfully" }
        
    } catch (e: Exception) {
        logger.error(e) { "Application initialization failed" }
        throw e
    }
}

/**
 * Initializes Discord bot and related components.
 */
private fun Application.initializeDiscordComponents() {
    logger.info { "Initializing Discord components" }
    
    try {
        // Get dependencies from Koin
        val configuration = get<ApplicationConfiguration>()
        val llmClassifier = get<MessageClassifierInterface>()
        
        // Create managers with injected dependencies
        val shadowCopyManager = ShadowCopyManager(configuration)
        val jsonlLogger = JsonlLogger(configuration)
        val configurationRepository = get<su.dunkan.database.ConfigurationRepository>()
        val verificationManager = VerificationManager(jsonlLogger, configuration, configurationRepository)
        
        // Create Discord bot with injected configuration
        val discordBot = DiscordBot(
            token = configuration.discord.bot.token,
            shadowCopyChannelId = configuration.discord.bot.shadowCopyChannelId,
            llmClassifier = llmClassifier,
            shadowCopyManager = shadowCopyManager,
            jsonlLogger = jsonlLogger,
            verificationManager = verificationManager,
            configuration = configuration
        )
        
        // Create bot manager
        val botManager = DiscordBotManager(discordBot, configuration)
        
        // Register channel registration command
        val channelValidator = su.dunkan.validation.ChannelValidator(discordBot.kord)
        val channelCommand = su.dunkan.commands.ChannelRegistrationCommand(
            kord = discordBot.kord,
            configuration = configuration,
            shadowCopyManager = shadowCopyManager,
            channelValidator = channelValidator,
            configurationRepository = configurationRepository
        )
        // Run in coroutine since registerCommand is suspend
        runBlocking {
            channelCommand.registerCommand()
        }
        
        // Start bot in a separate coroutine to avoid blocking the server
        environment.monitor.subscribe(ApplicationStarted) {
            logger.info { "Starting Discord bot after server startup" }
            runBlocking {
                try {
                    botManager.start()
                } catch (e: Exception) {
                    logger.error(e) { "Failed to start Discord bot" }
                }
            }
        }
        
        // Register shutdown hook
        environment.monitor.subscribe(ApplicationStopping) {
            logger.info { "Stopping Discord bot" }
            botManager.stop()
        }
        
        logger.info { "Discord components initialized successfully" }
        
    } catch (e: Exception) {
        logger.error(e) { "Failed to initialize Discord components" }
        throw e
    }
}
