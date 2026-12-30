---
name: slice
description: Builds one vertical slice with Red/Green TDD in a worktree and opens the code pull request. Use for a merged proposal task, or for a level A bug that has a Vikunja task and a requirement reference.
---

# Slice: Red/Green TDD to a code pull request

## Input

One of:
- a task from a merged proposal (`openspec/changes/<name>/tasks.md`), or
- a level A bug with a Vikunja task and a reference to the requirement it restores. A bug fix that changes or adds a requirement is not level A: it needs a proposal first.

## Step 0: Stop-the-line

Check first, before any work. Stop and tell the owner if any of these holds:
- the main branch CI is red (`gh run list --branch main --limit 3`);
- the target module has confirmed open bugs and the input is a feature, not a bug fix (bugs go first, as `voyager-producer` applies it);
- the producer or the owner has declared a stop;
- the input depends on an unanswered level C question (use the `decide` skill).

## Step 1: Worktree

Create a worktree under `.claude/worktrees/<name>` on a new branch from `origin/main` (`git fetch origin`, then `git worktree add .claude/worktrees/<name> -b <branch> origin/main`). Never branch from the main checkout's current branch. The code pull request carries no file under `openspec/`.

## Step 2: Red

Delegate to `voyager-test-engineer` (Agent tool): write the failing test that states the requirement. Tests follow F.I.R.S.T. (see `CLAUDE.md`). For a bug, the first commit is a regression test that fails on the base commit. Run the test and record the red run (command and failure output).

## Step 3: Green

Delegate to a developer agent: `voyager-gameplay-developer` for physics, race and scoring code, `voyager-platform-developer` for Minestom and Falco adapters and composition roots. Pass the red test path and the requirement. The developer makes the test pass and must not touch tests. If the test is wrong, it reports back and `voyager-test-engineer` changes it.

## Step 4: Gates

Run through the slot runner with at most two workers, for example:
- `heavy ./gradlew :voyager:<module>:test --max-workers=2` (targeted module tests);
- `heavy ./gradlew :voyager:fitness:test --max-workers=2`;
- `python3 scripts/check-agent-team.py`.

All three must be green. Record each command and its result.

## Step 5: Review

Delegate the diff to `voyager-tech-reviewer`. It cites `file:line`. Fix confirmed findings through Step 3 and rerun the gates.

## Step 6: Commit and pull request

- Commit per Conventional Commits type, one type per commit, lower case, no trailing period. No session attribution trailers.
- Open the code pull request under the proposal's title (type and scope). Read and follow `.github/pull_request_template.md`. Write the body in English from the player's or reviewer's point of view and include the evidence: the red run, the green run and the gate results.
- Link the Vikunja task and the proposal.

## Step 7: Merge by level

Check the decision level (`docs/reference/decision-policy.md`) before merging:
- Level A: the session may merge when all gates are green.
- Level B: wait for the veto window of 48 hours after the daily report that lists the decision.
- Level C: wait for the owner's answer (`decide`).

After the merge, close the Vikunja task with the link, and remove the worktree (`git worktree remove`).

## Output

PR link, evidence (red and green runs, gates, review result), the decision level and the merge state. Open questions each carry a level A, B or C.
