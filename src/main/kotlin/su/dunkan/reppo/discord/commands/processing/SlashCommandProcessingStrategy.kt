package su.dunkan.reppo.discord.commands.processing

import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single
import su.dunkan.reppo.discord.commands.registration.handlers.slash.SlashCommandChain

private val logger = KotlinLogging.logger { }

/**
 * SlashCommandProcessingStrategy handles Discord slash command events.
 *
 * This strategy routes slash commands to the appropriate handlers
 * through the SlashCommandChain.
 */
@Single
class SlashCommandProcessingStrategy(
    private val slashCommandChain: SlashCommandChain
) : ProcessingStrategy<ChatInputCommandInteractionCreateEvent> {

    override fun canHandle(event: ChatInputCommandInteractionCreateEvent): Boolean {
        // This strategy handles all slash command events
        return true
    }

    override suspend fun process(event: ChatInputCommandInteractionCreateEvent) {
        logger.debug { "Processing slash command event: ${event.interaction.command.rootName}" }
        slashCommandChain.processCommand(event)
    }
}