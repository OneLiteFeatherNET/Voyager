---
name: release
description: Runs the release checklist and writes player-facing patch notes. Use when the producer sees a release-ready main branch or the owner asks for a release. A breaking release needs the owner's decision.
---

# Release

## Step 1: Checklist

Delegate to `voyager-producer` (Agent tool): run the release checklist for the current main branch. It checks that CI on main is green, that merged changes are listed with their pull requests, that no level B decision is still inside its veto window, that no level C question is open, and that the release tooling's inputs (release-please configuration and commit types) are consistent. It returns the checklist with `file:line` or command evidence.

If any item fails, stop and report it.

## Step 2: Breaking releases are level C

If any merged change is breaking (a `!` after the scope or a `BREAKING CHANGE:` footer), the release is level C. Do not proceed on your own: run the `decide` skill and wait for the owner's answer.

## Step 3: Patch notes

Delegate to `voyager-docs-writer`: player-facing patch notes from the merged pull requests. Plain language, from the player's point of view, English in the repository. Public communication is level C: the owner approves the text before it is published anywhere.

## Step 4: Release pull request

Prepare the release pull request notes with the checklist result and the patch notes. Follow `.github/pull_request_template.md`, a Conventional Commit title, and no session attribution.

## Output

The checklist with evidence, the patch notes, the release pull request notes, and open questions each with a level A, B or C.
