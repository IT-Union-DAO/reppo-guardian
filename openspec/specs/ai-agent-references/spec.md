# ai-agent-references Specification

## Purpose
TBD - created by archiving change add-ai-agent-references. Update Purpose after archive.
## Requirements
### Requirement: AI Agent References Documentation
The project SHALL provide comprehensive documentation mapping AI agents, MCP servers, and tools to specific development workflows.

#### Scenario: Developer needs tool selection guidance
- **WHEN** a developer starts a new task
- **THEN** they can reference the AI Agent References section to identify appropriate tools
- **AND** understand which MCP servers to use for specific workflows

#### Scenario: AI agent requires workflow guidance
- **WHEN** an AI agent is working on the project
- **THEN** it can consult the tool mappings to select appropriate MCP servers and tools
- **AND** follow established workflow patterns for consistency

### Requirement: MCP Server Workflow Mappings
The documentation SHALL specify which MCP servers should be used for different types of development tasks, with documentation MCP servers referenced in each implementation plan.

#### Scenario: Documentation research task
- **WHEN** a developer needs to research technical documentation
- **THEN** the docs-mcp-server SHALL be used for accessing Koog, Kord-wiki, and other technical docs
- **AND** web-search MCP SHALL be used for additional web research
- **AND** specific MCP servers for documentation SHALL be referenced in each implementation plan

#### Scenario: External infrastructure reference
- **WHEN** a developer needs reference for deployed bot infrastructure
- **THEN** tg-admin bot SHALL be used as reference for CI/CD and deployment patterns
- **AND** the repository SHALL be consulted for best practices

### Requirement: Workflow Pattern Definitions
The project SHALL define standard workflow patterns for different development scenarios.

#### Scenario: Feature development workflow
- **WHEN** implementing a new feature
- **THEN** the workflow SHALL follow: Code creation → Testing → Documentation → Review
- **AND** specific tools SHALL be recommended for each phase

#### Scenario: Bug fixing workflow
- **WHEN** addressing a bug report
- **THEN** the workflow SHALL follow: Investigation → Fix → Validation → Documentation
- **AND** appropriate debugging and testing tools SHALL be utilized

#### Scenario: Documentation update workflow
- **WHEN** updating project documentation
- **THEN** the workflow SHALL follow: Research → Writing → Review → Publication
- **AND** documentation-specific tools SHALL be employed

### Requirement: Tool Selection Matrix
The documentation SHALL include a matrix mapping development tasks to recommended tools and MCP servers.

#### Scenario: Quick tool reference
- **WHEN** a developer needs to quickly identify tools for a task
- **THEN** the tool selection matrix SHALL provide immediate guidance
- **AND** include both primary and alternative tool options

#### Scenario: Tool capability discovery
- **WHEN** exploring available development tools
- **THEN** the matrix SHALL categorize tools by functionality
- **AND** provide use case examples for each tool category

### Requirement: Implementation Plan Documentation References
Each implementation plan SHALL reference appropriate MCP servers for documentation tasks.

#### Scenario: Creating implementation plan
- **WHEN** drafting an implementation plan for a feature
- **THEN** the plan SHALL reference docs-mcp-server for technical documentation access
- **AND** specify which documentation sources will be consulted
- **AND** include web-search MCP for additional research requirements

