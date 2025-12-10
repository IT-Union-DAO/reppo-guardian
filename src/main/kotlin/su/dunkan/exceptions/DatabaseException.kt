package su.dunkan.exceptions

import java.sql.SQLException

/**
 * Exception thrown when database operations fail.
 * Provides detailed information about database errors and recovery suggestions.
 */
class DatabaseException(
    message: String,
    cause: Throwable? = null,
    val sqlState: String? = null,
    val errorCode: Int? = null,
    val sql: String? = null,
    severity: BaseException.ErrorSeverity = BaseException.ErrorSeverity.ERROR,
    context: Map<String, Any> = emptyMap()
) : BaseException(message, cause, errorCode?.toString(), severity, BaseException.ErrorCategory.DATABASE, true,
    context + buildMap {
        sqlState?.let { put("sqlState", it) }
        errorCode?.let { put("errorCode", it) }
        sql?.let { put("sql", it) }
    }
) {
    
    /**
     * Creates a database exception from a SQLException.
     */
    constructor(
        message: String,
        sqlException: SQLException,
        sql: String? = null
    ) : this(
        message = message,
        cause = sqlException,
        sqlState = sqlException.sqlState,
        errorCode = sqlException.errorCode,
        sql = sql
    )
    
    /**
     * Creates a database exception for connection failures.
     */
    constructor(
        operation: String,
        cause: Throwable
    ) : this(
        message = "Database connection failed during $operation",
        cause = cause
    )
    
    /**
     * Creates a database exception for transaction failures.
     */
    constructor(
        operation: String,
        cause: Throwable,
        sql: String? = null
    ) : this(
        message = "Transaction failed during $operation",
        cause = cause,
        sql = sql
    )
    
    /**
     * Creates a database exception for query failures.
     */
    constructor(
        operation: String,
        sql: String,
        cause: Throwable
    ) : this(
        message = "Database $operation failed: ${cause.message}",
        cause = cause,
        sql = sql
    )
    
    /**
     * Checks if this is a connection-related error.
     */
    fun isConnectionError(): Boolean {
        return sqlState?.startsWith("08") == true || // Connection exception
               errorCode in setOf(0, 1) || // General connection errors
               message?.contains("connection", ignoreCase = true) == true
    }
    
    /**
     * Checks if this is a constraint violation error.
     */
    fun isConstraintViolation(): Boolean {
        return sqlState?.startsWith("23") == true || // Integrity constraint violation
               message?.contains("constraint", ignoreCase = true) == true ||
               message?.contains("unique", ignoreCase = true) == true
    }
    
    /**
     * Checks if this is a timeout error.
     */
    fun isTimeout(): Boolean {
        return sqlState?.startsWith("40") == true || // Transaction rollback
               message?.contains("timeout", ignoreCase = true) == true ||
               message?.contains("locked", ignoreCase = true) == true
    }
    
    /**
     * Gets a user-friendly error message.
     */
    override fun getUserMessage(): String {
        return when {
            isConnectionError() -> "Database connection error. Please check your network connection and try again."
            isConstraintViolation() -> "Data validation error. Please check your input and try again."
            isTimeout() -> "Operation timed out. Please try again."
            sqlState == "23505" -> "This record already exists. Please use a different value."
            sqlState == "23503" -> "Referenced record not found. Please check your data."
            sqlState == "23502" -> "Required field is missing. Please provide all required information."
            else -> "Database error occurred. Please try again or contact support if the problem persists."
        }
    }
    
    /**
     * Gets recovery suggestions for this error.
     */
    override fun getRecoverySuggestions(): List<String> {
        return when {
            isConnectionError() -> listOf(
                "Check database server is running",
                "Verify network connectivity",
                "Check database credentials",
                "Try reconnecting"
            )
            isConstraintViolation() -> listOf(
                "Check for duplicate values",
                "Verify all required fields are provided",
                "Check foreign key references"
            )
            isTimeout() -> listOf(
                "Try the operation again",
                "Check for database locks",
                "Consider increasing timeout values"
            )
            sqlState == "23505" -> listOf(
                "Use a different value for the unique field",
                "Check if the record already exists"
            )
            sqlState == "23503" -> listOf(
                "Verify the referenced record exists",
                "Check foreign key relationships"
            )
            else -> listOf(
                "Check database logs for more details",
                "Contact database administrator",
                "Try the operation again later"
            )
        }
    }
    
    /**
     * Creates a copy with additional context.
     */
    fun copy(
        message: String = this.message,
        cause: Throwable? = this.cause,
        sqlState: String? = this.sqlState,
        errorCode: Int? = this.errorCode,
        sql: String? = this.sql,
        severity: BaseException.ErrorSeverity = this.severity,
        context: Map<String, Any> = this.context
    ): DatabaseException {
        return DatabaseException(message, cause, sqlState, errorCode, sql, severity, context)
    }
    
    /**
     * Gets recovery suggestions for this error type.
     */
    fun getRecoverySuggestions(): List<String> {
        return when {
            isConnectionError() -> listOf(
                "Check database server is running",
                "Verify network connectivity",
                "Check database credentials",
                "Try reconnecting"
            )
            isConstraintViolation() -> listOf(
                "Check for duplicate values",
                "Verify all required fields are provided",
                "Check foreign key references"
            )
            isTimeout() -> listOf(
                "Try the operation again",
                "Check for database locks",
                "Consider increasing timeout values"
            )
            sqlState == "23505" -> listOf(
                "Use a different value for the unique field",
                "Check if the record already exists"
            )
            sqlState == "23503" -> listOf(
                "Verify the referenced record exists",
                "Check foreign key relationships"
            )
            else -> listOf(
                "Check database logs for more details",
                "Contact database administrator",
                "Try the operation again later"
            )
        }
    }
}