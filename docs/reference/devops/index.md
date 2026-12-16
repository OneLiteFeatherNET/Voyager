# DevOps reference

This section holds reusable recipes for continuous integration, container images, CloudNet deployment and supply-chain checks. Each page lists what the repository does today and the recipe to follow when you extend it.

| Page | Contents |
|---|---|
| [GitHub Actions](github-actions.md) | Action pinning, minimal permissions, Gradle caching, reusable workflows |
| [Docker images](docker-images.md) | Multi-stage build, base image choice, JVM flags, `.dockerignore`, compose hardening |
| [CloudNet v4 deployment](cloudnet.md) | Task, template layering, REST upload, modules, secrets |
| [Supply-chain security](supply-chain-security.md) | Trivy scan, CycloneDX SBOM, build provenance, Cosign signing |

## Sources of truth

These pages explain recipes. They do not replace the files that define the current state:

- Gradle version: `gradle/wrapper/gradle-wrapper.properties`. Never copy the version into a document.
- Java and Minestom targets: `CLAUDE.md` and `voyager/platform/build.gradle.kts`.
- Workflows: `.github/workflows/`.
- Deployment layout and node contract: `docs/deployment/README.md`, `docs/deployment/cloudnet-task.json` and `docs/guides/how-to-deploy-on-cloudnet.md`.
