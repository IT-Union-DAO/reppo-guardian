package su.dunkan.di

import io.ktor.server.application.*
import org.koin.dsl.module
import org.koin.ktor.ext.koin.get
import su.dunkan.exceptions.ExceptionHandler
import su.dunkan.exceptions.ExceptionHandler.RecoveryStrategy

/**
 * Koin module for exception handling dependencies.
 * Provides centralized exception handler and recovery strategies.
 */
val exceptionHandlingModule = module {
    
    // Exception handler (singleton)
    single<ExceptionHandler> { 
        ExceptionHandler 
    }
    
    // Coroutine exception handler
    single<kotlinx.coroutines.CoroutineExceptionHandler> { 
        ExceptionHandler.createCoroutineExceptionHandler() 
    }
    
    // Custom recovery strategies
    single<DiscordRecoveryStrategy> { 
        DiscordRecoveryStrategy() 
    }
    
    single<DatabaseRecoveryStrategy> { 
        DatabaseRecoveryStrategy() 
    }
    
    single<LLMRecoveryStrategy> { 
        LLMRecoveryStrategy() 
    }
    
    // Register recovery strategies
    onApplicationStart { application ->
        registerRecoveryStrategies(application)
    }
}

/**
 * Registers custom recovery strategies with the exception handler.
 */
private fun registerRecoveryStrategies(application: Application) {
    val exceptionHandler = application.koin.get<ExceptionHandler>()
    
    // Register Discord recovery strategies
    exceptionHandler.registerRecoveryStrategy(
        su.dunkan.exceptions.ConfigurationException::class.java,
        application.koin.get<DiscordRecoveryStrategy>()
    )
    
    // Register database recovery strategies
    exceptionHandler.registerRecoveryStrategy(
        su.dunkan.exceptions.DatabaseException::class.java,
        application.koin.get<DatabaseRecoveryStrategy>()
    )
    
    // Register LLM recovery strategies
    exceptionHandler.registerRecoveryStrategy(
        su.dunkan.exceptions.SystemException::class.java,
        application.koin.get<LLMRecoveryStrategy>()
    )
}