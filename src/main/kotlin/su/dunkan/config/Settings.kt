package su.dunkan.config

import com.fasterxml.jackson.annotation.JsonProperty
import com.fasterxml.jackson.databind.annotation.JsonDeserialize
import com.fasterxml.jackson.databind.annotation.JsonSerialize
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer
import java.time.LocalDateTime

/**
 * Main settings data class for persistent JSON configuration.
 * Contains all server configuration including shadow copy channel and moderator keys.
 */
data class Settings(
    @param:JsonProperty("shadow_copy")
    val shadowCopy: ShadowCopySettings = ShadowCopySettings(),
    
    @param:JsonProperty("verification")
    val verification: VerificationSettings = VerificationSettings(),
    
    @param:JsonProperty("logging")
    val logging: LoggingSettings = LoggingSettings(),
    
    @param:JsonProperty("metadata")
    val metadata: MetadataSettings = MetadataSettings()
) {
    companion object {
        /**
         * Creates default settings instance.
         */
        fun defaults(): Settings = Settings()
    }
}

/**
 * Shadow copy configuration settings.
 */
data class ShadowCopySettings(
    @param:JsonProperty("channel_id")
    val channelId: String? = null,
    
    @param:JsonProperty("enabled")
    val enabled: Boolean = true
)

/**
 * Verification and moderator configuration settings.
 */
data class VerificationSettings(
    @param:JsonProperty("moderator_public_keys")
    val moderatorPublicKeys: Map<String, String> = emptyMap(),
    
    @param:JsonProperty("require_verification")
    val requireVerification: Boolean = true
)

/**
 * Logging configuration settings.
 */
data class LoggingSettings(
    @param:JsonProperty("dataset_path")
    val datasetPath: String = "dataset",
    
    @param:JsonProperty("log_level")
    val logLevel: String = "INFO",
    
    @param:JsonProperty("enable_json_logging")
    val enableJsonLogging: Boolean = true
)

/**
 * Metadata for settings file tracking and versioning.
 */
data class MetadataSettings(
    @param:JsonProperty("version")
    val version: String = "1.0.0",
    
    @param:JsonProperty("created_at")
    @param:JsonSerialize(using = LocalDateTimeSerializer::class)
    @param:JsonDeserialize(using = LocalDateTimeDeserializer::class)
    val createdAt: LocalDateTime = LocalDateTime.now(),
    
    @param:JsonProperty("updated_at")
    @param:JsonSerialize(using = LocalDateTimeSerializer::class)
    @param:JsonDeserialize(using = LocalDateTimeDeserializer::class)
    val updatedAt: LocalDateTime = LocalDateTime.now(),
    
    @param:JsonProperty("migrated_from_env")
    val migratedFromEnv: Boolean = false
)