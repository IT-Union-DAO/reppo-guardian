package su.dunkan.reppo.permissions.handler

import dev.kord.common.entity.Permission
import dev.kord.core.entity.Member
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
        member: Member
    ): MemberPermissionContext {
        return try {
            val isAdmin = member.getPermissions().contains(Permission.Administrator)
            context.withPermission(UserPermission.ADMINISTRATOR, isAdmin)
        } catch (e: Exception) {
            logger.warn(e) { "Failed to check administrator permission for user ${member.id} in guild ${member.guildId}" }
            context.withPermission(UserPermission.ADMINISTRATOR, false)
        }
    }
}