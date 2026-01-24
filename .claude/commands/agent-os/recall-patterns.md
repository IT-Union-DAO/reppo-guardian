# Recall Patterns

Manually recall relevant memories, patterns, and decisions from long-term memory.

## Usage

```
/recall-patterns
/recall-patterns authentication patterns
/recall-patterns react state management
```

## Process

### Step 1: Determine Query

If user provided a topic, use it. Otherwise:

```
What topic should I search for relevant patterns?

Examples:
- "authentication patterns"
- "error handling strategies"
- "react component composition"
```

### Step 2: Search Memories

Use `mcp__subcog__subcog_recall`:
- `query: "{user's topic}"`
- `namespace: ["patterns", "learnings", "decisions"]`
- `limit: 10`
- `detail: "medium"`

### Step 3: Present Results

Format the recalled memories in a readable way:

```
## Relevant Memories

### Patterns

- **{pattern name}**: {summary}
  Source: {source file}

### Learnings

- **{learning summary}**
  Source: {source file}

### Decisions

- **{decision summary}**
  Source: {source file}
```

## Use Cases

- Starting work on a new feature
- Investigating a bug or issue
- Planning a refactoring
- Onboarding to a codebase
