package su.dunkan.exceptions

import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

/**
 * Base exception class for all application-specific errors.
 * Provides common functionality for error handling, logging, and recovery.
 */
abstract class BaseException(
    message: String,
    cause: Throwable? = null,
    val errorCode: String? = null,
    val severity: ErrorSeverity = ErrorSeverity.ERROR,
    val category: ErrorCategory = ErrorCategory.GENERAL,
    val recoverable: Boolean = true,
    val context: Map<String, Any> = emptyMap()
) : Exception(message, cause) {
    
    /**
     * Gets a user-friendly error message.
     */
    abstract fun getUserMessage(): String
    
    /**
     * Gets a detailed error message for debugging.
     */
    open fun getDebugMessage(): String {
        return buildString {
            append("${this@BaseException::class.simpleName}: $message")
            errorCode?.let { append("\n  Error Code: $it") }
            append("\n  Severity: $severity")
            append("\n  Category: $category")
            append("\n  Recoverable: $recoverable")
            
            if (context.isNotEmpty()) {
                append("\n  Context:")
                context.forEach { (key, value) ->
                    append("\n    $key: $value")
                }
            }
            
            cause?.let { append("\n  Caused by: ${it.message}") }
        }
    }
    
    /**
     * Gets recovery suggestions for this error.
     */
    abstract fun getRecoverySuggestions(): List<String>
    
    /**
     * Logs the exception with appropriate level.
     */
    fun log() {
        when (severity) {
            ErrorSeverity.TRACE -> logger.trace(getDebugMessage(), cause)
            ErrorSeverity.DEBUG -> logger.debug(getDebugMessage(), cause)
            ErrorSeverity.INFO -> logger.info(getDebugMessage(), cause)
            ErrorSeverity.WARN -> logger.warn(getDebugMessage(), cause)
            ErrorSeverity.ERROR -> logger.error(getDebugMessage(), cause)
            ErrorSeverity.FATAL -> logger.error(getDebugMessage(), cause)
        }
    }
    
    /**
     * Checks if this error is recoverable.
     */
    fun isRecoverable(): Boolean = recoverable
    
    /**
     * Gets the error context as a string.
     */
    fun getContextString(): String {
        return if (context.isEmpty()) {
            "No context available"
        } else {
            context.map { (key, value) -> "$key=$value" }.joinToString(", ")
        }
    }
    
    /**
     * Creates a copy with additional context.
     */
    fun withContext(additionalContext: Map<String, Any>): BaseException {
        return when (this) {
            is ConfigurationException -> copy(context = context + additionalContext)
            is DatabaseException -> copy(context = context + additionalContext)
            else -> throw UnsupportedOperationException("Cannot add context to ${this::class.simpleName}")
        }
    }
    
    /**
     * Creates a copy with different severity.
     */
    fun withSeverity(severity: ErrorSeverity): BaseException {
        return when (this) {
            is ConfigurationException -> copy(severity = severity)
            is DatabaseException -> copy(severity = severity)
            else -> throw UnsupportedOperationException("Cannot change severity for ${this::class.simpleName}")
        }
    }
    
    /**
     * Error severity levels.
     */
    enum class ErrorSeverity {
        TRACE, DEBUG, INFO, WARN, ERROR, FATAL
    }
    
    /**
     * Error categories for classification.
     */
    enum class ErrorCategory {
        GENERAL, CONFIGURATION, DATABASE, NETWORK, AUTHENTICATION, 
        VALIDATION, BUSINESS_LOGIC, SYSTEM, EXTERNAL_SERVICE
    }
}

/**
 * Exception for unexpected system errors.
 */
class SystemException(
    message: String,
    cause: Throwable? = null,
    errorCode: String? = null,
    severity: BaseException.ErrorSeverity = BaseException.ErrorSeverity.ERROR,
    context: Map<String, Any> = emptyMap()
) : BaseException(message, cause, errorCode, severity, BaseException.ErrorCategory.SYSTEM, true, context) {
    
    override fun getUserMessage(): String {
        return when {
            message?.contains("memory", ignoreCase = true) == true -> 
                "System is running low on memory. Please try again later."
            message?.contains("disk", ignoreCase = true) == true -> 
                "System is running low on disk space. Please contact administrator."
            message?.contains("permission", ignoreCase = true) == true -> 
                "System permission error. Please contact administrator."
            else -> "A system error occurred. Please try again or contact support."
        }
    }
    
    override fun getRecoverySuggestions(): List<String> {
        return when {
            message?.contains("memory", ignoreCase = true) == true -> listOf(
                "Close other applications",
                "Restart the application",
                "Contact system administrator"
            )
            message?.contains("disk", ignoreCase = true) == true -> listOf(
                "Free up disk space",
                "Contact system administrator",
                "Check file permissions"
            )
            message?.contains("permission", ignoreCase = true) == true -> listOf(
                "Run as administrator",
                "Check file permissions",
                "Contact system administrator"
            )
            else -> listOf(
                "Restart the application",
                "Check system logs",
                "Contact support"
            )
        }
    }
}

/**
 * Exception for validation errors.
 */
class ValidationException(
    message: String,
    cause: Throwable? = null,
    val fieldName: String? = null,
    val fieldValue: Any? = null,
    val validationRule: String? = null,
    context: Map<String, Any> = emptyMap()
) : BaseException(
    message = message,
    cause = cause,
    severity = BaseException.ErrorSeverity.ERROR,
    category = BaseException.ErrorCategory.VALIDATION,
    recoverable = true,
    context = context + buildMap {
        fieldName?.let { put("fieldName", it) }
        fieldValue?.let { put("fieldValue", it) }
        validationRule?.let { put("validationRule", it) }
    }
) {
    
    override fun getUserMessage(): String {
        return when {
            fieldName != null -> {
                "Validation failed for '$fieldName': ${message.substringAfter(": ")}"
            }
            else -> "Validation error: ${message.substringAfter(": ")}"
        }
    }
    
    override fun getRecoverySuggestions(): List<String> {
        return when {
            fieldName != null -> listOf(
                "Check the value for '$fieldName'",
                "Ensure the value meets the required format",
                "Refer to documentation for valid values"
            )
            validationRule != null -> listOf(
                "Follow the validation rule: $validationRule",
                "Check input format requirements",
                "Refer to validation documentation"
            )
            else -> listOf(
                "Check all input values",
                "Ensure all required fields are provided",
                "Refer to API documentation"
            )
        }
    }
}