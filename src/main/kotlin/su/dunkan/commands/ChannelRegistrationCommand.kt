package su.dunkan.commands

import dev.kord.core.Kord
import dev.kord.core.entity.User
import dev.kord.core.entity.channel.TextChannel
import dev.kord.core.event.interaction.InteractionCreateEvent
import dev.kord.core.on
import dev.kord.core.entity.interaction.ChatInputCommandInteraction
import dev.kord.core.behavior.interaction.respondEphemeral
import dev.kord.common.entity.Permission
import dev.kord.common.entity.Snowflake
import dev.kord.rest.builder.interaction.ChatInputCreateBuilder
import dev.kord.rest.builder.interaction.string
import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan.config.ApplicationConfiguration
import su.dunkan.database.ConfigurationRepository
import su.dunkan.shadow.ShadowCopyManager
import su.dunkan.validation.ChannelValidator
import java.util.regex.Pattern

private val logger = KotlinLogging.logger {}

/**
 * Handles Discord slash command for registering shadow copy channels.
 * Provides admin-only channel registration with validation.
 * Updated to use dependency injection and configuration management.
 */
class ChannelRegistrationCommand(
    private val kord: Kord,
    private val configuration: ApplicationConfiguration,
    private val shadowCopyManager: ShadowCopyManager,
    private val channelValidator: ChannelValidator,
    private val configurationRepository: ConfigurationRepository
) {
    
    companion object {
        const val COMMAND_NAME = "register-shadow-channel"
        const val COMMAND_DESCRIPTION = "Register a channel for shadow copy messages (Admin only)"
        private val CHANNEL_MENTION_PATTERN = Pattern.compile("<#(\\d+)>")
    }
    
    /**
     * Registers the slash command with Discord.
     */
    suspend fun registerCommand() {
        kord.createGlobalChatInputCommand(COMMAND_NAME, COMMAND_DESCRIPTION) {
            string("channel", "Channel to register (mention or ID, defaults to current channel)") {
                required = false
            }
        }
        
        // Register event handler
        kord.on<InteractionCreateEvent> {
            if (this.interaction is ChatInputCommandInteraction) {
                val interaction = this.interaction as ChatInputCommandInteraction
                if (interaction.command.rootName == COMMAND_NAME) {
                    handleCommand(interaction)
                }
            }
        }
        
        logger.info { "Channel registration command registered: $COMMAND_NAME" }
    }
    
    /**
     * Handles the channel registration command interaction.
     */
    private suspend fun handleCommand(interaction: ChatInputCommandInteraction) {
        try {
            // Check administrator permissions
            if (!hasAdministratorPermission(interaction.user)) {
                interaction.respondEphemeral { 
                    content = "❌ Only server administrators can register shadow copy channels." 
                }
                return
            }
            
            // Parse channel argument
            val channelArgument = interaction.command.options["channel"]?.toString()
            val targetChannelId = parseChannelId(channelArgument, interaction.channelId.toString())
            
            if (targetChannelId == null) {
                interaction.respondEphemeral { 
                    content = "❌ Invalid channel format. Use #channel-name or channel ID." 
                }
                return
            }
            
            // Validate channel accessibility
            val validationResult = channelValidator.validateChannel(targetChannelId)
            if (!validationResult.isValid) {
                interaction.respondEphemeral { 
                    content = "❌ Channel validation failed: ${validationResult.errorMessage}" 
                }
                return
            }
            
            // Get current channel ID for comparison
            val currentChannelId = shadowCopyManager.getShadowCopyChannelId()
            
            // Update configuration in database
            val success = try {
                // Update Discord configuration in database
                val updatedConfig = configuration.discordConfiguration.copy(
                    shadowCopyChannelId = targetChannelId
                )
                configurationRepository.saveDiscordConfiguration(updatedConfig)
                true
            } catch (e: Exception) {
                logger.error(e) { "Failed to update shadow copy channel in database" }
                false
            }
            
            if (success) {
                val channel = kord.getChannel(Snowflake(targetChannelId)) as? TextChannel
                val channelName = channel?.name ?: "unknown"
                
                val response = if (currentChannelId != null) {
                    "✅ Shadow copy channel updated!\n" +
                    "**Previous channel:** <#$currentChannelId>\n" +
                    "**New channel:** <#$targetChannelId> ($channelName)\n" +
                    "Shadow copies will now be posted to the new channel."
                } else {
                    "✅ Shadow copy channel registered!\n" +
                    "**Channel:** <#$targetChannelId> ($channelName)\n" +
                    "Shadow copies will be posted to this channel."
                }
                
                interaction.respondEphemeral { content = response }
                logger.info { "Shadow copy channel registered by ${interaction.user.username}: $targetChannelId" }
                
            } else {
                interaction.respondEphemeral { 
                    content = "❌ Failed to register channel. Please try again later." 
                }
            }
            
        } catch (e: Exception) {
            logger.error(e) { "Error handling channel registration command: ${e.message}" }
            interaction.respondEphemeral { 
                content = "❌ An error occurred while processing the command." 
            }
        }
    }
    
    /**
     * Parses channel ID from mention, ID, or defaults to current channel.
     */
    private fun parseChannelId(channelArgument: String?, currentChannelId: String): String? {
        if (channelArgument.isNullOrBlank()) {
            return currentChannelId
        }
        
        // Check for channel mention format: #channel-name or <#123456789>
        val mentionMatcher = CHANNEL_MENTION_PATTERN.matcher(channelArgument)
        if (mentionMatcher.find()) {
            return mentionMatcher.group(1)
        }
        
        // Check if it's a raw channel ID (numeric)
        if (channelArgument.matches(Regex("^\\d+$"))) {
            return channelArgument
        }
        
        // Try to extract ID from partial mention
        if (channelArgument.startsWith("#")) {
            val cleanName = channelArgument.substring(1)
            // For now, return null - channel name resolution would require guild context
            logger.warn { "Channel name resolution not implemented: $cleanName" }
        }
        
        return null
    }
    
    /**
     * Checks if user has administrator permission.
     */
    private suspend fun hasAdministratorPermission(user: User): Boolean {
        return try {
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
            logger.error(e) { "Error checking administrator permission: ${e.message}" }
            false
        }
    }
}

/**
 * Result of channel validation.
 */
data class ChannelValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)