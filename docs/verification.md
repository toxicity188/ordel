# Ordel 2.0 verification

These observations cover the packaged fixtures and the builds listed below. All server sessions used loopback networking. The Spigot fixture ran on GetBukkit JARs verified against the published SHA-256 values. The Paper fixture ran on builds selected by run-paper. Spigot registered, removed and reinstalled the commands. Paper closed the first subscription before the commands event and installed the second. Both stopped through the console.

| Minecraft | Java | Spigot build | Paper build |
| --- | --- | --- | --- |
| 1.21.4 | 21 | 4458 | 232 |
| 1.21.5 | 21 | 4504 | 114 |
| 1.21.8 | 21 | 4534 | 60 |
| 1.21.10 | 21 | 4570 | 130 |
| 1.21.11 | 21 | 4598 | 133 |
| 26.1.2 | 25 | 4632 | 74 |
| 26.2 | 25 | 4648 | 135 |
| 26.3 | 25 | 4666 | 278 |
| 26.4.1 | 25 | 4682 | 94 |

The recorded matrix used Spigot `26.4.1-R0.1-SNAPSHOT` and Paper `26.4.1.build.94-beta` for compilation. Current builds resolve the Spigot snapshot and Paper `26.4.1.build.+` separately. Both plugins target Java 21 bytecode.

All eighteen console sessions produced the following results.

- `ot help` showed the world, give and reload entries.
- `ot give` and `ot give foo bar nope` each showed `[!] Usage: /ordeltest give <player> <item> [amount]`.
- `ot rl` showed `Done.` and left the commands usable.
- `ot heal` showed `[!] Invalid command. /ordeltest help` without invoking the player handler.
- `ot world help` showed the localized empty-page message and page 1 of 1.

On Paper 1.21.4 and 26.4.1, a second run issued `minecraft:reload`. After the dispatcher rebuild, `ot help` still returned the command list. Both `ot give` and `ordeltest:ot give` returned Usage once.

Paper 1.21.4 loaded Adventure 4.20.0 and Paper 26.4.1 loaded 5.2.0. The Paper fixture used the native audience on both versions. Only the Spigot fixture carried its own isolated Adventure 5.2.0. The core test suite also runs against Adventure 4.20.0 on Java 21 and Adventure 5.2.0 on Java 25.

Capture one console log per server. Run `ot help`, `ot give`, `ot rl`, `ot heal`, `ot world help`, `ot give foo bar nope` and `stop` once in that order. Use `pwsh -File verification/verify-bukkit-log.ps1 -Path 'logs/*.log'` to check the responses and native registration. Bukkit fallback can still return correct console output when a reflected Minecraft class name is wrong.

## Fabric and Velocity

The Fabric 26.4.1 dedicated server used Java 25, Loader 0.20.1, Fabric API 0.170.1+26.4.1, the production Ordel JAR and the independently built smoke mod. The nested artifact scan found 21 distinct mod IDs and 1266 classes. The server printed `Ordel smoke OK`, one Usage message for `ordelsmoke play` and `Ordel smoke OK 5` for the complete invocation. After a server data reload, `ordelsmoke play 9` and `ordelsmoke help` succeeded.

Velocity 4.4.2-SNAPSHOT build 3 (e91d99da) ran the Shadow fixture on Java 25. The fixture registered, removed and reinstalled its native commands. The proxy produced the same three results for bare, incomplete and complete input, then shut down.

## Completion checks

On Spigot 4682 and Paper 94 for 26.4.1, a synthetic player received the filtered command packet. Replaying it with the client’s single pending request rule completed `/ot wo` locally. Both `/ot world time ` and `/ot give user diam` made one request and returned matching values. A player with only the help permission saw just `help` under `/ot `.

On Paper 94 for 26.4.1, the synchronous command event removed `_invalid` from the outgoing tree. A group with direct help showed two page numbers for a player with full access and one for a player with only help access. The decoded packet showed no argument hints at the end of an exact subcommand literal. Adding a space still requested the first argument's suggestions.

The Fabric fixture checks the command packet when the console runs `ordelsmoke`. An unprivileged synthetic player sees only `pick`. Completing `ordelsmoke pick ` makes one server request and inserts `5` after the space. On Velocity the fixture calls `offerSuggestions` after reinstallation and checks that `ordelsmoke play ` returns `5`. Check the proxy log for initialization errors even if execution succeeds.

## Scope

The Gradle suite covers native dispatch, hidden routes, permissions, optional arguments, switches, event structure, search, localization, fallback, reload consistency and host adapters. The [packaging checks](packaging.md) exercise staged Gradle metadata and POM consumers and inspect the distributions.

No authenticated game client participated. In-game tree display, clicks, hover display, live player locale changes, world changes and inventory delivery still need the [manual checks](test-plugin.md). The version matrix samples the listed builds. It does not cover every hotfix.
