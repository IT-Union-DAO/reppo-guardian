# Replace System.getenv with Koin Configuration Injection

## Summary

This change replaces all direct `System.getenv` calls with external configuration properties injected through Koin dependency injection. Configuration values will be stored in separate data classes and managed through a centralized configuration system.

## Problem Statement

Currently, the application uses direct `System.getenv` calls throughout the codebase to access environment variables. This approach has several issues:

- **Tight coupling**: Components are tightly coupled to environment variables
- **Testability**: Difficult to test with different configuration values
- **Maintainability**: Configuration logic is scattered across multiple files
- **Flexibility**: No support for configuration from multiple sources (env vars, files, etc.)

## Proposed Solution

1. **Add Koin dependency injection** to the project
2. **Create configuration data classes** for different components (LLM, Discord, Logging, etc.)
3. **Implement configuration providers** that can read from multiple sources
4. **Inject configuration** into components via Koin modules
5. **Replace all System.getenv calls** with injected configuration properties

## Benefits

- **Better testability**: Configuration can be easily mocked for tests
- **Centralized management**: All configuration logic in one place
- **Type safety**: Configuration properties are strongly typed
- **Flexibility**: Support for multiple configuration sources
- **Separation of concerns**: Components don't need to know about configuration sources

## Files to be Modified

- `build.gradle.kts` - Add Koin dependencies
- `Application.kt` - Initialize Koin and remove System.getenv calls
- `LLMClassifier.kt` - Inject LLM configuration
- `KoogLLMClassifier.kt` - Inject LLM configuration  
- `JsonlLogger.kt` - Inject logging configuration
- `DiscordBot.kt` - Inject Discord configuration
- `SettingsManager.kt` - Remove remaining System.getenv fallback

## New Files to be Created

- `config/AppConfig.kt` - Main configuration data classes
- `config/ConfigurationModule.kt` - Koin module for configuration
- `config/ConfigurationProvider.kt` - Configuration loading logic

## Implementation Strategy

1. Add Koin dependencies to build.gradle.kts
2. Create configuration data classes
3. Implement configuration provider with environment variable support
4. Create Koin module for configuration injection
5. Update Application.kt to initialize Koin
6. Replace System.getenv calls in each component
7. Update tests to work with new configuration system

## Backward Compatibility

- Environment variables will continue to work as the primary configuration source
- Existing settings.json file will be enhanced with additional configuration options
- No breaking changes to public APIs