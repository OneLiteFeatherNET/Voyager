# Documentation templates

This page holds the templates and rules for Voyager documentation. `voyager-docs-writer` uses them. Every document belongs to exactly one Diátaxis type, so pick the type before you write.

## Choose the type

| The reader needs to | Type | Location | File name |
|---|---|---|---|
| Learn for the first time | Tutorial | `docs/tutorials/` | `tutorial-topic.md` |
| Do a specific task | How-to guide | `docs/guides/` | `how-to-verb-noun.md` |
| Look up facts | Reference | `docs/reference/` | `noun-noun.md` |
| Understand why | Explanation | `docs/explanation/` | `topic-name.md` |
| Record a significant decision | ADR | `docs/decisions/` | `NNNN-short-title.md` |
| Upgrade between versions | Migration guide | `docs/migration/` | `vX-to-vY.md` |

Do not mix types. A tutorial that explains too much becomes an explanation, and a reference that holds steps becomes a how-to.

## Writing rules

- Write in English, in active voice, present tense, and address the reader as "you".
- Use sentence case in headings. Do not skip heading levels.
- Keep sentences short. Put the answer first.
- Use numbered lists for steps and tables for lookup data.
- Put code, commands, paths and identifiers in backticks. Give complete, runnable examples.
- Never hard-code a version that lives in a build file. Point to the file instead.

## ADR (MADR)

`.claude/skills/adr.md` is the entry point for creating an ADR. It states the approval and alternatives rules. This page holds the full MADR layout. ADRs in this repository live in `docs/decisions/`, numbered in sequence, for example `0001-firework-boost-in-ecs.md`. Do not edit an accepted ADR. Write a new one that supersedes it, and link both ways.

```markdown
# ADR-NNNN: <short title, a noun phrase>

## Status

<Proposed | Accepted | Deprecated | Superseded by [ADR-NNNN](NNNN-title.md)>

## Date

YYYY-MM-DD

## Decision makers

- <name or role>

## Context and problem statement

<2 to 3 sentences of facts and forces. No opinions.>

## Decision drivers

- <force or concern>

## Considered options

- <Option A>
- <Option B>

## Decision outcome

Chosen option: **<Option A>**, because <specific reason>.

### Consequences

- Good, because <specific outcome>
- Bad, because <specific, honest cost>

### Confirmation

<How to verify the decision in code review or tests.>

## Pros and cons of the options

### <Option A>

- Good, because <argument>
- Bad, because <argument>

## More information

<Links to related ADRs, issues and pull requests.>
```

ADR rules:

- One decision per ADR.
- Record rejected options and why.
- List the negative consequences. Quantify where you can.

## How-to guide

Title: active verb and noun.

```markdown
# <Verb noun>

<One sentence: when and why to do this task.>

## Prerequisites

- <requirement with a link>

## <Task name>

1. <Imperative step.> <Expected outcome.>
1. <Imperative step.>

## Verify

<How to confirm success, with the expected output.>

## Related topics

- [<related page>](path.md)
```

## Explanation

Title: a noun or noun phrase.

```markdown
# <Noun phrase>

<2 to 3 sentences: what it is and why it exists.>

## How it works

<The mechanism. Add a diagram when it clarifies structure.>

## Design rationale

<Why this approach. Link the ADR.>

## Related topics

- [<ADR>](../decisions/NNNN-title.md)
```

## Reference

Title: a noun. The structure mirrors the code or the data it describes.

```markdown
# <Noun>

<One sentence: what this page documents.>

## <Class, module or file>

<One sentence: what it does.>

### Fields

| Field | Type | Required | Description |
|---|---|---|---|
| `name` | `String` | Yes | <plain description> |

### Methods

#### `method(param)`

<One sentence.>

**Returns:** `Type`, <description>
**Throws:** `ExceptionType`, <when>
```

Before you write a path, class or command into a page, check that it exists in the repository.

## Troubleshooting entry

```markdown
### <Symptom or short error text>

You might get this error:

    <exact message>

This error occurs when <cause>.

To resolve this issue:

1. <step>
```

Use "workaround" for a temporary fix and "resolve" for a permanent one. If an error has several causes, use a table with Cause and Solution columns.

## Migration guide

Sections in order: overview, before you begin, breaking changes (critical, important, minor, each with before and after), step-by-step migration, configuration changes, deprecated features, verify, rollback, known issues.

## Changelog

The changelog follows Keep a Changelog, with the sections Added, Changed, Deprecated, Removed, Fixed and Security. Release notes come from release-please in this repository, so do not edit generated entries by hand.

## Before you finish

- The document has exactly one Diátaxis type.
- Every path, class and command was checked against the repository.
- Headings use sentence case and do not skip levels.
- Links resolve.
- Any new page is linked from its section's index.
