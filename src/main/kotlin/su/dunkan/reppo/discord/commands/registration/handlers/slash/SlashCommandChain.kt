package su.dunkan.reppo.discord.commands.registration.handlers.slash

import dev.kord.core.event.interaction.ChatInputCommandInteractionCreateEvent
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single
import su.dunkan.reppo.discord.acl.PermissionEvaluator
import su.dunkan.reppo.discord.acl.handler.PermissionEvaluationHandler

private val logger = KotlinLogging.logger { }

/**
 * SlashCommandChain orchestrates the chain of responsibility pattern for slash commands.
 *
 * This class maintains an ordered list of handlers and routes incoming slash commands
 * through them sequentially until one handler processes the command.
 *
 * If no handler recognizes the command, an "unknown command" response is sent to the user.
 */
@Single
class SlashCommandChain(
    private val handlers: List<SlashCommandHandler>,
    private val permissionEvaluator: PermissionEvaluator,
    private val permissionHandler: PermissionEvaluationHandler,
) {
    /**
     * Routes a slash command event through the handler chain.
     *
     * Iterates through registered handlers in order until one calls [SlashCommandHandler.canHandle]
     * and returns true. The matching handler then processes the event.
     *
     * If no handler matches, sends a default "unknown command" response.
     *
     * @param event The slash command event from Discord
     */
    suspend fun processCommand(event: ChatInputCommandInteractionCreateEvent) {
        val commandName = event.interaction.command.rootName
        logger.debug { "Processing slash command: /$commandName" }

        val memberData = event.interaction.data.member.value ?: return

        // Iterate through handlers to find one that can handle this command
        for (handler in handlers) {
            if (handler.canHandle(event)) {
                val context = permissionEvaluator.evaluatePermissions(memberData)
                if (handler.hasPermission(context)) {
                    logger.debug { "Handler matched for /$commandName" }
                    handler.handle(event, context)
                }
                logger.debug { "Insufficient permissions for $memberData /$commandName" }
                return
            }
        }
    }
}