package su.dunkan.reppo.discord.commands.registration.handlers

import dev.kord.core.event.Event
import su.dunkan.reppo.discord.acl.MemberPermissionContext

/**
 * CommandHandler defines the common contract for processing Discord commands.
 *
 * This interface implements the Chain of Responsibility pattern, allowing multiple
 * handlers to be chained together. Each handler decides whether to process the command
 * or pass it to the next handler in the chain.
 *
 * All handlers MUST be non-blocking and support asynchronous processing via coroutines.
 *
 * @param T The type of interaction event this handler processes
 */
interface CommandHandler<T> where T : Event {
    /**
     * Determines whether this handler can process the given command event.
     *
     * @param event The command event from Discord
     * @return true if this handler can process the event, false otherwise
     */
    fun canHandle(event: T): Boolean

    /**
     * Handles the command asynchronously.
     *
     * This function MUST be non-blocking and MAY perform Discord API calls
     * via coroutines.
     *
     * @param event The command event from Discord
     */
    suspend fun handle(event: T, permissionsContext: MemberPermissionContext)


    suspend fun hasPermission(permissionsContext: MemberPermissionContext): Boolean
}