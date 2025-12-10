package su.dunkan.config.encryption

import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan.exceptions.ConfigurationException
import su.dunkan.exceptions.ExceptionCategory
import su.dunkan.exceptions.ExceptionSeverity
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private val logger = KotlinLogging.logger {}

/**
 * Provides encryption and decryption for sensitive configuration properties.
 * Uses AES-GCM for authenticated encryption with additional data.
 */
class ConfigurationEncryption(private val encryptionKey: String?) {
    
    private val algorithm = "AES/GCM/NoPadding"
    private val keyAlgorithm = "AES"
    private val keySize = 256
    private val gcmTagLength = 16 // 128 bits
    private val ivLength = 12 // 96 bits for GCM
    
    private val secretKey: SecretKey? by lazy {
        encryptionKey?.let { deriveKey(it) }
    }
    
    /**
     * Encrypts a sensitive configuration value.
     */
    fun encrypt(value: String): String {
        if (secretKey == null) {
            logger.warn { "Encryption not configured, returning plaintext" }
            return value
        }
        
        return try {
            val cipher = Cipher.getInstance(algorithm)
            val keyGenerator = KeyGenerator.getInstance(keyAlgorithm)
            keyGenerator.init(keySize)
            
            // Generate random IV
            val iv = ByteArray(ivLength)
            java.security.SecureRandom().nextBytes(iv)
            
            val parameterSpec = GCMParameterSpec(gcmTagLength * 8, iv)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, parameterSpec)
            
            val encryptedBytes = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
            
            // Combine IV and encrypted data
            val combined = iv + encryptedBytes
            
            // Base64 encode for storage
            Base64.getEncoder().encodeToString(combined)
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to encrypt configuration value" }
            throw ConfigurationException(
                message = "Failed to encrypt configuration value",
                cause = e,
                category = ExceptionCategory.SECURITY,
                severity = ExceptionSeverity.HIGH,
                recoveryStrategy = "Check encryption key configuration"
            )
        }
    }
    
    /**
     * Decrypts a sensitive configuration value.
     */
    fun decrypt(encryptedValue: String): String {
        if (secretKey == null) {
            logger.warn { "Encryption not configured, returning as plaintext" }
            return encryptedValue
        }
        
        return try {
            val combined = Base64.getDecoder().decode(encryptedValue)
            
            if (combined.size < ivLength) {
                throw IllegalArgumentException("Invalid encrypted value format")
            }
            
            // Extract IV and encrypted data
            val iv = combined.sliceArray(0 until ivLength)
            val encryptedBytes = combined.sliceArray(ivLength until combined.size)
            
            val cipher = Cipher.getInstance(algorithm)
            val parameterSpec = GCMParameterSpec(gcmTagLength * 8, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, parameterSpec)
            
            val decryptedBytes = cipher.doFinal(encryptedBytes)
            
            String(decryptedBytes, Charsets.UTF_8)
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to decrypt configuration value" }
            throw ConfigurationException(
                message = "Failed to decrypt configuration value",
                cause = e,
                category = ExceptionCategory.SECURITY,
                severity = ExceptionSeverity.HIGH,
                recoveryStrategy = "Check encryption key and encrypted value format"
            )
        }
    }
    
    /**
     * Checks if a value appears to be encrypted.
     */
    fun isEncrypted(value: String): Boolean {
        return try {
            val decoded = Base64.getDecoder().decode(value)
            decoded.size >= ivLength
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * Masks a sensitive value for logging purposes.
     */
    fun maskValue(value: String, showLast: Int = 4): String {
        if (value.isBlank()) return value
        
        return if (value.length <= showLast) {
            "*".repeat(value.length)
        } else {
            "*".repeat(value.length - showLast) + value.takeLast(showLast)
        }
    }
    
    /**
     * Generates a new encryption key.
     */
    fun generateKey(): String {
        return try {
            val keyGenerator = KeyGenerator.getInstance(keyAlgorithm)
            keyGenerator.init(keySize)
            val secretKey = keyGenerator.generateKey()
            
            Base64.getEncoder().encodeToString(secretKey.encoded)
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to generate encryption key" }
            throw ConfigurationException(
                message = "Failed to generate encryption key",
                cause = e,
                category = ExceptionCategory.SECURITY,
                severity = ExceptionSeverity.CRITICAL,
                recoveryStrategy = "Check Java Cryptography Extension (JCE) installation"
            )
        }
    }
    
    /**
     * Validates that the encryption key is properly formatted.
     */
    fun validateKey(key: String): Boolean {
        return try {
            val decoded = Base64.getDecoder().decode(key)
            decoded.size == keySize / 8 // 256 bits = 32 bytes
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * Derives a secret key from the provided key string.
     */
    private fun deriveKey(keyString: String): SecretKey {
        return try {
            val keyBytes = if (validateKey(keyString)) {
                Base64.getDecoder().decode(keyString)
            } else {
                // If not a valid base64 key, use the string directly (not recommended for production)
                logger.warn { "Using non-base64 encryption key, consider generating a proper key" }
                keyString.toByteArray(Charsets.UTF_8).copyOf(keySize / 8)
            }
            
            SecretKeySpec(keyBytes, keyAlgorithm)
            
        } catch (e: Exception) {
            logger.error(e) { "Failed to derive encryption key" }
            throw ConfigurationException(
                message = "Failed to derive encryption key",
                cause = e,
                category = ExceptionCategory.SECURITY,
                severity = ExceptionSeverity.CRITICAL,
                recoveryStrategy = "Provide a valid base64-encoded AES-256 key"
            )
        }
    }
    
    /**
     * Gets encryption status information.
     */
    fun getEncryptionStatus(): EncryptionStatus {
        return EncryptionStatus(
            isConfigured = secretKey != null,
            algorithm = algorithm,
            keySize = if (secretKey != null) keySize else null,
            isKeyValid = encryptionKey?.let { validateKey(it) } ?: false
        )
    }
    
    companion object {
        /**
         * Creates an encryption instance with the provided key.
         */
        fun withKey(key: String?): ConfigurationEncryption {
            return ConfigurationEncryption(key)
        }
        
        /**
         * Creates an encryption instance using system property.
         * @deprecated Use dependency injection with ApplicationConfiguration instead
         */
        @Deprecated("Use dependency injection with ApplicationConfiguration instead")
        fun fromSystemProperty(): ConfigurationEncryption {
            val key = System.getProperty("reppo.encryption.key")
                ?: System.getenv("REPPO_ENCRYPTION_KEY")
            return ConfigurationEncryption(key)
        }
        
        /**
         * Checks if encryption is available in the current JVM.
         */
        fun isEncryptionAvailable(): Boolean {
            return try {
                Cipher.getInstance(algorithm)
                KeyGenerator.getInstance(keyAlgorithm)
                true
            } catch (e: Exception) {
                logger.error(e) { "Encryption not available in current JVM" }
                false
            }
        }
    }
}

/**
 * Encryption status information.
 */
data class EncryptionStatus(
    val isConfigured: Boolean,
    val algorithm: String,
    val keySize: Int?,
    val isKeyValid: Boolean
) {
    fun getSummary(): String {
        return when {
            !isConfigured -> "Encryption not configured"
            !isKeyValid -> "Encryption configured but key is invalid"
            else -> "Encryption configured with $algorithm ($keySize bits)"
        }
    }
}

/**
 * Configuration property encryptor that handles sensitive fields.
 */
class ConfigurationPropertyEncryptor(private val encryption: ConfigurationEncryption) {
    
    private val sensitiveFields = setOf(
        "token", "api_key", "password", "secret", "private_key",
        "encryption_key", "moderator_public_keys"
    )
    
    /**
     * Encrypts a configuration property if it's sensitive.
     */
    fun encryptProperty(fieldName: String, value: String): String {
        return if (isSensitiveField(fieldName)) {
            if (encryption.isEncrypted(value)) {
                value // Already encrypted
            } else {
                encryption.encrypt(value)
            }
        } else {
            value
        }
    }
    
    /**
     * Decrypts a configuration property if it's encrypted.
     */
    fun decryptProperty(fieldName: String, value: String): String {
        return if (isSensitiveField(fieldName) && encryption.isEncrypted(value)) {
            encryption.decrypt(value)
        } else {
            value
        }
    }
    
    /**
     * Masks a configuration property for logging.
     */
    fun maskProperty(fieldName: String, value: String): String {
        return if (isSensitiveField(fieldName)) {
            encryption.maskValue(value)
        } else {
            value
        }
    }
    
    /**
     * Checks if a field should be treated as sensitive.
     */
    private fun isSensitiveField(fieldName: String): Boolean {
        val lowerFieldName = fieldName.lowercase()
        return sensitiveFields.any { sensitive -> 
            lowerFieldName.contains(sensitive) 
        }
    }
    
    /**
     * Processes a configuration map, encrypting sensitive values.
     */
    fun encryptConfiguration(config: Map<String, Any>): Map<String, Any> {
        return config.mapValues { (key, value) ->
            when (value) {
                is String -> encryptProperty(key, value)
                else -> value
            }
        }
    }
    
    /**
     * Processes a configuration map, decrypting sensitive values.
     */
    fun decryptConfiguration(config: Map<String, Any>): Map<String, Any> {
        return config.mapValues { (key, value) ->
            when (value) {
                is String -> decryptProperty(key, value)
                else -> value
            }
        }
    }
}