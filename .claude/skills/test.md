---
name: test
description: Run tests for a specific voyager module or all modules and summarize results.
---

# Run Tests

Run tests and provide a clear summary.

## Steps

1. Determine scope from user input: a module such as `:voyager:race:test`, or `test` for everything. Prefer one module over the full suite.
2. Run the tests through the slot runner:
```bash
heavy ./gradlew :voyager:race:test --max-workers=2
```
3. Count PASSED, FAILED, SKIPPED
4. For failures: show test name + error message
5. Suggest fixes for failing tests

## Output
- Total: X passed, Y failed, Z skipped
- Failed test details (if any)
- Suggested fixes
