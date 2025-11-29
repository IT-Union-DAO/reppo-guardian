# Implementation Tasks: Add Persistent JSON Settings

## Overview
This document outlines the ordered tasks to implement persistent JSON settings for the Discord bot, replacing environment variable dependency and enabling moderator public key storage.

## Task Breakdown

### Phase 1: Core Infrastructure

#### Task 1: Create Settings Data Model
**Priority:** High  
**Estimated Time:** 2 hours  
**Dependencies:** None

**Description:**
Create Kotlin data classes to represent the JSON settings structure with proper serialization.

**Implementation Details:**
- Create `Settings.kt` in `src/main/kotlin/su/dunkan/config/`
- Define data classes for all configuration sections
- Add Jackson/Kotlinx Serialization annotations
- Include validation annotations
- Create default values factory

**Acceptance Criteria:**
- [x] Settings data classes compile without errors
- [x] JSON serialization/deserialization works correctly
- [x] Default values are properly defined
- [x] Validation annotations are in place

**Files to Create:**
- `src/main/kotlin/su/dunkan/config/Settings.kt`

---

#### Task 2: Implement SettingsManager
**Priority:** High  
**Estimated Time:** 4 hours  
**Dependencies:** Task 1

**Description:**
Create thread-safe SettingsManager class for file operations and configuration access.

**Implementation Details:**
- Create `SettingsManager.kt` in `src/main/kotlin/su/dunkan/config/`
- Implement file locking for thread safety
- Add automatic file creation with defaults
- Implement environment variable fallback
- Add configuration validation
- Include error handling and logging

**Acceptance Criteria:**
- [x] SettingsManager is thread-safe
- [x] File operations use proper locking
- [x] Environment variable fallback works
- [x] Validation catches invalid configurations
- [x] Error handling covers all failure scenarios

**Files to Create:**
- `src/main/kotlin/su/dunkan/config/SettingsManager.kt`

---

#### Task 3: Add SettingsManager to Application DI
**Priority:** High  
**Estimated Time:** 1 hour  
**Dependencies:** Task 2

**Description:**
Integrate SettingsManager into the application's dependency injection system.

**Implementation Details:**
- Modify `Application.kt` to create SettingsManager instance
- Add SettingsManager to DI container
- Ensure proper initialization order
- Add health check for settings file

**Acceptance Criteria:**
- [x] SettingsManager is properly initialized
- [x] Available for dependency injection
- [x] Health check validates settings file
- [x] Application starts successfully with new configuration

**Files to Modify:**
- `src/main/kotlin/Application.kt`

---

### Phase 2: Component Integration

#### Task 4: Update ShadowCopyManager
**Priority:** Medium  
**Estimated Time:** 2 hours  
**Dependencies:** Task 3

**Description:**
Modify ShadowCopyManager to use persistent settings instead of environment variables.

**Implementation Details:**
- Update `ShadowCopyManager.kt` constructor to accept SettingsManager
- Replace `System.getenv("SHADOW_COPY_CHANNEL_ID")` with settings lookup
- Add fallback to environment variable for backward compatibility
- Update tests to use SettingsManager

**Acceptance Criteria:**
- [x] ShadowCopyManager uses SettingsManager
- [x] Channel ID retrieved from persistent settings
- [x] Environment variable fallback works
- [x] Existing functionality preserved
- [ ] Tests pass with new configuration

**Files to Modify:**
- `src/main/kotlin/su/dunkan/shadow/ShadowCopyManager.kt`
- `test/kotlin/su/dunkan/test/` (relevant test files)

---

#### Task 5: Update VerificationManager
**Priority:** Medium  
**Estimated Time:** 3 hours  
**Dependencies:** Task 3

**Description:**
Modify VerificationManager to store moderator public keys persistently.

**Implementation Details:**
- Update `VerificationManager.kt` constructor to accept SettingsManager
- Replace in-memory `moderatorPublicKeys` with persistent storage
- Implement automatic saving when public keys are added/removed
- Add migration logic for existing in-memory keys
- Update tests to use SettingsManager

**Acceptance Criteria:**
- [x] Moderator public keys persist across restarts
- [x] Automatic saving on key changes
- [x] Migration from in-memory storage works
- [x] Existing verification functionality preserved
- [ ] Tests pass with persistent storage

**Files to Modify:**
- `src/main/kotlin/su/dunkan/verification/VerificationManager.kt`
- `test/kotlin/su/dunkan/test/` (relevant test files)

---

#### Task 6: Update DiscordBotManager
**Priority:** Medium  
**Estimated Time:** 1 hour  
**Dependencies:** Task 4, Task 5

**Description:**
Update DiscordBotManager to pass SettingsManager to child components.

**Implementation Details:**
- Modify `DiscordBotManager.kt` to accept SettingsManager
- Pass SettingsManager to ShadowCopyManager and VerificationManager
- Update component initialization order
- Ensure proper dependency injection

**Acceptance Criteria:**
- [x] DiscordBotManager accepts SettingsManager
- [x] Child components receive SettingsManager
- [x] Component initialization order is correct
- [x] No circular dependencies introduced

**Files to Modify:**
- `src/main/kotlin/su/dunkan/discord/DiscordBotManager.kt`

---

### Phase 2.5: Channel Registration System

#### Task 6.5: Create Channel Registration Command Handler
**Priority:** High  
**Estimated Time:** 3 hours  
**Dependencies:** Task 3

**Description:**
Create Discord slash command handler for shadow copy channel registration.

**Implementation Details:**
- Create `ChannelRegistrationCommand.kt` in `src/main/kotlin/su/dunkan/commands/`
- Implement `/register-shadow-channel` slash command
- Add Discord administrator permission validation
- Implement channel mention parsing and ID extraction
- Add channel accessibility validation
- Include comprehensive error handling and user feedback

**Acceptance Criteria:**
- [x] Slash command registered with Discord API
- [x] Administrator permission validation works
- [x] Channel mention parsing handles various formats
- [x] Channel accessibility validation implemented
- [x] Error messages are clear and helpful
- [x] Success confirmation includes channel details

**Files to Create:**
- `src/main/kotlin/su/dunkan/commands/ChannelRegistrationCommand.kt`

---

#### Task 6.6: Implement Channel Validation Service
**Priority:** High  
**Estimated Time:** 2 hours  
**Dependencies:** Task 6.5

**Description:**
Create service to validate Discord channels before registration.

**Implementation Details:**
- Create `ChannelValidator.kt` in `src/main/kotlin/su/dunkan/validation/`
- Implement bot permission checking in target channel
- Add channel existence and accessibility validation
- Include channel type validation (text channels only)
- Add rate limiting for validation requests
- Implement caching for validation results

**Acceptance Criteria:**
- [x] Bot permissions validated before registration
- [x] Channel existence verified
- [x] Only text channels allowed for registration
- [x] Validation results cached appropriately
- [x] Rate limiting prevents abuse
- [x] Validation errors are specific and actionable

**Files to Create:**
- `src/main/kotlin/su/dunkan/validation/ChannelValidator.kt`

---

#### Task 6.7: Integrate Channel Registration with SettingsManager
**Priority:** High  
**Estimated Time:** 2 hours  
**Dependencies:** Task 6.5, Task 6.6

**Description:**
Connect channel registration command with persistent settings storage.

**Implementation Details:**
- Update SettingsManager to include channel registration methods
- Add atomic channel update operations
- Implement configuration change notifications
- Add audit logging for channel changes
- Include rollback capability for failed registrations
- Add hot reload notification to ShadowCopyManager

**Acceptance Criteria:**
- [x] Channel registration updates persistent settings
- [x] Configuration changes are atomic
- [x] ShadowCopyManager notified of changes
- [x] Audit trail maintained for all changes
- [x] Rollback works for failed registrations
- [x] Hot reload functionality works

**Files to Modify:**
- `src/main/kotlin/su/dunkan/config/SettingsManager.kt`
- `src/main/kotlin/su/dunkan/commands/ChannelRegistrationCommand.kt`

---

#### Task 6.8: Update DiscordBot for Command Registration
**Priority:** Medium  
**Estimated Time:** 1 hour  
**Dependencies:** Task 6.7

**Description:**
Register channel registration command with Discord bot system.

**Implementation Details:**
- Update `DiscordBot.kt` to register new slash command
- Add command handler to bot command routing
- Include command in help system
- Add command permissions and restrictions
- Update bot initialization to include new command

**Acceptance Criteria:**
- [x] Channel registration command available in Discord
- [x] Command properly routed to handler
- [x] Command appears in help system
- [x] Permission restrictions enforced
- [x] Bot initialization includes new command

**Files to Modify:**
- `src/main/kotlin/su/dunkan/discord/DiscordBot.kt`

---

### Phase 3: Testing and Validation

#### Task 7: Create Unit Tests for SettingsManager
**Priority:** High  
**Estimated Time:** 3 hours  
**Dependencies:** Task 2

**Description:**
Create comprehensive unit tests for SettingsManager functionality.

**Implementation Details:**
- Create `SettingsManagerTest.kt` in `test/kotlin/su/dunkan/config/`
- Test file creation, reading, writing
- Test thread safety with concurrent access
- Test environment variable fallback
- Test validation and error handling
- Test migration scenarios

**Acceptance Criteria:**
- [ ] All SettingsManager methods tested
- [ ] Thread safety tests pass
- [ ] Error scenarios properly tested
- [ ] Test coverage > 90%
- [ ] All tests pass consistently

**Files to Create:**
- `test/kotlin/su/dunkan/config/SettingsManagerTest.kt`

---

#### Task 8: Create Integration Tests
**Priority:** Medium  
**Estimated Time:** 2 hours  
**Dependencies:** Task 6

**Description:**
Create integration tests for the complete settings system.

**Implementation Details:**
- Create `SettingsIntegrationTest.kt`
- Test end-to-end configuration flow
- Test component integration with SettingsManager
- Test migration from environment variables
- Test error recovery scenarios

**Acceptance Criteria:**
- [ ] Integration tests cover all components
- [ ] Migration scenarios tested
- [ ] Error recovery validated
- [ ] Performance impact measured
- [ ] All integration tests pass

**Files to Create:**
- `test/kotlin/su/dunkan/config/SettingsIntegrationTest.kt`

---

#### Task 8.5: Create Unit Tests for Channel Registration
**Priority:** High  
**Estimated Time:** 3 hours  
**Dependencies:** Task 6.7

**Description:**
Create comprehensive unit tests for channel registration functionality.

**Implementation Details:**
- Create `ChannelRegistrationCommandTest.kt` in `test/kotlin/su/dunkan/commands/`
- Test command parsing and validation
- Test permission checking scenarios
- Test channel validation logic
- Test error handling and user feedback
- Mock Discord API interactions

**Acceptance Criteria:**
- [ ] All command scenarios tested
- [ ] Permission validation tested
- [ ] Channel validation edge cases covered
- [ ] Error handling thoroughly tested
- [ ] Mock interactions properly implemented
- [ ] Test coverage > 90% for channel registration

**Files to Create:**
- `test/kotlin/su/dunkan/commands/ChannelRegistrationCommandTest.kt`

---

#### Task 8.6: Create Unit Tests for Channel Validation
**Priority:** High  
**Estimated Time:** 2 hours  
**Dependencies:** Task 6.6

**Description:**
Create unit tests for channel validation service.

**Implementation Details:**
- Create `ChannelValidatorTest.kt` in `test/kotlin/su/dunkan/validation/`
- Test bot permission validation
- Test channel accessibility checks
- Test rate limiting functionality
- Test caching behavior
- Test various channel types and scenarios

**Acceptance Criteria:**
- [ ] All validation scenarios tested
- [ ] Permission checking thoroughly tested
- [ ] Rate limiting behavior verified
- [ ] Caching logic tested
- [ ] Edge cases and error conditions covered
- [ ] All validation tests pass

**Files to Create:**
- `test/kotlin/su/dunkan/validation/ChannelValidatorTest.kt`

---

#### Task 8.7: Create Integration Tests for Channel Registration
**Priority:** Medium  
**Estimated Time:** 2 hours  
**Dependencies:** Task 6.8

**Description:**
Create integration tests for complete channel registration workflow.

**Implementation Details:**
- Create `ChannelRegistrationIntegrationTest.kt`
- Test end-to-end command execution
- Test integration with SettingsManager
- Test Discord bot command routing
- Test configuration change notifications
- Test hot reload functionality

**Acceptance Criteria:**
- [ ] Complete workflow tested end-to-end
- [ ] SettingsManager integration verified
- [ ] Discord bot integration tested
- [ ] Configuration changes properly notified
- [ ] Hot reload functionality validated
- [ ] All integration tests pass

**Files to Create:**
- `test/kotlin/su/dunkan/integration/ChannelRegistrationIntegrationTest.kt`

---

#### Task 9: Update Existing Tests
**Priority:** Medium  
**Estimated Time:** 2 hours  
**Dependencies:** Task 4, Task 5

**Description:**
Update existing tests to work with new SettingsManager integration.

**Implementation Details:**
- Review all existing test files
- Update tests that use environment variables
- Add SettingsManager mocks where needed
- Ensure test isolation and cleanup
- Update test data and fixtures

**Acceptance Criteria:**
- [ ] All existing tests pass with new configuration
- [ ] Test isolation maintained
- [ ] No test dependencies on external files
- [ ] Test execution time remains acceptable

**Files to Modify:**
- All relevant test files in `test/kotlin/`

---

### Phase 4: Documentation and Deployment

#### Task 10: Update Configuration Documentation
**Priority:** Medium  
**Estimated Time:** 2 hours  
**Dependencies:** Task 9

**Description:**
Update documentation to reflect new configuration system.

**Implementation Details:**
- Update `README.md` with JSON settings instructions
- Create configuration guide in `docs/configuration.md`
- Update `DEPLOYMENT.md` with new deployment steps
- Add migration guide from environment variables
- Document all configuration options
- Document channel registration command usage
- Add Discord command reference guide
- Include permission requirements for configuration

**Acceptance Criteria:**
- [ ] README updated with new configuration steps
- [ ] Configuration guide is comprehensive
- [ ] Deployment documentation updated
- [ ] Migration guide is clear and accurate
- [ ] All configuration options documented
- [ ] Channel registration command documented
- [ ] Discord command reference created
- [ ] Permission requirements clearly documented

**Files to Modify:**
- `README.md`
- `DEPLOYMENT.md`
- Create `docs/configuration.md`

---

#### Task 11: Create Migration Script
**Priority:** Low  
**Estimated Time:** 2 hours  
**Dependencies:** Task 10

**Description:**
Create script to migrate existing environment variable configurations to JSON settings.

**Implementation Details:**
- Create `scripts/migrate-settings.sh`
- Read environment variables from .env file
- Generate JSON settings file
- Validate generated configuration
- Add backup and rollback functionality

**Acceptance Criteria:**
- [ ] Migration script handles all environment variables
- [ ] Generated JSON is valid and complete
- [ ] Backup functionality works
- [ ] Rollback capability tested
- [ ] Script is well-documented

**Files to Create:**
- `scripts/migrate-settings.sh`

---

#### Task 12: Update Docker Configuration
**Priority:** Low  
**Estimated Time:** 1 hour  
**Dependencies:** Task 11

**Description:**
Update Docker configuration to support JSON settings file.

**Implementation Details:**
- Update `Dockerfile` to create settings directory
- Modify `docker-compose.yml` to mount settings volume
- Update environment variable examples
- Add settings file to health checks

**Acceptance Criteria:**
- [ ] Docker creates settings directory
- [ ] Settings volume properly mounted
- [ ] Health checks include settings validation
- [ ] Container starts with default settings

**Files to Modify:**
- `Dockerfile`
- `docker-compose.yml`

---

## Testing Strategy

### Unit Testing
- Each component tested in isolation
- Mock external dependencies
- Test all error scenarios
- Achieve >90% code coverage

### Integration Testing
- End-to-end configuration flow
- Component interaction testing
- Migration scenario testing
- Performance impact assessment

### Manual Testing
- Fresh installation testing
- Migration from existing setup
- Error recovery testing
- Production environment simulation

## Risk Mitigation

### High Risk Items
1. **Data Loss During Migration**
   - Mitigation: Automatic backup before migration
   - Validation: Test migration with various configurations

2. **Thread Safety Issues**
   - Mitigation: Comprehensive concurrent testing
   - Validation: Stress testing with multiple threads

3. **Backward Compatibility**
   - Mitigation: Environment variable fallback
   - Validation: Test with existing deployments

### Medium Risk Items
1. **Performance Impact**
   - Mitigation: Benchmark file operations
   - Validation: Performance testing under load

2. **Configuration Validation**
   - Mitigation: Comprehensive validation rules
   - Validation: Test with invalid configurations

## Success Criteria

### Functional Requirements
- [x] All configuration stored in persistent JSON file
- [x] Moderator public keys survive bot restarts
- [x] Environment variable fallback works
- [x] Thread-safe configuration access
- [x] Automatic migration from environment variables
- [x] Discord slash command for channel registration implemented
- [x] Channel registration validates permissions and accessibility
- [x] Channel configuration changes take effect immediately
- [x] Only administrators can register shadow copy channels

### Non-Functional Requirements
- [ ] No performance degradation (>5% impact)
- [x] All existing functionality preserved
- [ ] Comprehensive test coverage (>90%)
- [ ] Clear documentation and migration guide
- [x] Backward compatibility maintained

### Deployment Requirements
- [ ] Zero-downtime deployment possible
- [ ] Rollback capability available
- [ ] Docker configuration updated
- [ ] Production deployment tested

## Timeline Estimate

**Total Estimated Time:** 39 hours (26 + 13 for channel registration)  
**Recommended Sprint Allocation:** 2-3 sprints (depending on team size)

### Critical Path
Task 1 → Task 2 → Task 3 → Task 4 → Task 5 → Task 6 → Task 6.5 → Task 6.6 → Task 6.7 → Task 6.8 → Task 9

### Parallel Work Items
- Task 7 can run in parallel with Task 4-6
- Task 8 can run in parallel with Task 9
- Task 8.5-8.7 can run in parallel with Task 9
- Task 10-12 can be done after Task 9

## Rollback Plan

If issues arise during deployment:

1. **Immediate Rollback:** Revert to previous version using environment variables
2. **Data Recovery:** Restore from automatic backup
3. **Configuration Fix:** Manually edit JSON settings file
4. **Partial Rollback:** Disable specific features while keeping others

## Post-Implementation Tasks

1. **Monitoring:** Add metrics for settings file operations
2. **Alerting:** Create alerts for configuration errors
3. **Maintenance:** Regular backup verification
4. **Enhancement:** Consider adding configuration UI in future iterations