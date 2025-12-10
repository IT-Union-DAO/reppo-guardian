package su.dunkan.di

import io.ktor.server.application.*
import org.koin.dsl.module
import org.koin.ktor.ext.koin.get
import su.dunkan.config.ApplicationConfiguration
import su.dunkan.database.DatabaseInitializer

/**
 * Koin application module that aggregates all other modules.
 * Provides application-level dependencies and initialization.
 */
val applicationModule = module {
    
    // Application lifecycle manager
    single<ApplicationLifecycleManager> { 
        ApplicationLifecycleManager(get()) 
    }
    
    // Application health checker
    single<ApplicationHealthChecker> { 
        ApplicationHealthChecker(get(), get(), get()) 
    }
    
    // Application startup hooks
    onApplicationStart { application ->
        initializeApplication(application)
    }
    
    onApplicationStop { application ->
        shutdownApplication(application)
    }
}

/**
 * Initializes the application with all dependencies.
 */
private fun initializeApplication(application: Application) {
    val lifecycleManager = application.koin.get<ApplicationLifecycleManager>()
    
    try {
        lifecycleManager.initialize(application)
    } catch (e: Exception) {
        application.environment.log.error("Application initialization failed", e)
        throw e
    }
}

/**
 * Shuts down the application gracefully.
 */
private fun shutdownApplication(application: Application) {
    val lifecycleManager = application.koin.get<ApplicationLifecycleManager>()
    
    try {
        lifecycleManager.shutdown()
    } catch (e: Exception) {
        application.environment.log.error("Application shutdown failed", e)
    }
}