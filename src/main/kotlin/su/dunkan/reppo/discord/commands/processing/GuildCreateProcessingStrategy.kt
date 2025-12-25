package su.dunkan.reppo.discord.commands.processing

import dev.kord.core.event.guild.GuildCreateEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single
import su.dunkan.reppo.config.ApplicationConfig
import su.dunkan.reppo.discord.commands.registration.CommandRegistrar

private val logger = KotlinLogging.logger { }

/**
 * GuildCreateProcessingStrategy handles Discord guild create events.
 *
 * This strategy automatically registers slash commands when the bot joins a guild.
 */
@Single
class GuildCreateProcessingStrategy(
    private val discordProperties: ApplicationConfig.ApplicationProperties,
    private val commandRegistrar: CommandRegistrar
) : ProcessingStrategy<GuildCreateEvent> {

    override fun canHandle(event: GuildCreateEvent): Boolean {
        // This strategy handles all guild create events
        return true
    }

    override suspend fun process(event: GuildCreateEvent) {
        logger.info { "Bot joined guild: ${event.guild.name} (ID: ${event.guild.id})" }

        // Check if command registration is enabled
        if (discordProperties.initCommands == true) {
            logger.debug { "Registering slash commands for guild: ${event.guild.id}" }
            commandRegistrar.registerCommands(event.kord, event.guild.id)
        } else {
            logger.debug { "Command registration disabled (discord.init-commands=false). Skipping registration for guild: ${event.guild.id}" }
        }
    }
}