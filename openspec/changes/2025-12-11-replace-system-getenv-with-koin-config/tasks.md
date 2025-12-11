# Implementation Tasks

## Phase 1: Infrastructure Setup

### 1. Add Koin Dependencies
- [ ] Add Koin core dependency to build.gradle.kts
- [ ] Add Koin Ktor dependency if needed
- [ ] Verify Gradle build succeeds with new dependencies

### 2. Create Configuration Data Classes
- [ ] Create AppConfig.kt with main configuration container
- [ ] Create DiscordConfig data class
- [ ] Create LLMConfig data class  
- [ ] Create LoggingConfig data class
- [ ] Create BotConfig data class
- [ ] Add default values where appropriate

### 3. Implement Configuration Provider
- [ ] Create ConfigurationProvider class
- [ ] Implement loadConfig() method
- [ ] Add getEnvVar() helper with error handling
- [ ] Add validation for required environment variables
- [ ] Add default value handling for optional variables

### 4. Create Koin Module
- [ ] Create ConfigurationModule.kt
- [ ] Define singleton for ConfigurationProvider
- [ ] Define singleton for AppConfig
- [ ] Define module for component configuration
- [ ] Add component factory methods with injected config

## Phase 2: Component Migration

### 5. Update LLMClassifier
- [ ] Modify constructor to accept LLMConfig
- [ ] Remove System.getenv calls for OPENROUTER_API_KEY
- [ ] Remove System.getenv calls for OPENROUTER_BASE_URL
- [ ] Use injected configuration properties
- [ ] Update initialization logic

### 6. Update KoogLLMClassifier
- [ ] Modify constructor to accept LLMConfig
- [ ] Remove System.getenv call for OPENROUTER_API_KEY
- [ ] Use injected configuration for OpenRouter client
- [ ] Maintain existing functionality

### 7. Update JsonlLogger
- [ ] Modify constructor to accept LoggingConfig
- [ ] Remove System.getenv call for DATASET_PATH
- [ ] Use injected datasetPath from configuration
- [ ] Maintain existing logging functionality

### 8. Update DiscordBot
- [ ] Modify constructor to accept AppConfig
- [ ] Remove System.getenv call for USE_KOOG_CLASSIFIER
- [ ] Use injected bot configuration
- [ ] Update classifier selection logic

### 9. Update Application.kt
- [ ] Add Koin initialization at startup
- [ ] Remove manual component instantiation
- [ ] Inject components from Koin container
- [ ] Remove System.getenv call for DISCORD_BOT_TOKEN
- [ ] Add error handling for Koin startup

## Phase 3: Integration and Cleanup

### 10. Update SettingsManager
- [ ] Modify constructor to accept AppConfig
- [ ] Remove System.getenv fallback for SHADOW_COPY_CHANNEL_ID
- [ ] Use injected configuration as fallback
- [ ] Maintain backward compatibility

### 11. Update Component Dependencies
- [ ] Update DiscordBotManager to work with injected DiscordBot
- [ ] Update any other components that create these instances
- [ ] Ensure all dependency chains work with Koin

### 12. Testing and Validation
- [ ] Create unit tests for ConfigurationProvider
- [ ] Create unit tests for configuration data classes
- [ ] Update existing component tests to use mocked configuration
- [ ] Test application startup with valid configuration
- [ ] Test application startup with missing required configuration
- [ ] Verify all System.getenv calls are removed

### 13. Documentation and Cleanup
- [ ] Update README.md with new configuration approach
- [ ] Add documentation for environment variables
- [ ] Remove any remaining System.getenv calls
- [ ] Add inline documentation for new configuration classes
- [ ] Update .env.example if it exists

## Validation Criteria

### Functional Validation
- [ ] Application starts successfully with all required environment variables
- [ ] Application fails with clear error message when required variables are missing
- [ ] All components receive correct configuration values
- [ ] Existing functionality is preserved (no regressions)

### Code Quality Validation
- [ ] No System.getenv calls remain in the codebase
- [ ] All configuration is strongly typed
- [ ] Configuration classes are well-documented
- [ ] Koin modules are properly structured

### Testing Validation
- [ ] All existing tests pass
- [ ] New configuration tests pass
- [ ] Integration tests validate end-to-end functionality
- [ ] Error handling tests verify graceful failures

## Dependencies and Parallel Work

### Dependencies
- Task 1-4 must be completed before component migration (Tasks 5-9)
- Component migration (Tasks 5-9) can be done in parallel
- Integration and cleanup (Tasks 10-13) must follow component migration

### Parallelizable Work
- Tasks 2, 3, and 4 can be done in parallel once dependencies are added
- Tasks 5, 6, 7, and 8 can be done in parallel once infrastructure is ready
- Task 12 can start as soon as individual components are updated