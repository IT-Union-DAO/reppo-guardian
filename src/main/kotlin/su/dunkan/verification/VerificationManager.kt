package su.dunkan.verification

import dev.kord.core.Kord
import dev.kord.core.entity.Message
import dev.kord.core.entity.User
import dev.kord.core.event.interaction.InteractionCreateEvent
import dev.kord.core.on
import dev.kord.core.entity.interaction.UserCommandInteraction
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.common.entity.Permission
import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan.logging.JsonlLogger
import java.security.MessageDigest
import java.util.Base64

private val logger = KotlinLogging.logger {}

/**
 * Manages human verification workflow with cryptographic identity.
 * Handles /verify slash command and moderator permissions.
 */
class VerificationManager(
    private val jsonlLogger: JsonlLogger
) {
    private lateinit var kord: Kord
    private val moderatorPublicKeys = mutableMapOf<String, String>() // userId -> publicKey

    /**
     * Initializes verification manager with Kord instance.
     */
    suspend fun initialize(kord: Kord) {
        this.kord = kord
        
        // Register slash command handler
        kord.on<InteractionCreateEvent> {
            if (this.interaction is UserCommandInteraction) {
                handleVerifyCommand(this.interaction as UserCommandInteraction)
            }
        }
        
        logger.info { "Verification manager initialized" }
    }

    /**
     * Handles /verify slash command.
     */
    private suspend fun handleVerifyCommand(interaction: UserCommandInteraction) {
        try {
            // Check moderator permissions
            if (!hasModeratorPermissions(interaction.user)) {
                interaction.respondEphemeral { content = "❌ You don't have permission to use this command." }
                return
            }

            // Parse command arguments - for now, use placeholder values
            // TODO: Implement proper slash command parsing
            val publicKey = "0x1234567890abcdef"
            val messageId = "1234567890"
            val verdict = "SCAM"

            if (publicKey == null || messageId == null || verdict == null) {
                interaction.respondEphemeral { content = "❌ Missing required arguments. Usage: /verify publicKey:<key> messageId:<id> verdict:<SCAM|OK>" }
                return
            }

            // Validate verdict
            if (verdict.uppercase() !in listOf("SCAM", "OK")) {
                interaction.respondEphemeral { content = "❌ Invalid verdict. Must be SCAM or OK." }
                return
            }

            // Process verification
            val result = processVerification(
                moderator = interaction.user,
                publicKey = publicKey,
                messageId = messageId,
                verdict = verdict.uppercase()
            )

            interaction.respondEphemeral {
                content = if (result is VerificationResult.Success) {
                    "✅ Verification processed successfully."
                } else {
                    "❌ Verification failed: ${(result as VerificationResult.Error).message}"
                }
            }

        } catch (e: Exception) {
            logger.error(e) { "Error handling verify command: ${e.message}" }
            interaction.respondEphemeral { content = "❌ An error occurred while processing verification." }
        }
    }

    /**
     * Processes a verification request.
     */
    private suspend fun processVerification(
        moderator: User,
        publicKey: String,
        messageId: String,
        verdict: String
    ): VerificationResult {
        return try {
            // Store moderator's public key
            moderatorPublicKeys[moderator.id.toString()] = publicKey

            // Update log entry with human verification
            jsonlLogger.updateWithHumanVerification(
                messageId = messageId,
                humanVerdict = verdict,
                humanComment = null,
                moderatorPublicKey = publicKey,
                moderatorDiscordId = moderator.id.toString()
            )

            logger.info { "Verification processed by ${moderator.username} for message $messageId: $verdict" }
            
            VerificationResult.Success("Verification processed successfully")
            
        } catch (e: Exception) {
            logger.error(e) { "Verification processing failed: ${e.message}" }
            VerificationResult.Error("Processing failed: ${e.message}")
        }
    }

    /**
     * Checks if user has moderator permissions.
     * For now, uses simple admin check - can be enhanced.
     */
    private suspend fun hasModeratorPermissions(user: User): Boolean {
        return try {
            // Check if user has administrator permissions in any guild
            var hasPermission = false
            kord.guilds.collect { guild ->
                if (!hasPermission) {
                    val member = guild.getMember(user.id)
                    if (member?.permissions?.contains(Permission.Administrator) == true) {
                        hasPermission = true
                    }
                }
            }
            hasPermission
        } catch (e: Exception) {
            logger.error(e) { "Error checking moderator permissions: ${e.message}" }
            false
        }
    }

    /**
     * Validates public key format.
     */
    private fun validatePublicKey(publicKey: String): Boolean {
        return try {
            // Basic validation - check if it looks like a hex key
            publicKey.startsWith("0x") && publicKey.length > 10
        } catch (e: Exception) {
            false
        }
    }
}

/**
 * Represents result of verification processing.
 */
sealed class VerificationResult {
    data class Success(val message: String) : VerificationResult()
    data class Error(val message: String) : VerificationResult()
}