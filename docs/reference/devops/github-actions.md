# GitHub Actions recipes

This page lists the patterns to follow when you add or change a workflow in `.github/workflows/`.

## Current workflows

| File | Purpose |
|---|---|
| `build.yml` | Build and test on Ubuntu, Windows and macOS with Temurin 25 |
| `build-pr.yml` | Pull request build through the shared `OneLiteFeatherNET/workflows` workflow |
| `pr-lint.yml` | Pull request title lint through the shared workflow |
| `release-please.yml` | Release automation, release assets and release SBOM |
| `security.yml` | Trivy scan and CycloneDX SBOM |
| `close_invalid_prs.yml` | Closes invalid pull requests through the shared workflow |

The shared workflows are called as `OneLiteFeatherNET/workflows/.github/workflows/<name>.yml@<tag>`. All current calls use the same tag. Change them together.

## Pin actions

A mutable tag can be moved by whoever controls the action repository. Pin third-party actions to a full commit SHA and keep the version in a trailing comment:

```yaml
- name: Checkout repository
  uses: actions/checkout@<full-commit-sha> # v4
```

`build.yml` follows this form. `release-please.yml` and `security.yml` still use version tags (`actions/checkout@v7`, `aquasecurity/trivy-action@v0.36.0`). When you touch those files, pin the actions you edit.

To resolve the SHA behind a tag:

```bash
gh api repos/<owner>/<action>/git/ref/tags/<tag> --jq '.object.sha'
```

If the result has type `tag` rather than `commit`, dereference it before you copy it. Renovate keeps pinned digests current. `renovate.json` extends the shared OneLiteFeather presets.

## Set minimal permissions

Deny everything at the top of the workflow and grant per job:

```yaml
permissions:
  contents: read

jobs:
  release:
    permissions:
      contents: write
```

Grant `security-events: write` only to jobs that upload SARIF, and `id-token: write` only to jobs that sign or attest.

## Cache Gradle with the setup action

Use `gradle/actions/setup-gradle` and let it manage the cache. Do not add a manual `actions/cache` step for Gradle. `build.yml` makes the cache read-only on pull requests:

```yaml
- uses: gradle/actions/setup-gradle@<full-commit-sha> # v6
  with:
    cache-read-only: ${{ github.ref != 'refs/heads/main' && github.event_name == 'pull_request' }}
```

Do not run `./gradlew clean build` in CI, because it discards the build cache. The wrapper picks the Gradle version, so a workflow never names one.

## Reuse a workflow

Put shared steps in a workflow with the `workflow_call` trigger, and declare its inputs and secrets explicitly. The `env` context of the caller does not reach the called workflow. Pass values through `with:` and `secrets:`.

## Avoid known traps

- Do not combine `pull_request_target` with a checkout of the pull request head. That lets untrusted code run with repository secrets.
- Do not write secrets to job-level `env` when only one step needs them. Scope them to the step.
- Do not interpolate untrusted values, such as a pull request title, directly into `run:`. Pass them through `env:`.
- Prefer short-lived OIDC credentials over stored cloud secrets where the target supports them.
