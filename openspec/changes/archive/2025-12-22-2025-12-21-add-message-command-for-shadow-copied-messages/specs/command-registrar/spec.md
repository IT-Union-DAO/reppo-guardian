# Command Registrar Specification

## MODIFIED Requirements

### Requirement: Message command registration
The system MUST support registration of message context menu commands in addition to slash commands.

#### Scenario: System registers message commands alongside slash commands
Given the CommandRegistrar is registering commands for a guild
When the registerCommands method is called
Then the system MUST register both slash commands and message commands
And message commands MUST be registered with appropriate permissions
And message commands MUST be guild-scoped for development

#### Scenario: Mark Message command registration
Given the system needs to register the Mark Message command
When the command registrar processes command definitions
Then it MUST register a message command named "Mark Message"
And restrict it to users with ModerateMembers or Administrator permissions
And make it available in the message context menu