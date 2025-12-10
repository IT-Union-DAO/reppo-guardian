package su.dunkan.exceptions

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlin.coroutines.CoroutineContext

private val logger = KotlinLogging.logger {}

/**
 * Centralized exception handler for consistent error management across the application.
 * Provides logging, recovery, and user-friendly error messages.
 */
object ExceptionHandler {
    
    private val errorMetrics = mutableMapOf<String, Long>()
    private val recoveryStrategies = mutableMapOf<Class<out BaseException>, RecoveryStrategy>()
    
    init {
        registerDefaultRecoveryStrategies()
    }
    
    /**
     * Handles an exception with appropriate logging and recovery.
     */
    fun handleException(
        exception: Throwable,
        context: Map<String, Any> = emptyMap(),
        severity: BaseException.ErrorSeverity = BaseException.ErrorSeverity.ERROR
    ): ErrorHandlingResult {
        return when (exception) {
            is BaseException -> handleBaseException(exception, context, severity)
            is Exception -> handleGenericException(exception, context, severity)
            else -> handleUnknownException(exception, context, severity)
        }
    }
    
    /**
     * Creates a coroutine exception handler.
     */
    fun createCoroutineExceptionHandler(
        context: Map<String, Any> = emptyMap()
    ): CoroutineExceptionHandler = CoroutineExceptionHandler { _, exception ->
        handleException(exception, context, BaseException.ErrorSeverity.ERROR)
    }
    
    /**
     * Handles exceptions in a safe block with recovery.
     */
    suspend fun <T> safeExecute(
        operation: String,
        context: Map<String, Any> = emptyMap(),
        block: suspend () -> T
    ): Result<T> {
        return try {
            val result = block()
            Result.success(result)
        } catch (e: Exception) {
            val handlingResult = handleException(e, context + mapOf("operation" to operation))
            Result.failure(handlingResult.exception ?: e)
        }
    }
    
    /**
     * Handles exceptions synchronously with recovery.
     */
    fun <T> safeExecuteSync(
        operation: String,
        context: Map<String, Any> = emptyMap(),
        block: () -> T
    ): Result<T> {
        return try {
            val result = block()
            Result.success(result)
        } catch (e: Exception) {
            val handlingResult = handleException(e, context + mapOf("operation" to operation))
            Result.failure(handlingResult.exception ?: e)
        }
    }
    
    /**
     * Registers a custom recovery strategy for an exception type.
     */
    fun registerRecoveryStrategy(
        exceptionType: Class<out BaseException>,
        strategy: RecoveryStrategy
    ) {
        recoveryStrategies[exceptionType] = strategy
        logger.info { "Registered recovery strategy for ${exceptionType.simpleName}" }
    }
    
    /**
     * Gets error metrics for monitoring.
     */
    fun getErrorMetrics(): Map<String, Long> = errorMetrics.toMap()
    
    /**
     * Resets error metrics.
     */
    fun resetErrorMetrics() {
        errorMetrics.clear()
        logger.info { "Error metrics reset" }
    }
    
    private fun handleBaseException(
        exception: BaseException,
        context: Map<String, Any>,
        severity: BaseException.ErrorSeverity
    ): ErrorHandlingResult {
        val enhancedException = exception.withContext(context).withSeverity(severity)
        
        // Log the exception
        enhancedException.log()
        
        // Update metrics
        updateErrorMetrics(enhancedException)
        
        // Attempt recovery
        val recoveryResult = attemptRecovery(enhancedException)
        
        return ErrorHandlingResult(
            exception = enhancedException,
            userMessage = enhancedException.getUserMessage(),
            recoverySuggestions = enhancedException.getRecoverySuggestions(),
            recoveryAttempted = recoveryResult.attempted,
            recoverySuccessful = recoveryResult.successful,
            recoveryDetails = recoveryResult.details
        )
    }
    
    private fun handleGenericException(
        exception: Exception,
        context: Map<String, Any>,
        severity: BaseException.ErrorSeverity
    ): ErrorHandlingResult {
        val baseException = SystemException(
            message = exception.message ?: "Unexpected error occurred",
            cause = exception,
            severity = severity,
            context = context
        )
        
        return handleBaseException(baseException, context, severity)
    }
    
    private fun handleUnknownException(
        exception: Throwable,
        context: Map<String, Any>,
        severity: BaseException.ErrorSeverity
    ): ErrorHandlingResult {
        val baseException = SystemException(
            message = "Unknown error occurred: ${exception.message}",
            cause = exception,
            severity = severity,
            context = context
        )
        
        return handleBaseException(baseException, context, severity)
    }
    
    private fun attemptRecovery(exception: BaseException): RecoveryResult {
        val strategy = recoveryStrategies[exception::class.java]
            ?: recoveryStrategies[BaseException::class.java]
        
        return if (strategy != null && exception.isRecoverable()) {
            try {
                val success = strategy.recover(exception)
                RecoveryResult(
                    attempted = true,
                    successful = success,
                    details = if (success) "Recovery successful" else "Recovery failed"
                )
            } catch (e: Exception) {
                logger.warn(e) { "Recovery strategy failed" }
                RecoveryResult(
                    attempted = true,
                    successful = false,
                    details = "Recovery strategy threw exception: ${e.message}"
                )
            }
        } else {
            RecoveryResult(
                attempted = false,
                successful = false,
                details = if (exception.isRecoverable()) {
                    "No recovery strategy available"
                } else {
                    "Exception is not recoverable"
                }
            )
        }
    }
    
    private fun updateErrorMetrics(exception: BaseException) {
        val key = "${exception::class.simpleName}:${exception.errorCode ?: "unknown"}"
        errorMetrics[key] = errorMetrics.getOrDefault(key, 0) + 1
    }
    
    private fun registerDefaultRecoveryStrategies() {
        // Configuration exception recovery
        registerRecoveryStrategy(ConfigurationException::class.java) { exception ->
            when {
                exception.fieldName == "bot_token" -> {
                    logger.warn { "Attempting to reload configuration from environment" }
                    // Try to reload from environment variables
                    false // For now, just log the attempt
                }
                exception.isConstraintViolation() -> {
                    logger.warn { "Attempting to reset configuration to defaults" }
                    // Could implement default reset logic here
                    false
                }
                else -> false
            }
        }
        
        // Database exception recovery
        registerRecoveryStrategy(DatabaseException::class.java) { exception ->
            when {
                exception.isConnectionError() -> {
                    logger.warn { "Attempting database reconnection" }
                    // Could implement reconnection logic here
                    false
                }
                exception.isTimeout() -> {
                    logger.warn { "Retrying operation after timeout" }
                    // Could implement retry logic here
                    false
                }
                else -> false
            }
        }
        
        logger.info { "Default recovery strategies registered" }
    }
    
    /**
     * Result of exception handling.
     */
    data class ErrorHandlingResult(
        val exception: BaseException,
        val userMessage: String,
        val recoverySuggestions: List<String>,
        val recoveryAttempted: Boolean,
        val recoverySuccessful: Boolean,
        val recoveryDetails: String
    )
    
    /**
     * Result of recovery attempt.
     */
    data class RecoveryResult(
        val attempted: Boolean,
        val successful: Boolean,
        val details: String
    )
    
    /**
     * Strategy for recovering from exceptions.
     */
    interface RecoveryStrategy {
        /**
         * Attempts to recover from the exception.
         * @return true if recovery was successful, false otherwise
         */
        fun recover(exception: BaseException): Boolean
    }
}