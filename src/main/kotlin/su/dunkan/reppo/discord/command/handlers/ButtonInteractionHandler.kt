package su.dunkan.reppo.discord.command.handlers

import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.entity.interaction.ButtonInteraction
import dev.kord.core.event.interaction.ButtonInteractionCreateEvent
import dev.kord.rest.builder.message.embed
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single
import su.dunkan.reppo.dal.ScamLogRepository
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.TimeSource

/**
 * ButtonInteractionHandler processes button interactions for SAFE/SCAM selections.
 *
 * This handler manages the button clicks from the "Mark Message" command,
 * updating the scam log with the human moderator's verdict.
 */
@Single
@OptIn(ExperimentalTime::class)
class ButtonInteractionHandler(
    private val scamLogRepository: ScamLogRepository
) {
    private val logger = KotlinLogging.logger { }

    /**
     * Determines whether this handler can process the given button interaction event.
     *
     * @param event The button interaction event from Discord
     * @return true if this handler can process the event, false otherwise
     */
    fun canHandle(event: ButtonInteractionCreateEvent): Boolean {
        val componentId = event.interaction.componentId
        return componentId.startsWith("safe-") || componentId.startsWith("scam-")
    }

    /**
     * Handles the button interaction asynchronously.
     *
     * This function processes SAFE/SCAM button clicks, updates the scam log
     * with the human moderator's verdict, and sends a confirmation response.
     *
     * @param event The button interaction event from Discord
     */
    suspend fun handle(event: ButtonInteractionCreateEvent) {
        val interaction = event.interaction
        val componentId = interaction.componentId

        // Validate permissions
        val member = interaction.user.asMember(interaction.message.getGuild().id) ?: run {
            interaction.respondEphemeral { content = "This interaction can only be used in a guild." }
            return
        }

        if (!hasModerationPermission(member)) {
            interaction.respondEphemeral { content = "You don't have permission to use this interaction." }
            return
        }

        // Extract message ID from component ID (format: "safe-123456789" or "scam-123456789")
        val messageId = componentId.substringAfter("-")
        if (messageId.isBlank()) {
            interaction.respondEphemeral { content = "Invalid message ID format." }
            return
        }

        // Determine verdict from button clicked
        val verdict = if (componentId.startsWith("safe-")) "SAFE" else "SCAM"

        // Update the scam log with human annotations
        val success = scamLogRepository.updateHumanAnnotations(
            messageId = messageId,
            humanAnnotationData = ScamLogRepository.HumanAnnotationData(
                humanVerdict = verdict,
                moderatorDiscordId = member.id.toString(),
                moderationTimestamp = Clock.System.now()
            )
        )

        if (success) {
            // Send confirmation response
            sendConfirmationResponse(interaction, verdict, messageId)
            logger.info { "Updated scam log for message $messageId with human verdict: $verdict by moderator ${member.id}" }
        } else {
            interaction.respondEphemeral {
                content = "Failed to update scam log. The message may not have a corresponding log entry."
            }
            logger.warn { "Failed to update scam log for message $messageId - no matching entry found" }
        }
    }

    /**
     * Checks if a member has moderation permissions.
     *
     * @param member The guild member to check
     * @return true if the member has ModerateMembers or Administrator permission
     */
    private suspend fun hasModerationPermission(member: dev.kord.core.entity.Member): Boolean {
        return member.hasPermission(dev.kord.common.entity.Permission.ModerateMembers) ||
                member.hasPermission(dev.kord.common.entity.Permission.Administrator)
    }

    /**
     * Sends a confirmation response to the moderator.
     *
     * @param interaction The button interaction
     * @param verdict The human moderator's verdict
     * @param messageId The ID of the message that was moderated
     */
    private suspend fun sendConfirmationResponse(
        interaction: ButtonInteraction,
        verdict: String,
        messageId: String
    ) {
        val response = interaction.deferEphemeralResponse()
        response.edit {
            content = "Message marked as **$verdict** successfully!"
            embed {
                title = "Moderation Complete"
                description = "The message has been annotated with your verdict."
                field("Message ID", messageId, true)
                field("Your Verdict", verdict, true)
                field("Timestamp", TimeSource.Monotonic.markNow().elapsedNow().toString(), false)
            }
        }
    }
}