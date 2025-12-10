package su.dunkan.di

import io.ktor.server.application.*
import org.koin.dsl.module
import org.koin.ktor.ext.koin.get
import su.dunkan.config.*

/**
 * Koin module for configuration-related dependencies.
 * Provides configuration data classes and configuration manager.
 */
val configurationModule = module {
    
    // Application configuration
    single<ApplicationConfiguration> {
        // Load from database or defaults
        try {
            val repository = get<ConfigurationRepository>()
            repository.getApplicationConfiguration()
        } catch (e: Exception) {
            // Fallback to defaults if database is not available
            ApplicationConfiguration.defaults()
        }
    }
    
    // Individual configuration components
    single<DiscordConfiguration> { 
        get<ApplicationConfiguration>().discord 
    }
    
    single<LLMConfiguration> { 
        get<ApplicationConfiguration>().llm 
    }
    
    single<LoggingConfiguration> { 
        get<ApplicationConfiguration>().logging 
    }
    
    single<DatabaseConfiguration> { 
        get<ApplicationConfiguration>().database 
    }
    
    // Configuration manager (legacy compatibility)
    single<ConfigurationManager> { 
        ConfigurationManager(get()) 
    }
    
    // Configuration validator
    single<ConfigurationValidator> { 
        ConfigurationValidator() 
    }
    
    // Configuration migrator
    single<ConfigurationMigrator> { 
        ConfigurationMigrator(get(), get()) 
    }
}