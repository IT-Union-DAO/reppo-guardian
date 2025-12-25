package su.dunkan._database.tables

import org.jetbrains.exposed.v1.core.Table

/**
 * Manager table for storing Discord server managers with their public keys.
 * Each manager is associated with a Discord server and has a unique Discord user ID.
 */
object ManagerTable : Table("managers") {
    val guildId = varchar("guild_id", 255) // Discord server ID
    val publicKey = text("public_key") // Manager's cryptographic public key
    val discordUserId = varchar("discord_user_id", 255) // Discord user ID

    override val primaryKey = PrimaryKey(guildId, discordUserId)

    init {
        uniqueIndex(guildId, discordUserId)
        index(false, guildId)
        index(false, discordUserId)
    }
}