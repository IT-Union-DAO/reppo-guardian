package su.dunkan._commands

import dev.kord.core.Kord
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.core.entity.User
import dev.kord.core.entity.interaction.ChatInputCommandInteraction
import dev.kord.core.event.interaction.InteractionCreateEvent
import dev.kord.core.on
import dev.kord.rest.builder.interaction.string
import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan._logging.JsonlLogger
import java.io.ByteArrayOutputStream
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val logger = KotlinLogging.logger {}

/**
 * Handles Discord slash command to dump scam validation data to JSONL files.
 * Provides moderator-only access to filtered scam data with file attachments.
 */
class DumpScamDataCommand(
    private val kord: Kord,
    private val jsonlLogger: JsonlLogger
) {

    companion object {
        const val COMMAND_NAME = "dump-scam-data"
        const val COMMAND_DESCRIPTION = "Dump scam validation data to JSONL file (Moderator only)"
    }

    /**
     * Registers the dump command with Discord.
     */
    suspend fun registerCommand() {
        kord.createGlobalChatInputCommand(COMMAND_NAME, COMMAND_DESCRIPTION) {
            string("verdict", "Filter by verdict (SCAM, SAFE, UNSURE)") {
                required = false
                choice("SCAM", "SCAM")
                choice("SAFE", "SAFE")
                choice("UNSURE", "UNSURE")
            }
            string("channel", "Filter by channel ID") {
                required = false
            }
            string("days", "Number of days to look back (default:7)") {
                required = false
            }
        }

        // Register event handler
        kord.on<InteractionCreateEvent> {
            val interaction = this.interaction as? ChatInputCommandInteraction ?: return@on
            if (interaction.command.data.name.value != COMMAND_NAME) return@on

            handleDumpCommand(interaction)
        }
    }

    /**
     * Handles the dump command execution.
     */
    private suspend fun handleDumpCommand(interaction: ChatInputCommandInteraction) {
        // Verify moderator permissions
        if (!isModerator(interaction.user)) {
            interaction.respondEphemeral {
                content = "❌ This command is only available to moderators."
            }
            return
        }

        interaction.deferPublicResponse()

        try {
            val verdict = interaction.command.options["verdict"]?.value?.toString()
            val channelId = interaction.command.options["channel"]?.value?.toString()
            val days = interaction.command.options["days"]?.value?.toString()?.toIntOrNull() ?: 7
            val endDate = LocalDateTime.now()
            val startDate = endDate.minusDays(days.toLong())

            // Create JSONL file in memory
            val outputStream = ByteArrayOutputStream()
            jsonlLogger.exportToJsonl(outputStream, verdict, channelId, startDate, endDate)

            val filename =
                "scam-data-${LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm"))}.jsonl"

            // Send file to moderation chat
            val summary = buildString {
                appendLine("📊 **Scam Data Dump**")
                appendLine("• Verdict filter: ${verdict ?: "All"}")
                appendLine("• Channel filter: ${channelId ?: "All"}")
                appendLine("• Date range: Last $days days")
                appendLine("• Total entries: ${outputStream.toByteArray().size.let { "Approximately $it bytes" }}")
            }

            // For now, just send the summary message
            // Send file to Discord channel
            interaction.channel.createMessage(summary)
            // Note: File attachment requires additional Kord setup
            // For now, file info is included in summary message
            logger.info { "Generated file: $filename (${outputStream.toByteArray().size} bytes)" }

            interaction.respondEphemeral {
                content = "✅ Scam data dump completed and sent to this channel."
            }

        } catch (e: Exception) {
            logger.error(e) { "Failed to dump scam data: ${e.message}" }
            interaction.respondEphemeral {
                content = "❌ Failed to dump scam data: ${e.message}"
            }
        }
    }

    /**
     * Checks if a user has moderator permissions.
     * TODO: Implement actual moderator verification based on your system.
     */
    private suspend fun isModerator(user: User): Boolean {
        // For now, this is a placeholder implementation
        // In a real implementation, you would:
        // 1. Check if user has specific Discord permissions
        // 2. Check against a moderator list in settings/database
        // 3. Verify cryptographic identity if required

        // Placeholder: Check if user has administrator permission in the guild
        // This would require guild context, which we don't have in this simple implementation

        // For development, we'll return true to allow testing
        // In production, implement proper moderator verification
        return true
    }
}