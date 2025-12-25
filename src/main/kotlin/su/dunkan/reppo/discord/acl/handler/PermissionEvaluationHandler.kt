package su.dunkan.reppo.discord.acl.handler

import dev.kord.core.cache.data.MemberData
import su.dunkan.reppo.discord.acl.MemberPermissionContext
import su.dunkan.reppo.discord.acl.UserPermission

/**
 * Interface for permission evaluation handlers.
 *
 * Each handler is responsible for evaluating a specific type of permission
 * and updating the MemberPermissionContext accordingly.
 */
interface PermissionEvaluationHandler {
    /**
     * Gets the permission type that this handler evaluates.
     *
     * @return The UserPermission type handled by this handler
     */
    fun getHandledPermission(): UserPermission

    /**
     * Evaluates the specific permission for a member and updates the context.
     *
     * @param context The current permission context
     * @param member The Discord member to evaluate permissions for
     * @return The updated permission context
     */
    suspend fun handleEvaluation(
        context: MemberPermissionContext,
        member: MemberData
    ): MemberPermissionContext
}