package su.dunkan.config.validation

import kotlin.reflect.KProperty

/**
 * Configuration validation annotations for YAML properties.
 * Provides declarative validation rules for configuration fields.
 */

/**
 * Marks a configuration field as required.
 */
@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.RUNTIME)
annotation class Required(
    val message: String = "This field is required",
    val allowEmpty: Boolean = false
)

/**
 * Validates that a string field matches a specific pattern.
 */
@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.RUNTIME)
annotation class Pattern(
    val regex: String,
    val message: String = "Field does not match required pattern"
)

/**
 * Validates that a numeric field is within a specific range.
 */
@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.RUNTIME)
annotation class Range(
    val min: Double = Double.MIN_VALUE,
    val max: Double = Double.MAX_VALUE,
    val message: String = "Field value is out of allowed range"
)

/**
 * Validates that a string field has a minimum length.
 */
@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.RUNTIME)
annotation class MinLength(
    val value: Int,
    val message: String = "Field is too short"
)

/**
 * Validates that a string field has a maximum length.
 */
@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.RUNTIME)
annotation class MaxLength(
    val value: Int,
    val message: String = "Field is too long"
)

/**
 * Validates that a field is one of the allowed values.
 */
@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.RUNTIME)
annotation class AllowedValues(
    val values: Array<String>,
    val message: String = "Field value is not allowed"
)

/**
 * Marks a field as sensitive (should be encrypted or masked in logs).
 */
@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.RUNTIME)
annotation class Sensitive(
    val maskChar: Char = '*',
    val showLast: Int = 4
)

/**
 * Validates that a URL field is properly formatted.
 */
@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.RUNTIME)
annotation class Url(
    val protocols: Array<String> = ["http", "https"],
    val message: String = "Field must be a valid URL"
)

/**
 * Validates that a field represents a valid Discord ID.
 */
@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.RUNTIME)
annotation class DiscordId(
    val message: String = "Field must be a valid Discord ID (snowflake)"
)

/**
 * Validates that a file path field is valid and accessible.
 */
@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.RUNTIME)
annotation class FilePath(
    val mustExist: Boolean = false,
    val mustBeWritable: Boolean = false,
    val message: String = "Field must be a valid file path"
)

/**
 * Validates that a field represents a valid JDBC URL.
 */
@Target(AnnotationTarget.FIELD, AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.RUNTIME)
annotation class JdbcUrl(
    val allowedDrivers: Array<String> = ["sqlite", "mysql", "postgresql"],
    val message: String = "Field must be a valid JDBC URL"
)

/**
 * Configuration validation result.
 */
data class ValidationResult(
    val isValid: Boolean,
    val errors: List<ValidationError> = emptyList(),
    val warnings: List<ValidationWarning> = emptyList()
) {
    companion object {
        fun valid() = ValidationResult(true)
        fun invalid(errors: List<ValidationError>) = ValidationResult(false, errors)
        fun withWarnings(warnings: List<ValidationWarning>) = ValidationResult(true, warnings = warnings)
    }
}

/**
 * Represents a validation error.
 */
data class ValidationError(
    val field: String,
    val message: String,
    val value: Any?,
    val annotation: String
)

/**
 * Represents a validation warning.
 */
data class ValidationWarning(
    val field: String,
    val message: String,
    val value: Any?,
    val recommendation: String?
)

/**
 * Configuration validator that processes validation annotations.
 */
object ConfigurationValidator {
    
    /**
     * Validates an object using its validation annotations.
     */
    fun <T : Any> validate(obj: T): ValidationResult {
        val errors = mutableListOf<ValidationError>()
        val warnings = mutableListOf<ValidationWarning>()
        
        obj::class.members.forEach { member ->
            if (member is KProperty<*>) {
                val value = member.getter.call(obj)
                val fieldName = member.name
                
                // Process validation annotations
                member.annotations.forEach { annotation ->
                    when (annotation) {
                        is Required -> validateRequired(annotation, fieldName, value, errors)
                        is Pattern -> validatePattern(annotation, fieldName, value, errors)
                        is Range -> validateRange(annotation, fieldName, value, errors)
                        is MinLength -> validateMinLength(annotation, fieldName, value, errors)
                        is MaxLength -> validateMaxLength(annotation, fieldName, value, errors)
                        is AllowedValues -> validateAllowedValues(annotation, fieldName, value, errors)
                        is Url -> validateUrl(annotation, fieldName, value, errors)
                        is DiscordId -> validateDiscordId(annotation, fieldName, value, errors)
                        is FilePath -> validateFilePath(annotation, fieldName, value, errors, warnings)
                        is JdbcUrl -> validateJdbcUrl(annotation, fieldName, value, errors)
                        is Sensitive -> {
                            // Sensitive fields don't validate, but we might want to log warnings
                            if (value != null && value.toString().isNotBlank()) {
                                warnings.add(ValidationWarning(
                                    field = fieldName,
                                    message = "Sensitive field contains data",
                                    value = maskSensitiveValue(value.toString(), annotation),
                                    recommendation = "Ensure this value is properly secured"
                                ))
                            }
                        }
                    }
                }
            }
        }
        
        return if (errors.isEmpty()) {
            ValidationResult(isValid = true, warnings = warnings)
        } else {
            ValidationResult(isValid = false, errors = errors, warnings = warnings)
        }
    }
    
    private fun validateRequired(annotation: Required, field: String, value: Any?, errors: MutableList<ValidationError>) {
        val isBlank = when (value) {
            null -> true
            is String -> value.isBlank()
            else -> false
        }
        
        if (isBlank && !annotation.allowEmpty) {
            errors.add(ValidationError(
                field = field,
                message = annotation.message,
                value = value,
                annotation = "Required"
            ))
        }
    }
    
    private fun validatePattern(annotation: Pattern, field: String, value: Any?, errors: MutableList<ValidationError>) {
        if (value is String && value.isNotBlank()) {
            if (!value.matches(annotation.regex.toRegex())) {
                errors.add(ValidationError(
                    field = field,
                    message = annotation.message,
                    value = value,
                    annotation = "Pattern"
                ))
            }
        }
    }
    
    private fun validateRange(annotation: Range, field: String, value: Any?, errors: MutableList<ValidationError>) {
        val numericValue = when (value) {
            is Number -> value.toDouble()
            is String -> value.toDoubleOrNull()
            else -> null
        }
        
        if (numericValue != null) {
            if (numericValue < annotation.min || numericValue > annotation.max) {
                errors.add(ValidationError(
                    field = field,
                    message = annotation.message,
                    value = value,
                    annotation = "Range"
                ))
            }
        }
    }
    
    private fun validateMinLength(annotation: MinLength, field: String, value: Any?, errors: MutableList<ValidationError>) {
        if (value is String && value.length < annotation.value) {
            errors.add(ValidationError(
                field = field,
                message = annotation.message,
                value = value,
                annotation = "MinLength"
            ))
        }
    }
    
    private fun validateMaxLength(annotation: MaxLength, field: String, value: Any?, errors: MutableList<ValidationError>) {
        if (value is String && value.length > annotation.value) {
            errors.add(ValidationError(
                field = field,
                message = annotation.message,
                value = value,
                annotation = "MaxLength"
            ))
        }
    }
    
    private fun validateAllowedValues(annotation: AllowedValues, field: String, value: Any?, errors: MutableList<ValidationError>) {
        if (value is String && value !in annotation.values) {
            errors.add(ValidationError(
                field = field,
                message = annotation.message,
                value = value,
                annotation = "AllowedValues"
            ))
        }
    }
    
    private fun validateUrl(annotation: Url, field: String, value: Any?, errors: MutableList<ValidationError>) {
        if (value is String && value.isNotBlank()) {
            try {
                val url = java.net.URL(value)
                if (url.protocol !in annotation.protocols) {
                    errors.add(ValidationError(
                        field = field,
                        message = annotation.message,
                        value = value,
                        annotation = "Url"
                    ))
                }
            } catch (e: Exception) {
                errors.add(ValidationError(
                    field = field,
                    message = annotation.message,
                    value = value,
                    annotation = "Url"
                ))
            }
        }
    }
    
    private fun validateDiscordId(annotation: DiscordId, field: String, value: Any?, errors: MutableList<ValidationError>) {
        if (value is String && value.isNotBlank()) {
            // Discord IDs are snowflakes: 17-19 digit numbers
            if (!value.matches(Regex("^\\d{17,19}$"))) {
                errors.add(ValidationError(
                    field = field,
                    message = annotation.message,
                    value = value,
                    annotation = "DiscordId"
                ))
            }
        }
    }
    
    private fun validateFilePath(annotation: FilePath, field: String, value: Any?, errors: MutableList<ValidationError>, warnings: MutableList<ValidationWarning>) {
        if (value is String && value.isNotBlank()) {
            val path = java.nio.file.Paths.get(value)
            
            if (annotation.mustExist && !java.nio.file.Files.exists(path)) {
                errors.add(ValidationError(
                    field = field,
                    message = annotation.message,
                    value = value,
                    annotation = "FilePath"
                ))
            }
            
            if (annotation.mustBeWritable) {
                val parent = path.parent ?: java.nio.file.Paths.get(".")
                if (!java.nio.file.Files.isWritable(parent)) {
                    errors.add(ValidationError(
                        field = field,
                        message = "Path is not writable: $value",
                        value = value,
                        annotation = "FilePath"
                    ))
                }
            }
            
            // Add warning for relative paths in production
            if (path.isAbsolute.not()) {
                warnings.add(ValidationWarning(
                    field = field,
                    message = "Using relative path in configuration",
                    value = value,
                    recommendation = "Consider using absolute paths for production deployments"
                ))
            }
        }
    }
    
    private fun validateJdbcUrl(annotation: JdbcUrl, field: String, value: Any?, errors: MutableList<ValidationError>) {
        if (value is String && value.isNotBlank()) {
            try {
                if (!value.startsWith("jdbc:")) {
                    errors.add(ValidationError(
                        field = field,
                        message = annotation.message,
                        value = value,
                        annotation = "JdbcUrl"
                    ))
                    return
                }
                
                val protocol = value.substringAfter("jdbc:").substringBefore(":")
                if (protocol !in annotation.allowedDrivers) {
                    errors.add(ValidationError(
                        field = field,
                        message = "Unsupported JDBC driver: $protocol",
                        value = value,
                        annotation = "JdbcUrl"
                    ))
                }
            } catch (e: Exception) {
                errors.add(ValidationError(
                    field = field,
                    message = annotation.message,
                    value = value,
                    annotation = "JdbcUrl"
                ))
            }
        }
    }
    
    private fun maskSensitiveValue(value: String, annotation: Sensitive): String {
        if (value.length <= annotation.showLast) {
            return annotation.maskChar.toString().repeat(value.length)
        }
        
        val maskedPart = annotation.maskChar.toString().repeat(value.length - annotation.showLast)
        val visiblePart = value.takeLast(annotation.showLast)
        return maskedPart + visiblePart
    }
}