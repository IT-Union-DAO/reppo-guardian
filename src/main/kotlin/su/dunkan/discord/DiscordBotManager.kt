package su.dunkan.discord

import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan.config.ApplicationConfiguration

private val logger = KotlinLogging.logger {}

/**
 * Manages Discord bot lifecycle and coordinates with other systems.
 * Integrates with configuration management.
 * Updated to use dependency injection and configuration management.
 */
class DiscordBotManager(
    private val discordBot: DiscordBot,
    private val configuration: ApplicationConfiguration
) {
    /**
     * Initializes and starts the Discord bot.
     */
    suspend fun start() {
        try {
            logger.info { "Starting Discord bot manager..." }
            discordBot.start()
            logger.info { "Discord bot manager started successfully" }
        } catch (e: Exception) {
            logger.error(e) { "Failed to start Discord bot manager: ${e.message}" }
            throw e
        }
    }

}