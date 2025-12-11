# Database Migration

## ADDED Requirements

### Requirement: SQLite Database Integration
The application SHALL migrate from JSON file storage to SQLite database using Expose ORM for settings and scam validation data.
#### Scenario:
Given the application needs to store settings and scam validation data
When the application starts
Then it SHALL use SQLite database with Expose ORM
And it SHALL provide transaction support for data integrity
And it SHALL support concurrent access to data

### Requirement: Database Schema Management
The application SHALL use Flyway for database schema migrations and version control.
#### Scenario:
Given the database schema needs to evolve
When the application starts
Then Flyway SHALL automatically apply pending migrations
And it SHALL track migration versions in the database
And it SHALL provide rollback capabilities if needed

### Requirement: Settings Table Schema
The application SHALL create a settings table to store application configuration as key-value pairs.
#### Scenario:
Given application settings need to be persisted
When settings are saved or retrieved
Then they SHALL be stored in a normalized settings table
And each setting SHALL have a key, value, category, and timestamp
And the table SHALL support efficient lookups by key

### Requirement: Scam Log Table Schema
The application SHALL create a scam log table to store all scam validation data with proper indexing.
#### Scenario:
Given scam validation events occur
When they are logged
Then they SHALL be stored in a dedicated scam log table
And the table SHALL include all fields from SpamLogEntry
And it SHALL have indexes for common query patterns (timestamp, verdict, channel)

### Requirement: Database Manager Service
The application SHALL provide a DatabaseManager service for all database operations.
#### Scenario:
Given components need to access database
When they perform CRUD operations
Then they SHALL use the DatabaseManager service
And it SHALL provide type-safe operations using Expose
And it SHALL handle connection management and transactions

### Requirement: Data Migration from JSON
The application SHALL automatically migrate existing JSON settings to the new database schema.
#### Scenario:
Given existing JSON settings file exists
When the application starts for the first time
Then it SHALL read the JSON settings
And it SHALL migrate them to the database
And it SHALL create a backup of the original JSON file

### Requirement: Database Performance Optimization
The application SHALL configure SQLite for optimal performance in a bot environment.
#### Scenario:
Given the database is initialized
When connections are established
Then it SHALL enable WAL journal mode for better concurrency
And it SHALL configure appropriate synchronous settings
And it SHALL enable foreign key constraints

## MODIFIED Requirements

### Requirement: Settings Persistence
Settings persistence SHALL be implemented through database operations instead of JSON file operations.
#### Scenario:
Given application settings need to be updated
When updateSettings is called
Then the changes SHALL be persisted to the database
And the changes SHALL be transactionally consistent
And the changes SHALL be immediately available to all components

### Requirement: Scam Validation Logging
Scam validation logging SHALL be implemented through database insertion instead of JSONL file writing.
#### Scenario:
Given a message is classified by the LLM
When the classification result needs to be logged
Then it SHALL be inserted into the scam log table
And it SHALL include all relevant metadata
And it SHALL be queryable for future analysis