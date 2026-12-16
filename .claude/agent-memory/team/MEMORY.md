# Team memory

Shared memory of the Voyager agent studio. Every agent reads this index at the start of a task. Only `voyager-docs-writer`, the curator, writes here, in a normal pull request.

Specs (`openspec/specs/`), ADRs (`docs/decisions/`) and reference pages (`docs/reference/`) remain the primary truth. This memory holds only what falls between them: pitfalls, project facts and proven patterns.

## Note format

One note per lesson, as `<topic>.md`:

```markdown
---
name: <short-kebab-case>
source: <PR, Vikunja task, playtest date or ADR>
date: <YYYY-MM-DD>
module: <voyager module or area>
review: <YYYY-MM-DD>
---

<the lesson in a few sentences, and how to apply it>
```

A lesson candidate without a source is not promoted. Notes past their review date are checked and removed if they no longer hold.

## Notes

None yet.
