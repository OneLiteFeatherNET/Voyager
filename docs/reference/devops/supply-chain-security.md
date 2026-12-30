# Supply-chain security recipes

This page covers vulnerability scanning, SBOMs, provenance and image signing.

## What the repository does today

| Check | Where | Behaviour |
|---|---|---|
| Trivy file-system scan (`vuln`, `secret`; `CRITICAL`, `HIGH`) | `.github/workflows/security.yml`, through the shared `security-scan.yml` workflow | Runs on pull requests, on `main`, weekly and on demand. Report-only (`fail-on-findings: false`), with SARIF upload. |
| CycloneDX SBOM | `security.yml` and `release-please.yml` | `aquasecurity/trivy-action` with `format: cyclonedx` and `exit-code: '0'`. The release job attaches `bom.json` to the GitHub release. |

The repository does not sign images or jars and does not attest provenance yet. The sections below are recipes for when it does.

## Trivy

- Pin `aquasecurity/trivy-action` to a commit SHA, as for any action (see [GitHub Actions](github-actions.md)). The workflows use a version tag today.
- A scan gate reports `CRITICAL` and `HIGH` findings. Set `limit-severities-for-sarif: true` so the SARIF file holds only those severities.
- An SBOM is an inventory. Never fail a job on it.
- To make the scan block merges, change `fail-on-findings` to `true` in `security.yml` as a separate, reviewed change.

## SBOM

Attach one CycloneDX SBOM to each release. Generate it from the tagged checkout, as `release-please.yml` does, so the SBOM matches the released source.

## Build provenance

To attest the release jars, give the job `id-token: write` and `attestations: write`, and use the `actions/attest` action with `subject-path` set to the jar glob. The older `actions/attest-build-provenance` action is deprecated.

## Cosign signing

Sign container images keyless with Sigstore. Cosign v3 requires a bundle:

```yaml
- uses: sigstore/cosign-installer@<full-commit-sha> # v4
- run: |
    cosign sign --yes \
      --bundle voyager-server.bundle \
      ghcr.io/onelitefeathernet/voyager-server@${{ steps.build.outputs.digest }}
```

Sign by digest, never by tag. The job needs `id-token: write` and `packages: write`. Verify with `cosign verify` and pin the expected identity and issuer.

Check the current action versions and the Cosign flags against their release notes before you copy this recipe, because both change between major versions.

## Secrets

- Scope secrets to the job or step that needs them.
- Prefer OIDC over long-lived credentials.
- Never print a secret, and never write one to an image layer or a template.
