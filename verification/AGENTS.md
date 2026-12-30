# Integration checks

Run the commands in these guides from the repository root. Use the actual packaged library and an isolated consumer. Keep all fixtures out of publishing, signing and release uploads.

| Directory | How it runs |
| --- | --- |
| [consumer](consumer/AGENTS.md) | Independent Gradle build for Maven and Gradle metadata |
| [paper](paper/AGENTS.md) | Root project task `:paper-test-plugin:runServer` |
| [fabric](fabric/AGENTS.md) | Independent mod build against the staged distribution |
| [velocity](velocity/AGENTS.md) | Root project task `:velocity-smoke:build` |

## Server matrix

Test Spigot and Paper separately on `1.21.4`, `1.21.5`, `1.21.8`, `1.21.10`, `1.21.11`, `26.1.2`, `26.2`, `26.3` and `26.4.1`. Use Java 21 for 1.21.x and Java 25 for 26.x. Use verified GetBukkit JARs for Spigot and run-paper's shared cache for Paper. Do not run BuildTools.

Bind each server to loopback in a separate working directory. Keep authentication enabled. Reuse an accepted EULA file only with the user's authorization. Never accept the EULA on the user's behalf. Set a timeout for each run and shut down through the console. Keep worlds, logs, credentials and downloaded servers out of Git.

Capture one log per server. Follow the [command sequence](../docs/verification.md) and check the results with [verify-bukkit-log.ps1](verify-bukkit-log.ps1). Include the native sequence and pass `-Native` for argument changes. Inspect a decoded command packet as well. Exercise Fabric and Velocity with their own fixtures.

After building the publications, run `pwsh -File verification/verify-distributions.ps1` and `pwsh -File fabric/verify-artifact.ps1`. Record the actual builds, commands and limitations in [verification](../docs/verification.md). Keep player checks separate from console results.
