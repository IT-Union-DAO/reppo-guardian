## Context
The project currently lacks clear guidance on which AI agents, MCP servers, and tools should be used for different development workflows. This leads to inconsistent tool usage and potential inefficiencies in development processes.

## Goals / Non-Goals
- Goals: 
  - Provide clear tool selection guidance
  - Define workflow patterns for consistency
  - Improve developer onboarding experience
  - Ensure proper MCP server utilization
- Non-Goals:
  - Restrict tool usage (guidance is recommendation, not enforcement)
  - Define technical implementation details
  - Create new tool integrations

## Decisions
- Decision: Create comprehensive tool mapping matrix in README.md
  - Why: Provides quick reference for developers
  - Alternatives considered: Separate tool guide document, inline code comments
- Decision: Update AGENTS.md with workflow-specific guidance
  - Why: Central location for AI agent instructions
  - Alternatives considered: New workflow.md file, integration in project.md

## Tool Categories
1. **Development Tools**: Code creation, modification, debugging
2. **Documentation Tools**: README updates, spec creation, API docs
3. **Testing Tools**: Unit tests, integration tests, performance testing
4. **Infrastructure Tools**: CI/CD, deployment, monitoring
5. **Research Tools**: Documentation lookup, web search, dependency analysis

## MCP Server Mappings
- `docs-mcp-server`: For accessing Koog, Kord-wiki, and other technical documentation (referenced in implementation plans)
- `web-search`: For web navigation and research tasks

## External References
- `tg-admin bot`: Reference for full end-to-end deployed bot infrastructure (https://github.com/IT-Union-DAO/tg-admin)

## Workflow Patterns
1. **Feature Development**: Code creation → Testing → Documentation
2. **Bug Fixing**: Investigation → Fix → Validation → Documentation
3. **Documentation Updates**: Research → Writing → Review
4. **Infrastructure Changes**: Planning → Implementation → Testing → Deployment

## Risks / Trade-offs
- Risk: Tool recommendations may become outdated
  - Mitigation: Regular review and update process
- Trade-off: More detailed guidance vs. flexibility
  - Decision: Provide recommendations with alternatives noted

## Migration Plan
1. Create initial documentation structure
2. Populate with current tool mappings
3. Review with team for completeness
4. Establish regular update cadence

## Open Questions
- How frequently should tool recommendations be reviewed?
- Should we include version-specific tool guidance?
- Do we need separate guidance for different experience levels?