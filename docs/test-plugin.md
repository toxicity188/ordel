# Spigot and Paper integration fixtures

Build both with `./gradlew :test-plugin:build :paper-test-plugin:build`. The fixtures share declarations, language data and a standard plugin.yml. Install exactly one JAR.

- Spigot uses `test-plugin/build/libs/test-plugin-2.0.0-all.jar` and an isolated BukkitAudiences platform.
- Paper uses `verification/paper/build/libs/paper-test-plugin-2.0.0-all.jar` and the native command lifecycle. It loads the host Adventure implementation.

Use `./gradlew :test-plugin:runServer -PpaperVersion=1.21.4` or omit the property for 26.4.1. The run-paper plugin uses its shared server cache and a per-version `test-plugin/run/<version>` directory. Install JDK 21 and 25 to run both families. Set `server-ip=127.0.0.1` and retain online authentication. On first use, read the Minecraft EULA and accept it manually only if you agree.

For Spigot, download a JAR from [GetBukkit](https://getbukkit.org/download/spigot). Verify the SHA-256 against its [version listing](https://getbukkit.org/api/jars). Use a fresh server directory. Copy the Spigot plugin to `plugins/` and run `java -jar spigot-<version>.jar nogui` with the appropriate Java version. Keep worlds and configurations separate between releases.

## Console checks

- `ot help` shows accessible commands. `ot world help` omits player-only time controls.
- `ot give` and `ot give foo bar nope` each produce a single ERROR header with the same Usage as help.
- `ot heal` denies a console sender with a generic error and an accessible help link.
- `ot rl` reloads language data and sends the raw success message. Finish with `stop`.

## In-game checks

All fixture permissions default to operators. Grant individual nodes to test changes.

| Command | Permission | Check |
| --- | --- | --- |
| `/ot help` | `ordeltest.help` | Literal suggestions, hover text and visible rows |
| `/ot world help` | `ordeltest.world.help` | Nested help and player restriction |
| `/ot world time 6000` | `ordeltest.world.time` | Suggested ticks and actual time, bounded to 0 through 23999 |
| `/ot heal` | `ordeltest.heal` | Restore health and food |
| `/ot give Alex diamond 3` | `ordeltest.give` | Deliver items to an online player, bounded to 1 through 64 |
| `/ot reload` | `ordeltest.reload` | Change a translation, reload and verify the new message |

With the time permission, type `/ot world time ` and press Tab. Check for `0`, `6000`, `12000` and `18000`. Revoke the permission, refresh the command tree and check that the tick values disappear.

Switch between Korean and English. Check click suggestions, argument hovers, player visibility and inventory overflow. Remove a permission, refresh the player command tree and repeat help and execution. Use a small page size to exercise the previous and next controls. Verify malformed YAML leaves the active messages intact.
