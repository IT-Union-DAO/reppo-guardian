package su.dunkan.reppo.permissions

/**
 * Enum representing the different types of permissions that can be evaluated
 * for a Discord user.
 */
enum class UserPermission {
    /**
     * Administrator permission - indicates the user has Discord Administrator permissions
     */
    ADMINISTRATOR,

    /**
     * Moderator permission - indicates the user is registered as a moderator in the database
     */
    MODERATOR
}