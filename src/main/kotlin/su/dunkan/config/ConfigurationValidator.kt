package su.dunkan.config

import io.github.oshai.kotlinlogging.KotlinLogging
import su.dunkan.exceptions.ConfigurationException
import su.dunkan.exceptions.ValidationException

private val logger = KotlinLogging.logger {}

/**
 * Validates configuration objects and provides detailed error reporting.
 * Ensures all configuration meets business rules and constraints.
 */
class ConfigurationValidator {
    
    /**
     * Validates complete application configuration.
     */
    fun validateApplicationConfiguration(config: ApplicationConfiguration): ValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        
        // Validate individual components
        val discordResult = validateDiscordConfiguration(config.discord)
        val llmResult = validateLLMConfiguration(config.llm)
        val loggingResult = validateLoggingConfiguration(config.logging)
        val databaseResult = validateDatabaseConfiguration(config.database)
        
        errors.addAll(discordResult.errors)
        errors.addAll(llmResult.errors)
        errors.addAll(loggingResult.errors)
        errors.addAll(databaseResult.errors)
        
        warnings.addAll(discordResult.warnings)
        warnings.addAll(llmResult.warnings)
        warnings.addAll(loggingResult.warnings)
        warnings.addAll(databaseResult.warnings)
        
        // Cross-component validation
        validateCrossComponentDependencies(config, errors, warnings)
        
        return ValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings
        )
    }
    
    /**
     * Validates Discord configuration.
     */
    fun validateDiscordConfiguration(config: DiscordConfiguration): ValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        
        try {
            config.validate()
        } catch (e: ConfigurationException) {
            errors.add(e.message ?: "Discord configuration validation failed")
        }
        
        // Additional business rules
        if (config.botToken.length < 50) {
            warnings.add("Discord bot token seems unusually short")
        }
        
        if (config.shadowCopyChannelId != null && config.shadowCopyChannelId.length < 15) {
            warnings.add("Shadow copy channel ID seems unusually short")
        }
        
        if (config.maxMessagesPerBatch > 1000) {
            warnings.add("Large batch size may cause rate limiting issues")
        }
        
        return ValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings
        )
    }
    
    /**
     * Validates LLM configuration.
     */
    fun validateLLMConfiguration(config: LLMConfiguration): ValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        
        try {
            config.validate()
        } catch (e: ConfigurationException) {
            errors.add(e.message ?: "LLM configuration validation failed")
        }
        
        // Additional business rules
        if (config.temperature > 0.8) {
            warnings.add("High temperature may produce inconsistent results")
        }
        
        if (config.maxTokens > 500) {
            warnings.add("Large token limit may increase costs and latency")
        }
        
        if (config.maxRetries > 5) {
            warnings.add("High retry count may cause long delays on failures")
        }
        
        if (config.apiTimeout > 60000) {
            warnings.add("Very long timeout may mask underlying issues")
        }
        
        return ValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings
        )
    }
    
    /**
     * Validates logging configuration.
     */
    fun validateLoggingConfiguration(config: LoggingConfiguration): ValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        
        try {
            config.validate()
        } catch (e: ConfigurationException) {
            errors.add(e.message ?: "Logging configuration validation failed")
        }
        
        // Additional business rules
        if (config.maxLogFileSizeMb > 1000) {
            warnings.add("Very large log files may impact performance")
        }
        
        if (config.maxLogFiles > 50) {
            warnings.add("High number of log files may consume significant disk space")
        }
        
        if (config.logLevel == "TRACE" && !config.enableDebugLogging) {
            warnings.add("TRACE log level without debug logging may be excessive")
        }
        
        return ValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings
        )
    }
    
    /**
     * Validates database configuration.
     */
    fun validateDatabaseConfiguration(config: DatabaseConfiguration): ValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        
        try {
            config.validate()
        } catch (e: ConfigurationException) {
            errors.add(e.message ?: "Database configuration validation failed")
        }
        
        // Additional business rules
        if (config.maximumPoolSize > 50) {
            warnings.add("Large connection pool may consume significant resources")
        }
        
        if (config.connectionTimeout > 120000) {
            warnings.add("Very long connection timeout may delay error detection")
        }
        
        if (config.jdbcUrl.contains("memory") && !config.inMemory) {
            warnings.add("Memory database detected but inMemory flag is false")
        }
        
        return ValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings
        )
    }
    
    /**
     * Validates cross-component dependencies and constraints.
     */
    private fun validateCrossComponentDependencies(
        config: ApplicationConfiguration,
        errors: MutableList<String>,
        warnings: MutableList<String>
    ) {
        // Discord and LLM integration
        if (config.discord.useKoogClassifier && config.llm.provider != "openrouter") {
            warnings.add("Koog classifier works best with OpenRouter provider")
        }
        
        // Logging and performance
        if (config.logging.enablePerformanceLogging && !config.logging.enableDebugLogging) {
            warnings.add("Performance logging without debug logging may be limited")
        }
        
        // Database and performance
        if (config.database.maximumPoolSize < 5 && config.discord.maxMessagesPerBatch > 500) {
            warnings.add("Small database pool with large batch size may cause bottlenecks")
        }
        
        // Production readiness checks
        if (!config.isProductionReady()) {
            val issues = mutableListOf<String>()
            
            if (!config.discord.isProductionReady()) {
                issues.add("Discord configuration not production-ready")
            }
            
            if (!config.llm.isProductionReady()) {
                issues.add("LLM configuration not production-ready")
            }
            
            if (!config.database.isProductionReady()) {
                issues.add("Database configuration not production-ready")
            }
            
            if (issues.isNotEmpty()) {
                warnings.add("Configuration not production-ready: ${issues.joinToString(", ")}")
            }
        }
    }
    
    /**
     * Result of configuration validation.
     */
    data class ValidationResult(
        val isValid: Boolean,
        val errors: List<String>,
        val warnings: List<String>
    ) {
        fun hasErrors(): Boolean = errors.isNotEmpty()
        fun hasWarnings(): Boolean = warnings.isNotEmpty()
        fun getSummary(): String {
            return when {
                hasErrors() && hasWarnings() -> "Validation failed with ${errors.size} errors and ${warnings.size} warnings"
                hasErrors() -> "Validation failed with ${errors.size} errors"
                hasWarnings() -> "Validation passed with ${warnings.size} warnings"
                else -> "Validation passed successfully"
            }
        }
    }
}