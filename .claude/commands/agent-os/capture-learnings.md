# Capture Learnings

Capture implemented solutions, decisions, and patterns to long-term memory after successful implementation.

## Purpose

After completing a feature or fix, capture the learnings so future work can benefit from this experience.

## Process

### Step 1: Identify the Spec

Ask which spec this corresponds to:

```
Which spec did we just implement?

- Provide the spec folder name (e.g., 2026-01-15-1430-user-comment-system)
- Or say "latest" for the most recent spec
```

Read the spec folder to understand context.

### Step 2: Capture Decisions

Use AskUserQuestion to identify key decisions:

```
What were the key architectural or technical decisions made during this implementation?

Examples:
- Chose GraphQL over REST for flexible queries
- Used React Query for server state management
- Implemented circuit breaker for external API calls

(Type your decisions or say "skip" if none)
```

For each decision, use `mcp__subcog__subcog_capture`:
- `namespace: "decisions"`
- `content: "{decision description with rationale}"`
- `tags: ["{feature-area}", "{technology}", "architecture"]`
- `source: "spec/{folder-name}/"`

### Step 3: Capture Patterns

Ask about reusable patterns:

```
What patterns emerged that should be reusable?

Examples:
- Error handling pattern for async operations
- Component composition pattern for modals
- Testing pattern for API integrations

(Type the patterns or say "skip")
```

For each pattern, use `mcp__subcog__subcog_capture`:
- `namespace: "patterns"`
- `content: "{pattern description with code example if applicable}"`
- `tags: ["{pattern-type}", "{technology}"]`
- `source: "spec/{folder-name}/"`

### Step 4: Capture Learnings

Ask about lessons learned:

```
What did we learn from this implementation?

Examples:
- Discovered X library doesn't handle Y edge case
- Found Z pattern to be more maintainable than expected
- Learned that approach A performs better than B

(Type the learnings or say "skip")
```

For each learning, use `mcp__subcog__subcog_capture`:
- `namespace: "learnings"`
- `content: "{learning description with context}"`
- `tags: ["{topic}", "performance", "gotcha"]`
- `source: "spec/{folder-name}/"`

### Step 5: Confirmation

```
Captured:
- {N} decisions
- {N} patterns
- {N} learnings

These will be available for future planning sessions.
```

## Best Practices

- **Capture sooner than later** — Fresh memories are more accurate
- **Include the "why"** — Rationale is as important as the decision
- **Tag for discoverability** — Good tags make memories easier to find
- **Link to source** — Always include the spec reference
