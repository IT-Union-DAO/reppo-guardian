# Discord Dump Command

## ADDED Requirements

### Requirement: Discord Dump Command
The application SHALL provide a Discord slash command to dump scam validation data to JSONL files.
#### Scenario:
Given a moderator needs to access scam validation data
When they use the dump-scam-data command
Then it SHALL generate a JSONL file with filtered scam data
And it SHALL send the file to the moderation chat
And it SHALL support filtering by verdict, channel, and date range

### Requirement: Dump Command Filtering
The dump command SHALL support filtering options for verdict, channel, and time range.
#### Scenario:
Given a moderator wants specific scam data
When they execute dump command with filters
Then it SHALL filter by verdict (SCAM, SAFE, UNSURE)
And it SHALL filter by channel ID if provided
And it SHALL filter by date range (default last 7 days)
And it SHALL limit results to prevent large file sizes

### Requirement: Moderator Permission Check
The dump command SHALL only be available to users with moderator permissions.
#### Scenario:
Given a non-moderator user tries to use dump command
When they execute the command
Then it SHALL deny access with appropriate error message
And it SHALL only allow verified moderators to dump data

### Requirement: JSONL File Generation
The dump command SHALL generate properly formatted JSONL files compatible with existing schema.
#### Scenario:
Given filtered scam data is ready for export
When the JSONL file is generated
Then it SHALL follow the exact SpamLogEntry schema
And it SHALL include all fields from the database
And it SHALL maintain proper JSON Lines format (one JSON object per line)

### Requirement: File Attachment to Discord
The dump command SHALL send the generated JSONL file as a Discord attachment.
#### Scenario:
Given the JSONL file is generated
When sending to Discord chat
Then it SHALL attach the file with descriptive filename
And it SHALL include summary information in the message
And it SHALL handle file size limits appropriately

### Requirement: Error Handling and Feedback
The dump command SHALL provide clear feedback for success and error conditions.
#### Scenario:
Given the dump command is executed
When processing completes or fails
Then it SHALL provide success confirmation with file details
And it SHALL handle database errors gracefully
And it SHALL provide meaningful error messages to users

## MODIFIED Requirements

### Requirement: Command Registration
Discord command registration SHALL include the new dump-scam-data command with proper options.
#### Scenario:
Given the application starts
When Discord slash commands are registered
Then it SHALL include the dump-scam-data command
And it SHALL register all required options and choices
And it SHALL set appropriate permissions and descriptions