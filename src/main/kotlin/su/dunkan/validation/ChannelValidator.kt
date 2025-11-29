package su.dunkan.validation

import dev.kord.core.Kord
import dev.kord.core.entity.channel.TextChannel
import dev.kord.common.entity.Permission
import dev.kord.common.entity.Snowflake
import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan.commands.ChannelValidationResult
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

private val logger = KotlinLogging.logger {}

/**
 * Validates Discord channels for accessibility and bot permissions.
 * Includes caching for performance and rate limiting.
 */
class ChannelValidator(
    private val kord: Kord
) {
    private val validationCache = ConcurrentHashMap<String, CachedValidation>()
    private val cacheExpirationMs = TimeUnit.MINUTES.toMillis(5)
    private val rateLimitMs = TimeUnit.SECONDS.toMillis(1)
    private val lastValidationTime = ConcurrentHashMap<String, Long>()
    
    companion object {
        private val REQUIRED_PERMISSIONS = setOf(
            Permission.SendMessages,
            Permission.ReadMessageHistory,
            Permission.ViewChannel
        )
    }
    
    /**
     * Validates a channel for shadow copy usage.
     */
    suspend fun validateChannel(channelId: String): ChannelValidationResult {
        // Rate limiting check
        val now = System.currentTimeMillis()
        val lastTime = lastValidationTime[channelId] ?: 0
        if (now - lastTime < rateLimitMs) {
            logger.warn { "Rate limit exceeded for channel validation: $channelId" }
            return ChannelValidationResult(
                isValid = false,
                errorMessage = "Please wait before validating another channel."
            )
        }
        lastValidationTime[channelId] = now
        
        // Check cache first
        val cached = validationCache[channelId]
        if (cached != null && (now - cached.timestamp) < cacheExpirationMs) {
            logger.debug { "Using cached validation for channel: $channelId" }
            return cached.result
        }
        
        // Perform validation
        val result = performValidation(channelId)
        
        // Cache result
        validationCache[channelId] = CachedValidation(now, result)
        
        return result
    }
    
    /**
     * Performs actual channel validation.
     */
    private suspend fun performValidation(channelId: String): ChannelValidationResult {
        return try {
            // Get channel object
            val channel = kord.getChannel(Snowflake(channelId))
            if (channel == null) {
                return ChannelValidationResult(
                    isValid = false,
                    errorMessage = "Channel not found or inaccessible."
                )
            }
            
            // Check if it's a text channel
            if (channel !is TextChannel) {
                return ChannelValidationResult(
                    isValid = false,
                    errorMessage = "Only text channels can be used for shadow copies."
                )
            }
            
            // Check bot permissions
            val botPermissions = channel.getEffectivePermissions(kord.selfId)
            val missingPermissions = REQUIRED_PERMISSIONS.filter { permission ->
                !botPermissions.contains(permission)
            }
            
            if (missingPermissions.isNotEmpty()) {
                val permissionNames = missingPermissions.map { it.toString() }.joinToString(", ")
                return ChannelValidationResult(
                    isValid = false,
                    errorMessage = "Bot is missing permissions: $permissionNames"
                )
            }
            
            // Test message sending capability
            val testResult = testMessageSending(channel)
            if (!testResult.success) {
                return ChannelValidationResult(
                    isValid = false,
                    errorMessage = testResult.errorMessage ?: "Failed to send test message."
                )
            }
            
            logger.info { "Channel validation successful: $channelId (${channel.name})" }
            ChannelValidationResult(isValid = true)
            
        } catch (e: Exception) {
            logger.error(e) { "Channel validation failed for $channelId: ${e.message}" }
            ChannelValidationResult(
                isValid = false,
                errorMessage = "Validation failed due to an error. Please try again."
            )
        }
    }
    
    /**
     * Tests if bot can send messages to the channel.
     */
    private suspend fun testMessageSending(channel: TextChannel): MessageTestResult {
        return try {
            // Send a test message and delete it immediately
            val testMessage = channel.createMessage("🔍 Testing channel access...")
            
            // Delete the test message after a short delay
            kotlinx.coroutines.delay(1000)
            testMessage.delete()
            
            MessageTestResult(success = true)
        } catch (e: Exception) {
            logger.warn(e) { "Message sending test failed: ${e.message}" }
            MessageTestResult(
                success = false,
                errorMessage = when {
                    e.message?.contains("Missing Permissions") == true -> 
                        "Bot doesn't have permission to send messages in this channel."
                    e.message?.contains("Forbidden") == true -> 
                        "Bot is forbidden from accessing this channel."
                    else -> 
                        "Cannot send messages to this channel."
                }
            )
        }
    }
    
    /**
     * Clears validation cache for a specific channel.
     */
    fun clearCache(channelId: String) {
        validationCache.remove(channelId)
        lastValidationTime.remove(channelId)
        logger.debug { "Cleared validation cache for channel: $channelId" }
    }
    
    /**
     * Clears all validation caches.
     */
    fun clearAllCaches() {
        validationCache.clear()
        lastValidationTime.clear()
        logger.info { "Cleared all validation caches" }
    }
    
    /**
     * Gets cache statistics for monitoring.
     */
    fun getCacheStats(): Map<String, Any> {
        val now = System.currentTimeMillis()
        val validCacheEntries = validationCache.values.count { 
            (now - it.timestamp) < cacheExpirationMs 
        }
        
        return mapOf(
            "total_cached_channels" to validationCache.size,
            "valid_cache_entries" to validCacheEntries,
            "cache_expiration_minutes" to (cacheExpirationMs / 60000),
            "rate_limit_seconds" to (rateLimitMs / 1000)
        )
    }
}

/**
 * Cached validation result with timestamp.
 */
private data class CachedValidation(
    val timestamp: Long,
    val result: ChannelValidationResult
)

/**
 * Result of message sending test.
 */
private data class MessageTestResult(
    val success: Boolean,
    val errorMessage: String? = null
)