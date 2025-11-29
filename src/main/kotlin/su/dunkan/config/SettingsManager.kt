package su.dunkan.config

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.registerKotlinModule
import io.github.oshai.kotlinlogging.KotlinLogging
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardOpenOption
import java.time.LocalDateTime
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write

private val logger = KotlinLogging.logger {}

/**
 * Thread-safe manager for persistent JSON settings.
 * Handles loading, saving, and validation of configuration with environment variable fallback.
 */
class SettingsManager(
    private val settingsFilePath: String = "settings.json"
) {
    private val changeListeners = mutableListOf<(Settings) -> Unit>()
    private val objectMapper = ObjectMapper()
        .registerKotlinModule()
        .registerModule(JavaTimeModule())
    
    private val settingsLock = ReentrantReadWriteLock()
    private var cachedSettings: Settings? = null
    private val settingsFile: Path = Paths.get(settingsFilePath)
    
    init {
        logger.info { "SettingsManager initialized with file path: $settingsFilePath" }
        ensureSettingsFileExists()
    }
    
    /**
     * Gets current settings, loading from file if necessary.
     */
    fun getSettings(): Settings {
        return settingsLock.read {
            cachedSettings ?: loadSettings().also { cachedSettings = it }
        }
    }
    
    /**
     * Updates settings and persists to file.
     */
    fun updateSettings(updater: (Settings) -> Settings): Boolean {
        return settingsLock.write {
            try {
                val currentSettings = getSettings()
                val updatedSettings = updater(currentSettings).copy(
                    metadata = currentSettings.metadata.copy(
                        updatedAt = LocalDateTime.now()
                    )
                )
                
                if (validateSettings(updatedSettings)) {
                    saveSettings(updatedSettings)
                    cachedSettings = updatedSettings
                    logger.info { "Settings updated successfully" }
                    
                    // Notify listeners of configuration change
                    notifyChangeListeners(updatedSettings)
                    true
                } else {
                    logger.error { "Settings validation failed" }
                    false
                }
            } catch (e: Exception) {
                logger.error(e) { "Failed to update settings: ${e.message}" }
                false
            }
        }
    }
    
    /**
     * Gets shadow copy channel ID with environment variable fallback.
     */
    fun getShadowCopyChannelId(): String? {
        val settings = getSettings()
        return settings.shadowCopy.channelId 
            ?: System.getenv("SHADOW_COPY_CHANNEL_ID")
    }
    
    /**
     * Updates shadow copy channel ID.
     */
    fun updateShadowCopyChannelId(channelId: String): Boolean {
        return updateSettings { settings ->
            settings.copy(
                shadowCopy = settings.shadowCopy.copy(channelId = channelId)
            )
        }
    }
    
    /**
     * Gets moderator public keys.
     */
    fun getModeratorPublicKeys(): Map<String, String> {
        return getSettings().verification.moderatorPublicKeys
    }
    
    /**
     * Adds or updates a moderator public key.
     */
    fun addModeratorPublicKey(discordId: String, publicKey: String): Boolean {
        return updateSettings { settings ->
            val updatedKeys = settings.verification.moderatorPublicKeys + (discordId to publicKey)
            settings.copy(
                verification = settings.verification.copy(
                    moderatorPublicKeys = updatedKeys
                )
            )
        }
    }
    
    /**
     * Removes a moderator public key.
     */
    fun removeModeratorPublicKey(discordId: String): Boolean {
        return updateSettings { settings ->
            val updatedKeys = settings.verification.moderatorPublicKeys - discordId
            settings.copy(
                verification = settings.verification.copy(
                    moderatorPublicKeys = updatedKeys
                )
            )
        }
    }
    
    /**
     * Validates settings file and configuration.
     */
    fun validateConfiguration(): Boolean {
        return try {
            val settings = getSettings()
            validateSettings(settings) && validateFilePermissions()
        } catch (e: Exception) {
            logger.error(e) { "Configuration validation failed: ${e.message}" }
            false
        }
    }
    
    /**
     * Reloads settings from file.
     */
    fun reloadSettings(): Boolean {
        return settingsLock.write {
            try {
                cachedSettings = loadSettings()
                logger.info { "Settings reloaded successfully" }
                true
            } catch (e: Exception) {
                logger.error(e) { "Failed to reload settings: ${e.message}" }
                false
            }
        }
    }
    
    /**
     * Ensures settings file exists, creates with defaults if not.
     */
    private fun ensureSettingsFileExists() {
        if (!Files.exists(settingsFile)) {
            logger.info { "Settings file not found, creating with defaults" }
            val defaultSettings = Settings.defaults()
            
            // Check if we should migrate from environment variables
            val envShadowChannel = System.getenv("SHADOW_COPY_CHANNEL_ID")
            if (envShadowChannel != null) {
                logger.info { "Migrating shadow copy channel from environment variable" }
                val migratedSettings = defaultSettings.copy(
                    shadowCopy = defaultSettings.shadowCopy.copy(channelId = envShadowChannel),
                    metadata = defaultSettings.metadata.copy(
                        migratedFromEnv = true
                    )
                )
                saveSettings(migratedSettings)
                cachedSettings = migratedSettings
            } else {
                saveSettings(defaultSettings)
                cachedSettings = defaultSettings
            }
        }
    }
    
    /**
     * Loads settings from file.
     */
    private fun loadSettings(): Settings {
        return try {
            val jsonContent = Files.readString(settingsFile)
            objectMapper.readValue(jsonContent, Settings::class.java)
        } catch (e: Exception) {
            logger.error(e) { "Failed to load settings, using defaults: ${e.message}" }
            Settings.defaults()
        }
    }
    
    /**
     * Saves settings to file.
     */
    private fun saveSettings(settings: Settings) {
        try {
            val jsonContent = objectMapper.writerWithDefaultPrettyPrinter()
                .writeValueAsString(settings)
            
            Files.writeString(
                settingsFile,
                jsonContent,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE
            )
            
            logger.debug { "Settings saved to file: $settingsFilePath" }
        } catch (e: Exception) {
            logger.error(e) { "Failed to save settings: ${e.message}" }
            throw e
        }
    }
    
    /**
     * Validates settings structure and values.
     */
    private fun validateSettings(settings: Settings): Boolean {
        return try {
            // Validate shadow copy settings
            if (settings.shadowCopy.channelId != null) {
                if (settings.shadowCopy.channelId.isBlank()) {
                    logger.warn { "Shadow copy channel ID is blank" }
                    return false
                }
            }
            
            // Validate verification settings
            settings.verification.moderatorPublicKeys.forEach { (discordId, publicKey) ->
                if (discordId.isBlank() || publicKey.isBlank()) {
                    logger.warn { "Invalid moderator key entry: discordId=$discordId" }
                    return false
                }
            }
            
            // Validate logging settings
            if (settings.logging.datasetPath.isBlank()) {
                logger.warn { "Dataset path is blank" }
                return false
            }
            
            true
        } catch (e: Exception) {
            logger.error(e) { "Settings validation error: ${e.message}" }
            false
        }
    }
    
    /**
     * Validates file permissions for settings directory.
     */
    private fun validateFilePermissions(): Boolean {
        return try {
            val parentDir = settingsFile.parent ?: return false
            
            if (!Files.exists(parentDir)) {
                Files.createDirectories(parentDir)
            }
            
            // Test write permissions
            val testFile = parentDir.resolve(".settings_test")
            Files.writeString(testFile, "test")
            Files.deleteIfExists(testFile)
            
            true
        } catch (e: Exception) {
            logger.error(e) { "File permissions validation failed: ${e.message}" }
            false
        }
    }
    
    /**
     * Adds a listener for configuration changes.
     */
    fun addChangeListener(listener: (Settings) -> Unit) {
        synchronized(changeListeners) {
            changeListeners.add(listener)
        }
    }
    
    /**
     * Removes a configuration change listener.
     */
    fun removeChangeListener(listener: (Settings) -> Unit) {
        synchronized(changeListeners) {
            changeListeners.remove(listener)
        }
    }
    
    /**
     * Notifies all listeners of configuration changes.
     */
    private fun notifyChangeListeners(settings: Settings) {
        synchronized(changeListeners) {
            changeListeners.forEach { listener ->
                try {
                    listener(settings)
                } catch (e: Exception) {
                    logger.error(e) { "Error notifying settings change listener: ${e.message}" }
                }
            }
        }
    }
}