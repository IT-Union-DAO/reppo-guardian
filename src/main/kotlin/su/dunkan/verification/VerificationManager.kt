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
import su.dunkan.config.ApplicationConfiguration
import su.dunkan.database.ConfigurationRepository
import su.dunkan.logging.JsonlLogger
import java.security.MessageDigest
import java.util.Base64

private val logger = KotlinLogging.logger {}

/**
 * Manages human verification workflow with cryptographic identity.
 * Handles /verify slash command and moderator permissions with persistent storage.
 * Updated to use dependency injection and configuration management.
 */
class VerificationManager(
    private val jsonlLogger: JsonlLogger,
    private val configuration: ApplicationConfiguration,
    private val configurationRepository: ConfigurationRepository
) {
    private lateinit var kord: Kord
    private lateinit var kord: Kord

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

            // For now, respond with placeholder message until slash command parsing is implemented
            interaction.respondEphemeral { 
                content = "⚠️ Verification command is being updated. Please use the register-moderator command for now." 
            }
            return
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
            // Store moderator's public key persistently
            configurationRepository.saveModeratorPublicKey(
                userId = moderator.id.toString(),
                publicKey = publicKey
            )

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
     * Gets moderator public key from persistent storage.
     */
    suspend fun getModeratorPublicKey(discordId: String): String? {
        return try {
            configurationRepository.getModeratorPublicKey(discordId)
        } catch (e: Exception) {
            logger.error(e) { "Failed to get moderator public key for Discord ID: $discordId" }
            null
        }
    }

    /**
     * Gets all moderator public keys.
     */
    suspend fun getAllModeratorPublicKeys(): Map<String, String> {
        return try {
            configurationRepository.getAllModeratorPublicKeys()
        } catch (e: Exception) {
            logger.error(e) { "Failed to get all moderator public keys" }
            emptyMap()
        }
    }

    /**
     * Removes a moderator public key.
     */
    suspend fun removeModeratorPublicKey(discordId: String): Boolean {
        return try {
            configurationRepository.deleteModeratorPublicKey(discordId).also { success ->
                if (success) {
                    logger.info { "Removed moderator public key for Discord ID: $discordId" }
                } else {
                    logger.error { "Failed to remove moderator public key for Discord ID: $discordId" }
                }
            }
        } catch (e: Exception) {
            logger.error(e) { "Failed to remove moderator public key for Discord ID: $discordId" }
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