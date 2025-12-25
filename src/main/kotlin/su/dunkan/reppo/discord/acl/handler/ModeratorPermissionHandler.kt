package su.dunkan.reppo.discord.acl.handler

import dev.kord.core.cache.data.MemberData
import io.github.oshai.kotlinlogging.KotlinLogging
import org.koin.core.annotation.Single
import su.dunkan.reppo.db.repository.ManagerRepository
import su.dunkan.reppo.discord.acl.MemberPermissionContext
import su.dunkan.reppo.discord.acl.UserPermission

/**
 * Permission evaluation handler for checking database-stored moderator status.
 *
 * This handler checks if a member is registered as a moderator in the database
 * and updates the permission context accordingly.
 */
@Single
class ModeratorPermissionHandler(
    private val managerRepository: ManagerRepository
) : PermissionEvaluationHandler {
    private val logger = KotlinLogging.logger { }

    override fun getHandledPermission(): UserPermission = UserPermission.MODERATOR

    override suspend fun handleEvaluation(
        context: MemberPermissionContext,
        member: MemberData
    ): MemberPermissionContext {
        return try {
            val isModerator = managerRepository.getManagers(context.guildId)
                .any { it.userId == member.userId.toString() }
            context.withPermission(UserPermission.MODERATOR, isModerator)
        } catch (e: Exception) {
            logger.warn(e) { "Failed to check moderator status for user ${member.userId} in guild ${member.guildId}" }
            context.withPermission(UserPermission.MODERATOR, false)
        }
    }
}