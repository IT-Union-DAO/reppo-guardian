# Shape Spec

Gather context and structure planning for significant work. **Run this command while in plan mode.**

## Important Guidelines

- **Always use AskUserQuestion tool** when asking the user anything
- **Offer suggestions** — Present options the user can confirm, adjust, or correct
- **Keep it lightweight** — This is shaping, not exhaustive documentation

## Prerequisites

This command **must be run in plan mode**.

**Before proceeding, check if you are currently in plan mode.**

If NOT in plan mode, **stop immediately** and tell the user:

```
Shape-spec must be run in plan mode. Please enter plan mode first, then run /shape-spec again.
```

Do not proceed with any steps below until confirmed to be in plan mode.

## Process

### Step 1: Clarify What We're Building

Use AskUserQuestion to understand the scope:

```
What are we building? Please describe the feature or change.

(Be as specific as you like — I'll ask follow-up questions if needed)
```

Based on their response, ask 1-2 clarifying questions if the scope is unclear. Examples:
- "Is this a new feature or a change to existing functionality?"
- "What's the expected outcome when this is done?"
- "Are there any constraints or requirements I should know about?"

### Step 1.5: Recall Relevant Memories from Long-Term Memory

Before proceeding with planning, initialize subcog session and recall relevant memories that might inform this work.

**Use the subcog MCP tools:**

1. **Initialize subcog session** (if not already initialized):
   - Use `mcp__subcog__subcog_init` with:
     - `include_recall: true`
     - `recall_query: "{feature description} OR related patterns OR similar implementations"`
     - `recall_limit: 5`

2. **Search for specific relevant memories** based on the feature scope:
   - Use `mcp__subcog__subcog_recall` with:
     - `query: "{specific aspect of the feature}"`
     - `namespace: ["patterns", "learnings", "decisions"]`
     - `limit: 10`
     - `detail: "medium"`

3. **Present recalled memories to the user**:

```
I found these relevant memories from past work:

- **{memory title}** ({namespace}): {brief summary}
- **{memory title}** ({namespace}): {brief summary}

Should these inform our planning approach?
```

If no relevant memories are found, note this and proceed.

### Step 2: Gather Visuals

Use AskUserQuestion:

```
Do you have any visuals to reference?

- Mockups or wireframes
- Screenshots of similar features
- Examples from other apps

(Paste images, share file paths, or say "none")
```

If visuals are provided, note them for inclusion in the spec folder.

### Step 2.5: Search Documentation for Technical Context

If the feature involves technologies, frameworks, or patterns that would benefit from documentation lookup:

1. **Ask before scraping**:

```
This feature involves {technologies/topics}. Should I search documentation for relevant patterns and best practices?

Topics to research:
- {topic 1}
- {topic 2}

(yes / specify topics / skip)
```

2. **If yes, use docs-mcp-server to search**:
   - For library docs: `mcp__docs-mcp-server__search_docs` with library name and query
   - For general docs: `mcp__web-reader__webReader` or `mcp__docs-mcp-server__fetch_url`

3. **Present findings and iterate**:

```
I found relevant documentation:

- **{library/docs}**: {key finding that applies}
- **{library/docs}**: {key finding that applies}

Based on this documentation, let me revisit our planning approach with this new context:

{Updated analysis incorporating documentation findings}

Does this updated approach look good?
```

**Important**: After scraping documentation, perform a second iteration of planning to incorporate findings. The documentation may reveal patterns, constraints, or best practices that should inform the technical approach.

Skip this step if the feature is well-understood and doesn't require doc lookup.

### Step 3: Identify Reference Implementations

Use AskUserQuestion:

```
Is there similar code in this codebase I should reference?

Examples:
- "The comments feature is similar to what we're building"
- "Look at how src/features/notifications/ handles real-time updates"
- "No existing references"

(Point me to files, folders, or features to study)
```

If references are provided, read and analyze them to inform the plan.

### Step 3.5: Use Code Graph Analysis for Reference Finding

If the repository is indexed with CodeGraphContext, use it to find similar implementations and patterns:

1. **Check if repository is indexed**:
   - Use `mcp__CodeGraphContext__list_indexed_repositories`
   - If not indexed, ask if user wants to index the project

2. **Search for similar patterns**:
   - Use `mcp__CodeGraphContext__find_code` with keywords from the feature scope
   - Use `mcp__CodeGraphContext__analyze_code_relationships` with query types like:
     - `find_callers` / `find_callees` — Find related function calls
     - `find_importers` — Find files using similar modules
     - `class_hierarchy` — Find related class structures

3. **Present findings alongside manual references**:

```
Code graph analysis found these related implementations:

- **{file/function}**: {why it's relevant}
- **{file/function}**: {why it's relevant}

These may be useful as reference implementations.
```

4. **Update references.md** to include code graph findings

### Step 4: Check Product Context

Check if `agent-os/product/` exists and contains files.

If it exists, read key files (like `mission.md`, `roadmap.md`, `tech-stack.md`) and use AskUserQuestion:

```
I found product context in agent-os/product/. Should this feature align with any specific product goals or constraints?

Key points from your product docs:
- [summarize relevant points]

(Confirm alignment or note any adjustments)
```

If no product folder exists, skip this step.

### Step 5: Surface Relevant Standards

Read `agent-os/standards/index.yml` to identify relevant standards based on the feature being built.

Use AskUserQuestion to confirm:

```
Based on what we're building, these standards may apply:

1. **api/response-format** — API response envelope structure
2. **api/error-handling** — Error codes and exception handling
3. **database/migrations** — Migration patterns

Should I include these in the spec? (yes / adjust: remove 3, add frontend/forms)
```

Read the confirmed standards files to include their content in the plan context.

### Step 6: Generate Spec Folder Name

Create a folder name using this format:
```
YYYY-MM-DD-HHMM-{feature-slug}/
```

Where:
- Date/time is current timestamp
- Feature slug is derived from the feature description (lowercase, hyphens, max 40 chars)

Example: `2026-01-15-1430-user-comment-system/`

**Note:** If `agent-os/specs/` doesn't exist, create it when saving the spec folder.

### Step 7: Structure the Plan

Now build the plan with **Task 1 always being "Save spec documentation"**.

Present this structure to the user:

```
Here's the plan structure. Task 1 saves all our shaping work before implementation begins.

---

## Task 1: Save Spec Documentation

Create `agent-os/specs/{folder-name}/` with:

- **plan.md** — This full plan
- **shape.md** — Shaping notes (scope, decisions, context from our conversation)
- **standards.md** — Relevant standards that apply to this work
- **references.md** — Pointers to reference implementations studied
- **memories-recalled.md** — Relevant memories recalled during planning
- **visuals/** — Any mockups or screenshots provided

**Note**: After implementation completes, use `/capture-learnings` to persist new learnings to memory.

## Task 2: [First implementation task]

[Description based on the feature]

## Task 3: [Next task]

...

---

Does this plan structure look right? I'll fill in the implementation tasks next.
```

### Step 8: Complete the Plan

After Task 1 is confirmed, continue building out the remaining implementation tasks based on:
- The feature scope from Step 1
- Memories recalled from Step 1.5
- Documentation insights from Step 2.5
- Patterns from reference implementations (Steps 3 and 3.5)
- Constraints from standards (Step 5)

Each task should be specific and actionable.

### Step 9: Ready for Execution

When the full plan is ready:

```
Plan complete. When you approve and execute:

1. Task 1 will save all spec documentation first
2. Then implementation tasks will proceed

Ready to start? (approve / adjust)
```

## Output Structure

The spec folder will contain:

```
agent-os/specs/{YYYY-MM-DD-HHMM-feature-slug}/
├── plan.md           # The full plan
├── shape.md          # Shaping decisions and context
├── standards.md      # Which standards apply and key points
├── references.md     # Pointers to similar code
├── memories-recalled.md  # Memories recalled during planning
└── visuals/          # Mockups, screenshots (if any)
```

## shape.md Content

The shape.md file should capture:

```markdown
# {Feature Name} — Shaping Notes

## Scope

[What we're building, from Step 1]

## Decisions

- [Key decisions made during shaping]
- [Constraints or requirements noted]

## Context

- **Visuals:** [List of visuals provided, or "None"]
- **References:** [Code references studied, including code graph findings]
- **Product alignment:** [Notes from product context, or "N/A"]
- **Memories recalled:** [Relevant memories from long-term memory]
- **Documentation consulted:** [Docs looked up, if any]

## Standards Applied

- api/response-format — [why it applies]
- api/error-handling — [why it applies]
```

## standards.md Content

Include the full content of each relevant standard:

```markdown
# Standards for {Feature Name}

The following standards apply to this work.

---

## api/response-format

[Full content of the standard file]

---

## api/error-handling

[Full content of the standard file]
```

## references.md Content

```markdown
# References for {Feature Name}

## Similar Implementations

### {Reference 1 name}

- **Location:** `src/features/comments/`
- **Relevance:** [Why this is relevant]
- **Key patterns:** [What to borrow from this]

### {Reference 2 name}

...

## Code Graph Findings

[Findings from CodeGraphContext analysis, if any]
```

## memories-recalled.md Content

```markdown
# Memories Recalled for {Feature Name}

## Relevant Patterns

- **{pattern name}**: {summary}

## Relevant Learnings

- **{learning summary}**

## Relevant Decisions

- **{decision summary}**
```

## Tips

- **Keep shaping fast** — Don't over-document. Capture enough to start, refine as you build.
- **Visuals are optional** — Not every feature needs mockups.
- **Standards guide, not dictate** — They inform the plan but aren't always mandatory.
- **Specs are discoverable** — Months later, someone can find this spec and understand what was built and why.
- **Leverage memory** — Past work informs future planning through subcog recall.
- **Docs when needed** — Look up documentation for unfamiliar tech, iterate planning with findings.
- **Code graphs help** — Use CodeGraphContext to find similar patterns automatically.
