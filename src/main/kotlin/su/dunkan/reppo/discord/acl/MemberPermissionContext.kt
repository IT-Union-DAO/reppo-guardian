package su.dunkan.reppo.discord.acl

import dev.kord.core.cache.data.MemberData
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Data class that holds evaluated permissions for a Discord member.
 *
 * This context is populated by the PermissionEvaluationHandler chain and
 * provides convenience methods for checking specific permissions.
 *
 * @property guildId The Discord guild ID
 * @property userId The Discord user ID
 * @property permissions Map of evaluated permissions and their status
 * @property evaluatedAt Timestamp when permissions were evaluated
 */
@OptIn(ExperimentalTime::class)
data class MemberPermissionContext(
    val guildId: String,
    val userId: String,
    val permissions: Map<UserPermission, Boolean> = emptyMap(),
    val evaluatedAt: Instant = Instant.DISTANT_PAST
) {
    /**
     * Checks if the member has administrator permissions.
     *
     * @return true if the member has been evaluated as having administrator permissions
     */
    fun isAdmin(): Boolean = permissions.getOrDefault(UserPermission.ADMINISTRATOR, false)

    /**
     * Checks if the member is registered as a moderator.
     *
     * @return true if the member has been evaluated as a registered moderator
     */
    fun isModerator(): Boolean = permissions.getOrDefault(UserPermission.MODERATOR, false)

    /**
     * Creates a new context with an updated permission value.
     *
     * @param permission The permission to update
     * @param value The new value for the permission
     * @return A new MemberPermissionContext with the updated permission
     */
    fun withPermission(permission: UserPermission, value: Boolean): MemberPermissionContext {
        return copy(
            permissions = permissions + (permission to value),
            evaluatedAt = Instant.fromEpochMilliseconds(System.currentTimeMillis())
        )
    }

    companion object {
        /**
         * Creates a new MemberPermissionContext from a Discord member.
         *
         * @param member The Discord member
         * @return A new MemberPermissionContext with basic information populated
         */
        fun fromMember(member: MemberData): MemberPermissionContext {
            return MemberPermissionContext(
                guildId = member.guildId.toString(),
                userId = member.userId.toString(),
                evaluatedAt = Instant.fromEpochMilliseconds(System.currentTimeMillis())
            )
        }
    }
}