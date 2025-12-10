package su.dunkan.di

import org.koin.dsl.module
import su.dunkan.config.DatabaseConfiguration
import su.dunkan.database.*

/**
 * Koin module for database-related dependencies.
 * Provides database manager, migration manager, and repository instances.
 */
val databaseModule = module {
    
    // Database configuration
    single<DatabaseConfiguration> {
        // This will be overridden by configuration module
        DatabaseConfiguration.defaults()
    }
    
    // Database manager
    single<DatabaseManager> { 
        DatabaseManager(get()) 
    }
    
    // Migration manager
    single<MigrationManager> { 
        MigrationManager(get<DatabaseManager>().getDataSource()) 
    }
    
    // Database initializer
    single<DatabaseInitializer> { 
        DatabaseInitializer(get()) 
    }
    
    // Configuration repository
    single<ConfigurationRepository> { 
        RepositoryDecorator.decorate(
            SQLiteConfigurationRepository(get<DatabaseManager>().getDataSource())
        )
    }
    
    // Database health checker
    single<DatabaseHealthChecker> { 
        DatabaseHealthChecker(get()) 
    }
}