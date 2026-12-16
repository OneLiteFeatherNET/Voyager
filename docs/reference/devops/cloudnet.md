# CloudNet v4 deployment recipes

This page lists the CloudNet recipes that apply to Voyager. The step-by-step procedure is in `docs/guides/how-to-deploy-on-cloudnet.md`. The layout and node contract are in `docs/deployment/README.md`.

## Pinned release

The network runs CloudNet 4.0.0-RC17 (`CLAUDE.md`, ADR-0026). Every release candidate can carry breaking changes, so test an upgrade on a staging node first. `voyager-cloudnet-bridge` is a Minestom extension that loads from the node's `extensions/` folder. It compiles against CloudNet `compileOnly`, and no fat jar contains it. The Gradle check `verifyNoCloudNetInFatJars` enforces this.

## Task

Create the task with the console and start from `docs/deployment/cloudnet-task.json`:

```
tasks create task ElytraRace
```

Task files live at `local/tasks/<name>.json` on the node.

| Setting | Value | Reason |
|---|---|---|
| `processConfiguration.environment` | `MINECRAFT_SERVER` | CloudNet has no Minestom environment type. |
| `autoDeleteOnStop` | `true` | A game service must not keep stale state. |
| `minServiceCount` | `0` | The task starts no service on its own. |
| Static services | off | Same reason as `autoDeleteOnStop`. |

For the `VOYAGER_*` settings, see the settings table in `docs/guides/how-to-deploy-on-cloudnet.md`. To end a service after each finished cup, set `VOYAGER_RESTART_AFTER_CUP=true`.

## Templates

Templates apply in order, and a later template overwrites an earlier file:

```
Group "Global"   -> local:Global/default      applies to every service
Group "Minigame" -> local:Minigame/default    shared minigame files
Task  "ElytraRace" -> local:ElytraRace/default  server jar and config
Task  "ElytraRace" -> local:ElytraRace/maps     world files
```

Put the server jar and the world directories in the task's own template. Never put credentials in a template. Inject them as environment variables or as secret files, as the deployment guide describes.

## Upload with the REST module

The REST module is separate. Install it on the node with `modules install CloudNet-Rest`. Check the API prefix and the routes against the module's own OpenAPI page on your node before you script against them, because they have changed between module versions.

Automate the upload from CI instead of copying jars by hand. Rotate the REST token on a schedule and store it as a repository secret.

## Modules

| Module | Needed | Purpose |
|---|---|---|
| CloudNet-Bridge | Yes | Player routing, hub and fallback, maintenance bypass |
| CloudNet-Smart | Optional | Automatic scaling of game instances |
| CloudNet-Rest | Optional | Deployment automation |

## Rules

- Do not store database passwords or the Velocity secret in templates.
- Do not expect the bridge to configure proxy authentication for Minestom. The server reads the Velocity secret itself.
- Pin the CloudNet version in documents and in the network, and change both together.
