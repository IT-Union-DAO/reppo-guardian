package su.dunkan.discord

import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan.config.SettingsManager

private val logger = KotlinLogging.logger {}

/**
 * Manages Discord bot lifecycle and coordinates with other systems.
 * Integrates with persistent settings for configuration management.
 */
class DiscordBotManager(
    private val discordBot: DiscordBot,
    private val settingsManager: SettingsManager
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

//    /**
//     * Stops the Discord bot gracefully.
//     */
//    suspend fun stop() {
//        try {
//            logger.info { "Stopping Discord bot manager..." }
//            discordBot.stop()
//            logger.info { "Discord bot manager stopped" }
//        } catch (e: Exception) {
//            logger.error(e) { "Error stopping Discord bot manager: ${e.message}" }
//        }
//    }
}