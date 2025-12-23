package su.dunkan.reppo.util

import dev.kord.core.entity.Message

/**
 * Utility extensions for Discord-related operations.
 */

/**
 * Extracts the message ID from a Discord message embed.
 *
 * This extension function looks for a field named "Message ID" in the first embed of a message
 * and returns its value if found.
 *
 * @return The message ID value as a String, or null if not found
 */
fun Message.extractEmbeddedMessageId(): String? {
    return this.embeds.firstOrNull()?.data?.fields?.value?.find { it.name == AppConstants.EMBED_MESSAGE_ID_FIELD }?.value
}

