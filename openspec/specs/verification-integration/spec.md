# verification-integration Specification

## Purpose
TBD - created by archiving change add-persistent-json-settings. Update Purpose after archive.
## Requirements
### Requirement: Moderator Public Key Storage
The VerificationManager SHALL be modified to store and retrieve moderator public keys persistently using the SettingsManager. This MUST include proper validation, error handling, and fallback mechanisms to ensure reliable operation while maintaining backward compatibility.

#### Scenario: Public key registration
- **WHEN**: Moderator executes `/register-moderator @nickname publicKey` command
- **THEN**: VerificationManager should store public key persistently
- **EXPECT**: Public key saved to settings with Discord user ID
- **ACCEPTANCE**: Public key survives bot restarts

#### Scenario: Public key retrieval
- **WHEN**: System needs to annotate shadow-copied messages with moderator public key
- **THEN**: VerificationManager should retrieve public key from SettingsManager
- **EXPECT**: Public key string returned for given Discord user ID
- **ACCEPTANCE**: JsonlLogger can access moderator public keys for dataset annotation

#### Scenario: Multiple moderator keys
- **WHEN**: Multiple moderators register their public keys
- **THEN**: SettingsManager should store all keys independently
- **EXPECT**: Each Discord user ID mapped to their respective public key
- **ACCEPTANCE**: System can handle multiple moderators with different keys

### Requirement: Command Processing
The VerificationManager SHALL handle moderator registration and verification commands with proper parsing, validation, and integration with the persistent settings system. This MUST include error handling for invalid commands and clear feedback to users.

#### Scenario: Register moderator command parsing
- **WHEN**: Moderator executes `/register-moderator @nickname publicKey` command
- **THEN**: VerificationManager should parse command correctly
- **EXPECT**: Nickname and public key extracted from command arguments
- **ACCEPTANCE**: Command parsed successfully and key stored

#### Scenario: Verify command processing
- **WHEN**: Moderator executes `/verify publicKey:<key> messageId:<id> verdict:<SCAM|OK>` command
- **THEN**: VerificationManager should process verification with stored public key
- **EXPECT**: Verification logged with correct moderator public key
- **ACCEPTANCE**: Shadow-copied message annotated with correct moderator identity

### Requirement: Settings Integration
The VerificationManager SHALL integrate seamlessly with the SettingsManager while maintaining backward compatibility. This MUST include proper fallback mechanisms, error handling for settings manager failures, and validation of public key formats before storage.

#### Scenario: SettingsManager unavailable
- **WHEN**: SettingsManager fails to store/retrieve public keys
- **THEN**: VerificationManager should fallback to in-memory storage
- **EXPECT**: Public keys stored in memory for current session
- **ACCEPTANCE**: Verification system continues with limited persistence

#### Scenario: Public key validation
- **WHEN**: Moderator tries to register invalid public key
- **THEN**: VerificationManager should validate and reject
- **EXPECT**: Validation error with format requirements displayed
- **ACCEPTANCE**: Invalid public keys are rejected with clear feedback

### Requirement: Dataset Annotation
The dataset annotation system SHALL integrate with the persistent moderator public key storage to include proper moderator attribution in shadow-copied messages. This MUST include graceful handling of missing keys and maintaining data integrity for the training dataset.

#### Scenario: Shadow copy message annotation
- **WHEN**: JsonlLogger logs shadow-copied message
- **THEN**: System should retrieve moderator public key for annotation
- **EXPECT**: Moderator public key included in dataset entry
- **ACCEPTANCE**: Dataset entries contain proper moderator attribution

#### Scenario: Missing moderator key
- **WHEN**: No public key found for shadow-copied message
- **THEN**: JsonlLogger should handle gracefully
- **EXPECT**: Dataset entry created without moderator public key
- **ACCEPTANCE**: System continues logging without crashing

