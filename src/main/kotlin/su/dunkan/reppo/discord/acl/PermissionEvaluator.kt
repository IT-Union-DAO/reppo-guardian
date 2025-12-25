package su.dunkan.reppo.discord.acl

import dev.kord.core.cache.data.MemberData
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.annotation.Single
import su.dunkan.reppo.discord.acl.handler.PermissionEvaluationHandler
import kotlin.time.Clock.System
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.ExperimentalTime

/**
 * Main permission evaluator that orchestrates permission evaluation using
 * a chain of responsibility pattern with caching for performance.
 *
 * This component evaluates user permissions by passing a MemberPermissionContext
 * through a chain of PermissionEvaluationHandler instances, then caches the
 * result for future requests.
 */
@Single
@OptIn(ExperimentalTime::class)
class PermissionEvaluator(
    private val handlers: List<PermissionEvaluationHandler>
) {
    private val logger = KotlinLogging.logger { }
    private val cache = mutableMapOf<String, MemberPermissionContext>()
    private val cacheMutex = Mutex()
    private val cacheTtl: Duration = 5.minutes

    /**
     * Evaluates permissions for a Discord member.
     *
     * This method creates or retrieves a cached MemberPermissionContext,
     * passes it through the handler chain for evaluation, and returns
     * the fully populated context.
     *
     * @param member The Discord member to evaluate permissions for
     * @return A MemberPermissionContext with evaluated permissions
     */
    suspend fun evaluatePermissions(member: MemberData): MemberPermissionContext {
        val cacheKey = createCacheKey(member)

        // Check cache first
        val cachedContext = getCachedContext(cacheKey)
        if (cachedContext != null) {
            return cachedContext
        }

        // Create new context and pass through handler chain
        var context = MemberPermissionContext.fromMember(member)

        for (handler in handlers) {
            context = handler.handleEvaluation(context, member)
        }

        // Cache the result
        cacheContext(cacheKey, context)

        return context
    }

    /**
     * Creates a cache key for a member.
     *
     * @param member The Discord member
     * @return A cache key in the format "permission_context_${guildId}_${userId}"
     */
    private fun createCacheKey(member: MemberData): String {
        return "permission_context_${member.guildId}_${member.userId}"
    }

    /**
     * Gets a cached context if it exists and is not expired.
     *
     * @param cacheKey The cache key to look up
     * @return The cached context if it exists and is valid, null otherwise
     */
    private suspend fun getCachedContext(cacheKey: String): MemberPermissionContext? {
        return cacheMutex.withLock {
            val context = cache[cacheKey]
            if (context != null && !isExpired(context)) {
                logger.debug { "Using cached permission context for key: $cacheKey" }
                context
            } else {
                if (context != null) {
                    logger.debug { "Cached permission context expired for key: $cacheKey" }
                    cache.remove(cacheKey)
                }
                null
            }
        }
    }

    /**
     * Caches a context with the given key.
     *
     * @param cacheKey The cache key
     * @param context The context to cache
     */
    private suspend fun cacheContext(cacheKey: String, context: MemberPermissionContext) {
        cacheMutex.withLock {
            cache[cacheKey] = context
            logger.debug { "Cached permission context for key: $cacheKey" }
        }
    }

    /**
     * Checks if a context has expired based on its evaluation timestamp.
     *
     * @param context The context to check
     * @return true if the context has expired, false otherwise
     */
    private fun isExpired(context: MemberPermissionContext): Boolean {
        val now = System.now()
        return (now - context.evaluatedAt) >= cacheTtl
    }

    /**
     * Clears all cached contexts (for testing purposes).
     */
    internal fun clearCache() {
        cache.clear()
    }
}