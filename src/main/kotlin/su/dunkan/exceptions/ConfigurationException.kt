package su.dunkan.exceptions

/**
 * Exception thrown when configuration validation fails or configuration is invalid.
 * Provides detailed information about configuration errors.
 */
class ConfigurationException(
    message: String,
    cause: Throwable? = null,
    val fieldName: String? = null,
    val fieldValue: Any? = null,
    val expectedType: String? = null,
    errorCode: String? = null,
    severity: BaseException.ErrorSeverity = BaseException.ErrorSeverity.ERROR,
    context: Map<String, Any> = emptyMap()
) : BaseException(message, cause, errorCode, severity, BaseException.ErrorCategory.CONFIGURATION, true, 
    context + buildMap {
        fieldName?.let { put("fieldName", it) }
        fieldValue?.let { put("fieldValue", it) }
        expectedType?.let { put("expectedType", it) }
    }
) {
    
    /**
     * Creates a configuration exception for a specific field.
     */
    constructor(
        fieldName: String,
        fieldValue: Any?,
        expectedType: String,
        message: String
    ) : this(
        message = "Invalid configuration for field '$fieldName': $message",
        fieldName = fieldName,
        fieldValue = fieldValue,
        expectedType = expectedType
    )
    
    /**
     * Creates a configuration exception for a missing required field.
     */
    constructor(
        fieldName: String,
        message: String = "Required configuration field is missing"
    ) : this(
        message = "Missing required configuration field '$fieldName': $message",
        fieldName = fieldName
    )
    
    /**
     * Creates a configuration exception for an invalid value.
     */
    constructor(
        fieldName: String,
        fieldValue: Any?,
        validValues: Collection<String>,
        message: String = "Invalid value"
    ) : this(
        message = "Invalid value for field '$fieldName': $message. Valid values are: ${validValues.joinToString()}",
        fieldName = fieldName,
        fieldValue = fieldValue
    )
    
    /**
     * Gets a user-friendly error message.
     */
    override fun getUserMessage(): String {
        return when {
            fieldName != null && fieldValue != null -> {
                "Configuration error in '$fieldName': value '$fieldValue' is invalid. ${message.substringAfter(": ")}"
            }
            fieldName != null -> {
                "Configuration error in '$fieldName': ${message.substringAfter(": ")}"
            }
            else -> message
        }
    }
    
    /**
     * Gets recovery suggestions for this error.
     */
    override fun getRecoverySuggestions(): List<String> {
        return when {
            fieldName != null -> listOf(
                "Check the configuration value for '$fieldName'",
                "Ensure the value meets the required format",
                "Refer to configuration documentation"
            )
            expectedType != null -> listOf(
                "Ensure the value is of type: $expectedType",
                "Check configuration format requirements",
                "Refer to type documentation"
            )
            else -> listOf(
                "Check all configuration values",
                "Ensure all required fields are provided",
                "Refer to configuration documentation"
            )
        }
    }
    
    /**
     * Creates a copy with additional context.
     */
    fun copy(
        message: String = this.message,
        cause: Throwable? = this.cause,
        fieldName: String? = this.fieldName,
        fieldValue: Any? = this.fieldValue,
        expectedType: String? = this.expectedType,
        errorCode: String? = this.errorCode,
        severity: BaseException.ErrorSeverity = this.severity,
        context: Map<String, Any> = this.context
    ): ConfigurationException {
        return ConfigurationException(message, cause, fieldName, fieldValue, expectedType, errorCode, severity, context)
    }
}