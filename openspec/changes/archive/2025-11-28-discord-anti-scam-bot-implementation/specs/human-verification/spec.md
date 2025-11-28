## ADDED Requirements
### Requirement: Human Verification Workflow
The system SHALL allow moderators to verify shadow copies using /verify command with cryptographic identity.

#### Scenario: Verify command handling
- **WHEN** moderator uses /verify command
- **THEN** the system SHALL parse publicKey, messageId, and verdict parameters
- **AND** validate moderator permissions
- **AND** locate corresponding shadow copy

#### Scenario: Cryptographic identity verification
- **WHEN** moderator provides publicKey
- **THEN** the system SHALL store moderatorPublicKey with verification
- **AND** store moderatorDiscordId
- **AND** record moderationTimestamp

#### Scenario: Verdict processing
- **WHEN** moderator provides verdict (SCAM|OK)
- **THEN** the system SHALL update the corresponding log entry
- **AND** set humanVerdict field
- **AND** optionally store humanComment

#### Scenario: Permission validation
- **WHEN** verification command is used
- **THEN** the system SHALL check user has moderator permissions
- **AND** reject commands from non-moderators
- **AND** log unauthorized attempts

### Requirement: Moderator Identity System
The system SHALL implement cryptographic identity verification for moderators.

#### Scenario: Public key storage
- **WHEN** moderator registers with publicKey
- **THEN** the system SHALL store the key securely
- **AND** associate with Discord user ID
- **AND** validate key format

#### Scenario: Identity verification
- **WHEN** moderator performs verification
- **THEN** the system SHALL validate cryptographic identity
- **AND** ensure authenticity of verification
- **AND** prevent spoofing attempts

#### Scenario: Verification logging
- **WHEN** human verification occurs
- **THEN** the system SHALL log all verification details
- **AND** include cryptographic identity information
- **AND** maintain audit trail