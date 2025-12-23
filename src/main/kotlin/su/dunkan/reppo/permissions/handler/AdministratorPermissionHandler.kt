package su.dunkan.reppo.permissions.handler

import dev.kord.common.entity.Permission
import dev.kord.core.cache.data.MemberData
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single
import su.dunkan.reppo.permissions.MemberPermissionContext
import su.dunkan.reppo.permissions.UserPermission

/**
 * Permission evaluation handler for checking Discord Administrator permissions.
 *
 * This handler checks if a member has the Administrator permission in Discord
 * and updates the permission context accordingly.
 */
@Single
class AdministratorPermissionHandler : PermissionEvaluationHandler {
    private val logger = KotlinLogging.logger { }

    override fun getHandledPermission(): UserPermission = UserPermission.ADMINISTRATOR

    override suspend fun handleEvaluation(
        context: MemberPermissionContext,
        member: MemberData
    ): MemberPermissionContext {
        return try {
            val isAdmin = member.permissions.value?.contains(Permission.Administrator) ?: false
            context.withPermission(UserPermission.ADMINISTRATOR, isAdmin)
        } catch (e: Exception) {
            logger.warn(e) { "Failed to check administrator permission for user ${member.userId} in guild ${member.guildId}" }
            context.withPermission(UserPermission.ADMINISTRATOR, false)
        }
    }
}