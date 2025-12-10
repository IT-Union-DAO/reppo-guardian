## ADDED Requirements
### Requirement: Application.yaml Configuration Structure
All configuration properties SHALL be defined in application.yaml with proper structure and validation. The configuration MUST support environment variable substitution, type validation, and hierarchical organization.

#### Scenario: YAML configuration loading
- **WHEN**: Application starts
- **THEN**: System should load configuration from application.yaml
- **EXPECT**: All properties properly typed and validated
- **ACCEPTANCE**: Application starts with valid YAML configuration

#### Scenario: Environment variable substitution
- **WHEN**: Environment variables are set
- **THEN**: System should substitute them in YAML configuration
- **EXPECT**: Environment variables replace ${VAR} placeholders
- **ACCEPTANCE**: Configuration works with environment variable injection

#### Scenario: Configuration validation
- **WHEN**: YAML configuration is invalid
- **THEN**: System should validate and reject invalid configuration
- **EXPECT**: Clear validation errors with field locations
- **ACCEPTANCE**: Invalid configuration prevents application startup

### Requirement: Typed Configuration Data Classes
Configuration properties SHALL be organized into typed data classes based on domain boundaries. Each data class MUST provide type safety, validation, and default values for its domain.

#### Scenario: Discord configuration data class
- **WHEN**: Discord-related configuration is needed
- **THEN**: DiscordConfiguration data class should provide typed access
- **EXPECT**: Properties like token, channelId, etc. with proper types
- **ACCEPTANCE**: Discord configuration accessed through typed class

#### Scenario: LLM configuration data class
- **WHEN**: LLM-related configuration is needed
- **THEN**: LLMConfiguration data class should provide typed access
- **EXPECT**: Properties like provider, model, apiKey, etc. with proper types
- **ACCEPTANCE**: LLM configuration accessed through typed class

#### Scenario: Logging configuration data class
- **WHEN**: Logging-related configuration is needed
- **THEN**: LoggingConfiguration data class should provide typed access
- **EXPECT**: Properties like logLevel, datasetPath, etc. with proper types
- **ACCEPTANCE**: Logging configuration accessed through typed class

### Requirement: Configuration Property Migration
All direct environment variable access SHALL be migrated to application.yaml configuration. Each property MUST be properly mapped and validated during migration.

#### Scenario: Discord token migration
- **WHEN**: DISCORD_BOT_TOKEN environment variable is used
- **THEN**: System should use discord.token property from YAML
- **EXPECT**: Token loaded from YAML with environment variable substitution
- **ACCEPTANCE**: Discord token accessed through configuration injection

#### Scenario: Shadow copy channel migration
- **WHEN**: SHADOW_COPY_CHANNEL_ID environment variable is used
- **THEN**: System should use discord.shadow_copy_channel_id property from YAML
- **EXPECT**: Channel ID loaded from YAML with environment variable substitution
- **ACCEPTANCE**: Shadow copy channel accessed through configuration injection

#### Scenario: LLM API key migration
- **WHEN**: OPENROUTER_API_KEY environment variable is used
- **THEN**: System should use koog.openrouter.apikey property from YAML
- **EXPECT**: API key loaded from YAML with environment variable substitution
- **ACCEPTANCE**: LLM API key accessed through configuration injection

## MODIFIED Requirements
### Requirement: Settings File Structure
The system SHALL replace JSON settings file with application.yaml configuration structure. The YAML configuration MUST provide hierarchical organization, type validation, and environment variable substitution capabilities.

#### Scenario: YAML structure organization
- **WHEN**: Configuration is organized
- **THEN**: YAML should provide hierarchical property structure
- **EXPECT**: Logical grouping of related properties
- **ACCEPTANCE**: Configuration structure is clear and maintainable

#### Scenario: Type validation
- **WHEN**: Configuration values are loaded
- **THEN**: System should validate property types
- **EXPECT**: Type mismatches detected and reported
- **ACCEPTANCE**: Invalid types prevent application startup

#### Scenario: Environment variable integration
- **WHEN**: Environment variables are needed
- **THEN**: YAML should support variable substitution
- **EXPECT**: ${VAR} syntax for environment variable replacement
- **ACCEPTANCE**: Environment variables properly integrated

### Requirement: Backward Compatibility
The system SHALL maintain backward compatibility during migration from environment variables to YAML configuration. Migration MUST include automatic detection, proper mapping, and fallback mechanisms.

#### Scenario: Environment variable detection
- **WHEN**: Application starts with existing environment variables
- **THEN**: System should detect and migrate to YAML structure
- **EXPECT**: Automatic migration with proper validation
- **ACCEPTANCE**: Existing deployments continue to work

#### Scenario: Configuration validation
- **WHEN**: Both environment variables and YAML exist
- **THEN**: System should validate and prioritize YAML configuration
- **EXPECT**: YAML values take precedence over environment variables
- **ACCEPTANCE**: Clear precedence rules with proper fallback

#### Scenario: Migration feedback
- **WHEN**: Migration is performed
- **THEN**: System should provide clear feedback about migration process
- **EXPECT**: Logging of migrated properties and any issues
- **ACCEPTANCE**: Migration process is transparent and debuggable