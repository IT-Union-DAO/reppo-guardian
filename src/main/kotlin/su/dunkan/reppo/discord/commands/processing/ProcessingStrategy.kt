package su.dunkan.reppo.discord.commands.processing

import dev.kord.core.event.Event

/**
 * ProcessingStrategy defines the contract for processing Discord events.
 *
 * This interface implements the Strategy pattern, allowing different
 * event types to be processed by dedicated implementations.
 *
 * All strategies MUST be non-blocking and support asynchronous processing via coroutines.
 */
interface ProcessingStrategy<T : Event> {
    /**
     * Determines whether this strategy can process the given event.
     *
     * @param event The Discord event
     * @return true if this strategy can process the event, false otherwise
     */
    fun canHandle(event: T): Boolean

    /**
     * Processes the event asynchronously.
     *
     * This function MUST be non-blocking and MAY perform Discord API calls
     * via coroutines.
     *
     * @param event The Discord event
     */
    suspend fun process(event: T)
}