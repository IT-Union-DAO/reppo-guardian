package su.dunkan.reppo.discord.command.handlers

import dev.kord.common.entity.ButtonStyle
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.behavior.interaction.response.DeferredEphemeralMessageInteractionResponseBehavior
import dev.kord.core.behavior.interaction.response.respond
import dev.kord.core.entity.Member
import dev.kord.core.entity.Message
import dev.kord.core.entity.interaction.MessageCommandInteraction
import dev.kord.core.event.interaction.MessageCommandInteractionCreateEvent
import dev.kord.rest.builder.message.actionRow
import dev.kord.rest.builder.message.embed
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single
import su.dunkan.reppo.dal.ScamLogRepository

/**
 * MarkMessageCommandHandler processes the "Mark Message" message command.
 *
 * This handler allows moderators to annotate shadow copied messages with
 * human verdicts (SAFE/SCAM) that get stored in the scam_log table.
 */
@Single
class MarkMessageCommandHandler(
    private val scamLogRepository: ScamLogRepository,
) : MessageCommandHandler {
    private val logger = KotlinLogging.logger { }

    override fun canHandle(event: MessageCommandInteractionCreateEvent): Boolean {
        return event.interaction.invokedCommandName == "Mark Message"
    }

    override suspend fun handle(event: MessageCommandInteractionCreateEvent) {
        val interaction = event.interaction
        val message = interaction.getTarget()

        //TODO also we need to check that this is moderation channel

        // Validate permissions
        val member = interaction.user.asMember(interaction.getTarget().getGuild().id) ?: run {
            interaction.respondEphemeral { content = "This command can only be used in a guild." }
            return
        }

        if (!hasModerationPermission(member)) {
            interaction.respondEphemeral { content = "You don't have permission to use this command." }
            return
        }

        // Validate that this message has a corresponding scam log entry
        val scamLogEntry = scamLogRepository.getScamLogs(message.channelId.toString()).find {
            it.messageId == message.id.toString()
        }

        if (scamLogEntry == null) {
            interaction.respondEphemeral {
                content = "This message doesn't have a corresponding scam log entry."
                embed {
                    title = "Message Not Found"
                    description = "This message doesn't appear to be a shadow copied message that requires moderation."
                }
            }
            return
        }

        // Present options to the moderator
        presentModerationOptions(interaction, message)
    }

    /**
     * Checks if a member has moderation permissions.
     *
     * @param member The guild member to check
     * @return true if the member has ModerateMembers or Administrator permission
     */
    private suspend fun hasModerationPermission(member: Member): Boolean {
        //TODO moderator role must be checked in database
        return true
    }

    /**
     * Presents SAFE/SCAM moderation options to the moderator.
     *
     * @param interaction The message command interaction
     * @param message The target message being moderated
     */
    private suspend fun presentModerationOptions(
        interaction: MessageCommandInteraction,
        message: Message
    ) {
        // Defer the response to give us time to process
        val response = interaction.deferEphemeralResponse()

        // Show the moderation options
        showModerationButtons(response, message)
    }

    /**
     * Shows the moderation buttons for SAFE/SCAM selection.
     *
     * @param event The ephemeral response to edit
     * @param message The target message being moderated
     */
    private suspend fun showModerationButtons(
        event: DeferredEphemeralMessageInteractionResponseBehavior,
        message: Message
    ) {
        event.respond {
            content = "Please select the appropriate verdict for this message:"
            embed {
                title = "Moderate Message"
                description = message.content.take(200) + if (message.content.length > 200) "..." else ""
                field("Message ID", true, { message.id.toString() })
                field("Channel", true, { "<#${message.channelId}>" })
            }
            actionRow {
                interactionButton(ButtonStyle.Success, "safe-${message.id}") {
                    label = "Mark as SAFE"
                }
                interactionButton(ButtonStyle.Danger, "scam-${message.id}") {
                    label = "Mark as SCAM"
                }
            }
        }
    }
}