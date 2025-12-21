package su.dunkan.reppo.discord.command.handlers

import dev.kord.core.event.interaction.MessageCommandInteractionCreateEvent

/**
 * MessageCommandHandler defines the contract for processing Discord message commands.
 *
 * This interface implements the Chain of Responsibility pattern, allowing multiple
 * handlers to be chained together. Each handler decides whether to process the command
 * or pass it to the next handler in the chain.
 *
 * All handlers MUST be non-blocking and support asynchronous processing via coroutines.
 */
interface MessageCommandHandler {
    /**
     * Determines whether this handler can process the given message command event.
     *
     * @param event The message command event from Discord
     * @return true if this handler can process the event, false otherwise
     */
    fun canHandle(event: MessageCommandInteractionCreateEvent): Boolean

    /**
     * Handles the message command asynchronously.
     *
     * This function MUST be non-blocking and MAY perform Discord API calls
     * via coroutines.
     *
     * @param event The message command event from Discord
     */
    suspend fun handle(event: MessageCommandInteractionCreateEvent)
}