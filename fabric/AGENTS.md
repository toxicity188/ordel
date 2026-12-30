# Fabric

Target Minecraft 26.4 and its 26.4.x hotfixes on Java 25. Compile against 26.4 and check the isolated consumer on 26.4.1. Check the [catalog](../gradle/libs.versions.toml) and [mod metadata](build.gradle.kts) together when changing Loom, Loader, Fabric API or Adventure Platform Fabric.

## Registration and packaging

Use `CommandRegistrationCallback` and native `CommandSourceStack`. Rebuild the native nodes whenever Fabric replaces the dispatcher. Use either the subscription or a caller-owned callback with `install` for registry-dependent arguments. Closing a subscription affects future rebuilds.

Check that Minecraft can serialize arguments, permissions and suggestions for parsing and completion. Check access again at execution. Use native server audiences and keep world mutations on the server thread.

Include only Ordel core and engine through Loom. Expose external libraries through `api`. Leave Minecraft, Loader, Fabric API and Brigadier to the host. Inspect nested mod IDs and classes before adding an include.

## Verification

Run `./gradlew :fabric:test :fabric:jar` and `pwsh -File fabric/verify-artifact.ps1`. Test the production JAR with the [isolated mod](../verification/fabric/AGENTS.md). Update the [Fabric guide](../docs/fabric.md) when host requirements, installation or lifecycle behavior change.

Test the live permission binding with Fabric API installed. Keep the default vanilla permission check available.
