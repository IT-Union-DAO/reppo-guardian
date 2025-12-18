## Purpose
The Help Status Display capability shows bot activation status in the `/help` command response, informing administrators whether the bot is active based on required settings configuration (OpenRouter API key and shadow channel).

## ADDED Requirements

### Requirement: Bot Active Status Determination
The system SHALL determine bot activation status by checking if both OpenRouter API key and shadow channel ID are configured in SettingsRepository.

#### Scenario: Bot is active when all settings configured
- **WHEN** both OpenRouter API key and shadow channel ID are set for a guild
- **THEN** the bot status is "Active"
- **AND** message evaluation functionality is operational
- **AND** scam messages can be detected and removed

#### Scenario: Bot is inactive when OpenRouter key missing
- **WHEN** OpenRouter API key is not configured
- **AND** shadow channel ID is configured
- **THEN** the bot status is "Inactive"
- **AND** the help message indicates API key is missing

#### Scenario: Bot is inactive when shadow channel missing
- **WHEN** OpenRouter API key is configured
- **AND** shadow channel ID is not configured
- **THEN** the bot status is "Inactive"
- **AND** the help message indicates shadow channel is missing

#### Scenario: Bot is inactive when both settings missing
- **WHEN** neither OpenRouter API key nor shadow channel ID are configured
- **THEN** the bot status is "Inactive"
- **AND** the help message indicates both settings are missing

---

### Requirement: Help Command Status Display
The system SHALL display bot activation status in the `/help` command response with visual indicators and configuration details.

#### Scenario: Display active status
- **WHEN** the bot is active (both settings configured)
- **THEN** help response includes "✅ Status: Active"
- **AND** shows "• OpenRouter API: ✅ Configured"
- **AND** shows "• Shadow Channel: ✅ Configured (<#$channelId>)"
- **AND** does not show activation instructions

#### Scenario: Display inactive status with missing API key
- **WHEN** the bot is inactive due to missing API key
- **THEN** help response includes "❌ Status: Inactive"
- **AND** shows "• OpenRouter API: ⚠️ Not configured"
- **AND** shows "• Shadow Channel: ✅ Configured (<#$channelId>)"
- **AND** includes activation instructions for admin

#### Scenario: Display inactive status with missing shadow channel
- **WHEN** the bot is inactive due to missing shadow channel
- **THEN** help response includes "❌ Status: Inactive"
- **AND** shows "• OpenRouter API: ✅ Configured"
- **AND** shows "• Shadow Channel: ⚠️ Not configured"
- **AND** includes activation instructions for admin

#### Scenario: Display inactive status with all settings missing
- **WHEN** the bot is inactive due to all settings missing
- **THEN** help response includes "❌ Status: Inactive"
- **AND** shows "• OpenRouter API: ⚠️ Not configured"
- **AND** shows "• Shadow Channel: ⚠️ Not configured"
- **AND** includes activation instructions for admin

---

### Requirement: Admin Activation Instructions
The system SHALL provide clear instructions to administrators on how to activate the bot when settings are missing.

#### Scenario: Show activation instructions when inactive
- **WHEN** the bot status is inactive
- **THEN** the help message includes an admin section
- **AND** shows "**Admin:** Configure missing settings to activate the bot:"
- **AND** lists commands to set missing settings
- **AND** mentions `/settings openrouter-key-set <key>` if API key missing
- **AND** mentions `/settings shadow-channel-set <channelId>` if shadow channel missing

#### Scenario: Hide activation instructions when active
- **WHEN** the bot status is active
- **THEN** activation instructions are not shown
- **AND** the help message focuses on bot capabilities and usage

---

### Requirement: Settings Retrieval in Help Handler
The system SHALL retrieve configuration settings from SettingsRepository to determine bot status.

#### Scenario: Retrieve OpenRouter API key status
- **WHEN** HelpCommandHandler prepares the status display
- **THEN** it calls `settingsRepository.getSetting(guildId, SettingKeys.OPENROUTER_API_KEY)`
- **AND** checks if the result is null or non-null
- **AND** uses the result to determine API key configuration status

#### Scenario: Retrieve shadow channel ID status
- **WHEN** HelpCommandHandler prepares the status display
- **THEN** it calls `settingsRepository.getSetting(guildId, SettingKeys.SHADOW_CHANNEL_ID)`
- **AND** checks if the result is null or non-null
- **AND** uses the result to determine shadow channel configuration status
- **AND** includes channel mention in display if configured

---

### Requirement: Channel Mention Formatting
The system SHALL format the shadow channel ID as a Discord channel mention when displaying in help response.

#### Scenario: Format channel ID as mention
- **WHEN** shadow channel ID is configured
- **THEN** it is displayed as `<#$channelId>` in the help message
- **AND** Discord renders it as a clickable channel mention
- **AND** users can click to navigate to the shadow channel

#### Scenario: Handle missing channel ID display
- **WHEN** shadow channel ID is not configured
- **THEN** the display shows "⚠️ Not configured" instead of a channel mention
- **AND** no channel link is rendered

---

## MODIFIED Requirements

### Requirement: Help Command Enhancement (from settings-commands spec)
The system SHALL update the `/help` command to display bot activation status.

**MODIFICATION**: Add status display section to existing help message.

#### Scenario: Help command includes status (UPDATED)
- **WHEN** a user executes `/help`
- **THEN** the response includes bot status section
- **AND** shows configuration status for required settings
- **AND** includes activation instructions if inactive
- **AND** maintains existing help content (welcome message, command list)
