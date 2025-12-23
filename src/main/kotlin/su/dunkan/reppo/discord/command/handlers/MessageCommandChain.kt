package su.dunkan.reppo.discord.command.handlers

import dev.kord.core.event.interaction.MessageCommandInteractionCreateEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single
import su.dunkan.reppo.permissions.PermissionEvaluator
import su.dunkan.reppo.permissions.handler.PermissionEvaluationHandler

private val logger = KotlinLogging.logger { }

/**
 * MessageCommandChain orchestrates the chain of responsibility pattern for message commands.
 *
 * This class maintains an ordered list of handlers and routes incoming message commands
 * through them sequentially until one handler processes the command.
 *
 * If no handler recognizes the command, an "unknown command" response is sent to the user.
 */
@Single
class MessageCommandChain(
    private val handlers: List<MessageCommandHandler>,
    private val permissionEvaluator: PermissionEvaluator,
    private val permissionHandler: PermissionEvaluationHandler,
) {
    /**
     * Routes a message command event through the handler chain.
     *
     * Iterates through registered handlers in order until one calls [MessageCommandHandler.canHandle]
     * and returns true. The matching handler then processes the event.
     *
     * If no handler matches, sends a default "unknown command" response.
     *
     * @param event The message command event from Discord
     */
    suspend fun processCommand(event: MessageCommandInteractionCreateEvent) {
        val commandName = event.interaction.command.name
        logger.debug { "Processing message command: $commandName" }

        // Check permissions before processing
        if (!permissionEvaluator.hasPermission(event)) {
            logger.debug { "Permission denied for $commandName" }
            // TODO: Implement proper permission handling for message commands
            return
        }

        // Iterate through handlers to find one that can handle this command
        for (handler in handlers) {
            if (handler.canHandle(event)) {
                logger.debug { "Handler matched for $commandName" }
                handler.handle(event)
                return
            }
        }
    }
}