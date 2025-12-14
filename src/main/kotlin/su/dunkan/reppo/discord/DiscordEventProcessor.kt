package su.dunkan.reppo.discord

import dev.kord.core.Kord
import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import dev.kord.core.on
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.server.application.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.annotation.Single
import su.dunkan.reppo.discord.command.SlashCommandChain

private val logger = KotlinLogging.logger { }

/**
 * DiscordEventProcessor manages the lifecycle of the Discord bot and event listeners.
 *
 * This is a singleton component (@Single scope) that:
 * - Initializes the Kord Discord client on startup
 * - Registers event listeners for Discord events (slash commands, etc.)
 * - Manages graceful shutdown of the Discord connection
 *
 * The processor is instantiated by Koin during application startup.
 * Initialize it by calling [initialize] from the Application module with the Ktor Application context.
 */
@Single
class DiscordEventProcessor(
    private val slashCommandChain: SlashCommandChain,
) {
    private var kordClient: Kord? = null
    private var appMonitor: ApplicationEnvironment? = null
    private val processorScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    /**
     * Initializes the Discord event processor with the Ktor Application context.
     *
     * This method should be called from the Application module with the current application instance.
     * It reads the Discord bot token from application.yaml configuration and sets up event listeners.
     *
     * @param app The Ktor Application instance
     */
    fun initialize(app: Application) {
        appMonitor = app.environment
        initializeDiscordConnection(app)
        registerShutdownHook(app)
    }

    /**
     * Initializes the Kord Discord client and registers event listeners.
     *
     * Reads the Discord bot token from application.yaml configuration.
     * If the token is missing or empty, logs a warning and does not initialize.
     *
     * @param app The Ktor Application instance to read configuration from
     */
    private fun initializeDiscordConnection(app: Application) {
        val config = app.environment.config
        val token = config.propertyOrNull("discord.token")?.getString()

        if (token.isNullOrBlank()) {
            logger.warn { "Discord bot token not configured. Event processor will not initialize." }
            return
        }

        try {
            logger.info { "Initializing Discord event processor..." }
            processorScope.launch {
                try {
                    // Create and initialize the Kord client
                    val kord = Kord(token)
                    kordClient = kord

                    // Register slash command event listener
                    kord.on<ChatInputCommandInteractionCreateEvent> {
                        logger.debug { "Received slash command event: ${this.interaction.command.rootName}" }
                        try {
                            slashCommandChain.processCommand(this)
                        } catch (e: Exception) {
                            logger.error(e) { "Error processing slash command" }
                        }
                    }

                    logger.info { "Discord event listeners registered. Starting client..." }
                    kord.login()
                } catch (e: Exception) {
                    logger.error(e) { "Failed to initialize Discord event processor" }
                    kordClient = null
                }
            }
        } catch (e: Exception) {
            logger.error(e) { "Error during Discord event processor initialization" }
        }
    }

    /**
     * Registers a shutdown hook to gracefully disconnect the Discord client
     * when the application stops.
     *
     * @param app The Ktor Application instance to register the hook with
     */
    private fun registerShutdownHook(app: Application) {
        app.environment.monitor.subscribe(ApplicationStopping) {
            logger.info { "Application stopping. Shutting down Discord event processor..." }
            processorScope.launch {
                try {
                    kordClient?.logout()
                    logger.info { "Discord client disconnected gracefully" }
                } catch (e: Exception) {
                    logger.error(e) { "Error disconnecting Discord client" }
                }
            }
        }
    }
}
