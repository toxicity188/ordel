# Bukkit for Spigot

Compile against the Spigot API with JDK 25 and emit Java 21 bytecode. Keep Paper APIs out of the Bukkit adapter and its fixture. Supply Brigadier on the test runtime classpath. The plugin owns `BukkitAudiences`. Unregister commands before closing it.

## Registration

Use Bukkit APIs first. Keep CraftBukkit and NMS differences in `BukkitBrigadierBridge`. Resolve and cache reflection accessors during registration. Check reflected class and method names after renaming Java types.

Register and remove commands on the main thread. Check both ordinary and namespaced labels for collisions. Remove only owned entries and synchronize the client tree. Log the failed capability and its cause when falling back to Bukkit execution. Check the log for fallback warnings even if the console command succeeds.

## Verification

Run `./gradlew :bukkit:test :test-plugin:build` and the [Spigot matrix](../verification/AGENTS.md). Check registration, removal, reinstallation, usage and denied commands. Verify the [Spigot fixture](../test-plugin/AGENTS.md) isolates Adventure and excludes host classes. Document any fallback limitations in [platforms](../docs/platforms.md).

The Bukkit and Paper builds both compile `bukkit/src/shared/java`. Keep argument resolvers there limited to Bukkit and Brigadier APIs. Run both adapter tests after edits.
