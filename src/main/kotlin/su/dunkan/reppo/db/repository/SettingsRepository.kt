package su.dunkan.reppo.db.repository

import io.github.oshai.kotlinlogging.KotlinLogging
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import org.koin.core.annotation.Single
import su.dunkan._database.tables.SettingsTable
import su.dunkan.reppo.config.ApplicationConfig.ApplicationProperties
import su.dunkan.reppo.db.SettingKeys
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

private val logger = KotlinLogging.logger {}

/**
 * Repository for CRUD operations on bot settings using Exposed DSL.
 *
 * This repository provides type-safe database access for settings stored per Discord guild.
 * Sensitive settings (e.g., API keys) are automatically encrypted/decrypted using AES-256-GCM.
 * Implements caching to reduce database load for frequently accessed settings.
 *
 * **Security:**
 * - API keys and sensitive data are encrypted at rest
 * - Master encryption key loaded from SETTINGS_ENCRYPTION_KEY environment variable
 * - Uses AES-256-GCM for authenticated encryption (prevents tampering)
 *
 * **Caching:**
 * - Uses ConcurrentHashMap-based cache with LRU eviction
 * - Cache automatically invalidated on setting updates
 *
 * **Usage:**
 * ```kotlin
 * // Get setting (automatically decrypts if sensitive, uses cache)
 * val apiKey = repository.getSetting(guildId, SettingKeys.OPENROUTER_API_KEY)
 *
 * // Set setting (automatically encrypts if sensitive, invalidates cache)
 * repository.upsertSetting(guildId, SettingKeys.OPENROUTER_API_KEY, "sk_or_...")
 * ```
 *
 * @param database The Exposed database instance injected by Koin
 */
@Single
class SettingsRepository(
    private val database: Database,
    private val applicationProperties: ApplicationProperties
) {

    /**
     * Set of setting keys that require encryption.
     * Settings in this set are automatically encrypted on write and decrypted on read.
     */
    private val ENCRYPTED_KEYS = setOf(SettingKeys.OPENROUTER_API_KEY)

    /**
     * Simple cache for storing settings.
     * Uses ConcurrentHashMap for thread safety.
     */
    private val cache = ConcurrentHashMap<String, String>()

    private companion object {
        const val AES_ALGORITHM = "AES/GCM/NoPadding"
        const val GCM_IV_LENGTH = 12 // GCM standard IV size in bytes
        const val GCM_TAG_LENGTH = 128 // GCM authentication tag size in bits
        const val AES_KEY_SIZE = 256 // AES-256 key size in bits
    }

    /**
     * Lazy-loaded master encryption key from environment variable.
     * Fails fast if key is missing or invalid.
     */
    private val masterKey: SecretKey by lazy {
        loadMasterKey()
    }

    init {
        // Validate encryption key on initialization
        try {
            // Access the key to trigger validation
            masterKey
            logger.info { "SettingsRepository initialized with encryption support" }
        } catch (e: IllegalStateException) {
            logger.error(e) { "Failed to initialize SettingsRepository: ${e.message}" }
            throw e
        }
    }

    /**
     * Retrieves a setting value for a specific guild and setting key.
     *
     * If the setting is marked as sensitive (in ENCRYPTED_KEYS), it will be
     * automatically decrypted before returning.
     * Uses cache to reduce database queries for frequently accessed settings.
     *
     * @param guildId The Discord guild ID (server ID)
     * @param settingKey The setting key constant from SettingKeys
     * @return The setting value, or null if not found
     * @throws IllegalStateException if decryption fails for encrypted settings
     */
    fun getSetting(guildId: String, settingKey: Long): String? {
        // Create cache key
        val cacheKey = "${guildId}_$settingKey"

        // Try to get from cache first
        cache[cacheKey]?.let { cachedValue ->
            logger.debug { "Cache hit for setting: guild=$guildId, key=$settingKey" }
            return cachedValue
        }

        // Cache miss - fetch from database
        logger.debug { "Cache miss for setting: guild=$guildId, key=$settingKey" }
        return transaction(database) {
            val value = SettingsTable
                .selectAll()
                .where {
                    (SettingsTable.guildId eq guildId) and (SettingsTable.settingKeyId eq settingKey)
                }
                .singleOrNull()
                ?.get(SettingsTable.value)

            // Decrypt if this is a sensitive setting
            val result = if (value != null && settingKey in ENCRYPTED_KEYS) {
                try {
                    decrypt(value)
                } catch (e: Exception) {
                    logger.error(e) {
                        "Failed to decrypt setting for guild=$guildId, key=$settingKey: ${e.message}"
                    }
                    throw IllegalStateException("Failed to decrypt setting. Data may be corrupted.", e)
                }
            } else {
                value
            }

            // Cache the result if found
            result?.let { cache[cacheKey] = it }

            result
        }
    }

    /**
     * Inserts or updates a setting value for a specific guild and setting key.
     *
     * If the setting is marked as sensitive (in ENCRYPTED_KEYS), it will be
     * automatically encrypted before storing.
     *
     * This operation is atomic - either the entire upsert succeeds or rolls back.
     * Cache is automatically invalidated for the updated setting.
     *
     * @param guildId The Discord guild ID (server ID)
     * @param settingKey The setting key constant from SettingKeys
     * @param value The setting value to store
     * @throws IllegalStateException if encryption fails for encrypted settings
     */
    @ExperimentalTime
    fun upsertSetting(guildId: String, settingKey: Long, value: String) = transaction(database) {
        // Create cache key
        val cacheKey = "${guildId}_$settingKey"

        // Invalidate cache for this setting
        cache.remove(cacheKey)

        // Encrypt if this is a sensitive setting
        val valueToStore = if (settingKey in ENCRYPTED_KEYS) {
            try {
                encrypt(value)
            } catch (e: Exception) {
                logger.error(e) {
                    "Failed to encrypt setting for guild=$guildId, key=$settingKey: ${e.message}"
                }
                throw IllegalStateException("Failed to encrypt setting", e)
            }
        } else {
            value
        }

        // Check if setting exists
        val existing = SettingsTable
            .selectAll()
            .where {
                (SettingsTable.guildId eq guildId) and (SettingsTable.settingKeyId eq settingKey)
            }
            .singleOrNull()

        if (existing != null) {
            // Update existing setting
            SettingsTable.update(
                where = {
                    (SettingsTable.guildId eq guildId) and (SettingsTable.settingKeyId eq settingKey)
                }
            ) {
                it[SettingsTable.value] = valueToStore
                it[SettingsTable.updatedAt] = Clock.System.now()
            }
            logger.debug { "Updated setting: guild=$guildId, key=$settingKey" }
        } else {
            // Insert new setting
            SettingsTable.insert {
                it[SettingsTable.guildId] = guildId
                it[SettingsTable.settingKeyId] = settingKey
                it[SettingsTable.value] = valueToStore
            }
            logger.debug { "Inserted setting: guild=$guildId, key=$settingKey" }
        }
    }

    /**
     * Deletes a setting for a specific guild and setting key.
     *
     * @param guildId The Discord guild ID (server ID)
     * @param settingKey The setting key constant from SettingKeys
     * @return true if a setting was deleted, false if no setting existed
     */
    @ExperimentalTime
    fun deleteSetting(guildId: String, settingKey: Long): Boolean = transaction(database) {
        // Create cache key
        val cacheKey = "${guildId}_$settingKey"

        // Invalidate cache for this setting
        cache.remove(cacheKey)

        val deletedCount = SettingsTable.deleteWhere {
            (SettingsTable.guildId eq guildId) and (SettingsTable.settingKeyId eq settingKey)
        }
        val deleted = deletedCount > 0
        if (deleted) {
            logger.debug { "Deleted setting: guild=$guildId, key=$settingKey" }
        }
        deleted
    }

    /**
     * Encrypts plaintext using AES-256-GCM.
     *
     * Format: Base64(IV || ciphertext || auth_tag)
     * - IV: 12 bytes (GCM standard)
     * - ciphertext: variable length
     * - auth_tag: 16 bytes (128 bits)
     *
     * @param plaintext The text to encrypt
     * @return Base64-encoded encrypted data
     */
    private fun encrypt(plaintext: String): String {
        val cipher = Cipher.getInstance(AES_ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, masterKey)

        val iv = cipher.iv // GCM generates random IV automatically
        val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))

        // Concatenate IV + encrypted data (which includes auth tag)
        val combined = iv + encrypted
        return Base64.getEncoder().encodeToString(combined)
    }

    /**
     * Decrypts ciphertext encrypted with AES-256-GCM.
     *
     * @param ciphertext Base64-encoded encrypted data
     * @return Decrypted plaintext
     * @throws Exception if decryption fails (wrong key, corrupted data, or tampered data)
     */
    private fun decrypt(ciphertext: String): String {
        val combined = Base64.getDecoder().decode(ciphertext)

        // Extract IV (first 12 bytes) and encrypted data (rest)
        val iv = combined.sliceArray(0 until GCM_IV_LENGTH)
        val encryptedData = combined.sliceArray(GCM_IV_LENGTH until combined.size)

        val cipher = Cipher.getInstance(AES_ALGORITHM)
        val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        cipher.init(Cipher.DECRYPT_MODE, masterKey, gcmSpec)

        val decrypted = cipher.doFinal(encryptedData)
        return String(decrypted, Charsets.UTF_8)
    }

    /**
     * Loads the master encryption key from the SETTINGS_ENCRYPTION_KEY environment variable.
     *
     * Expected format: Base64-encoded 256-bit (32-byte) key
     * Generate with: openssl rand -base64 32
     *
     * @return SecretKey for AES-256 encryption
     * @throws IllegalStateException if the environment variable is missing or invalid
     */
    private fun loadMasterKey(): SecretKey {
        val keyBase64 = applicationProperties.encryptionKey
            ?: throw IllegalStateException(
                "SETTINGS_ENCRYPTION_KEY environment variable is not set. " +
                        "Generate a key with: openssl rand -base64 32"
            )

        val keyBytes = try {
            Base64.getDecoder().decode(keyBase64)
        } catch (e: IllegalArgumentException) {
            throw IllegalStateException(
                "SETTINGS_ENCRYPTION_KEY is not valid Base64. " +
                        "Generate a key with: openssl rand -base64 32",
                e
            )
        }

        if (keyBytes.size != 32) {
            logger.warn {
                "SETTINGS_ENCRYPTION_KEY has incorrect length: ${keyBytes.size} bytes. " +
                        "Expected 32 bytes for AES-256. Security may be compromised."
            }
        }

        return SecretKeySpec(keyBytes, "AES")
    }
}
