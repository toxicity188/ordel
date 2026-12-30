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

On Spigot and Paper 1.21.4 and 26.4.1, a second run issued `minecraft:reload`. After the dispatcher rebuild, `ot help` still returned the command list. Both `ot give` and `ordeltest:ot give` returned Usage once. The biome and entity type lookups still returned plains and pig.

Paper 1.21.4 loaded Adventure 4.20.0 and Paper 26.4.1 loaded 5.2.0. The Paper fixture used the native audience on both versions. Only the Spigot fixture carried its own isolated Adventure 5.2.0. The core test suite also runs against Adventure 4.20.0 on Java 21 and Adventure 5.2.0 on Java 25.

Capture one console log per server. Run `ot help`, `ot give`, `ot rl`, `ot heal`, `ot world help`, `ot give foo bar nope` and `stop` once in that order. Use `pwsh -File verification/verify-bukkit-log.ps1 -Path 'logs/*.log'` to check the responses and native registration. For native checks, add the commands below before stopping and pass `-Native` to the verifier.

## Native argument checks

Run these in a disposable test world. Wait for the chunk to load before summoning the marker. Use a fresh test tag and remove only the test entities and tickets created by this run.

```text
oprobe at 1 2 3 7
oprobe at 1.25 -2.75 -3.5
minecraft:execute positioned 10 20 30 rotated 90 0 run oprobe at ^1 ^2 ^3
minecraft:execute positioned 10 20 30 run oprobe at ~2 ~ ~-5.5
minecraft:execute in minecraft:the_nether positioned 10 20 30 run oprobe block ~-0.1 ~ ~1.1
oprobe type minecraft:pig
oprobe type zombie
oprobe biome minecraft:plains
forceload add 1200 1200
summon minecraft:marker 1200 64 1200 {Tags:["ordel_native_probe"],UUID:[I;1234,5678,9012,3456]}
oprobe entity 000004d2-0000-162e-0000-233400000d80
minecraft:execute as @e[tag=ordel_native_probe,limit=1] run oprobe entity @s
oprobe entities @e[type=minecraft:marker,tag=ordel_native_probe,limit=1]
oprobe entity @e
oprobe player @a
minecraft:kill @e[tag=ordel_native_probe]
forceload remove 1200 1200
```

All 18 runs returned the centered position (1.5, 2, 3.5), preserved decimals and produced the Nether block (10, 20, 31). A separate comparison used `execute positioned 1205 64 1205 rotated 90 0` with `^1 ^2 ^3`. The Ordel position and the vanilla marker's `Pos` both read (1202.5, 66, 1206.5). The UUID and `@s` selected the marker. The filtered plural selector returned one entity. Single-target parsers rejected unrestricted `@e` and `@a`. No run used a fallback parser.

On Spigot and Paper 1.21.4 and 26.4.1 and Fabric 26.4.1, a further comparison used an armor stand with `execute as`, `at @s` and `anchored eyes`. Both `oprobe at ^ ^ ^1` and a vanilla marker summoned at those coordinates returned (1205.5, 67.7775000333786, 1206.5).

## Paper plugin mappings

On each of the five Paper 1.21.x builds above, [MappingProbe](../verification/MappingProbe.java) ran twice with the same classes. Paper loaded the `mojang` JAR directly and the `spigot` JAR from `.paper-remapped`. Both runs parsed eight arguments and resolved the two positions, pig and plains. The selector checks only parsed input. The probe exercises the Bukkit bindings in Paper's class loader. The regular Paper fixture uses Paper's public argument API.

1. Run `./gradlew :test-plugin:shadowJar`. In an empty directory, compile the probe with `javac -proc:none --release 21 -d .` and put the Spigot fixture's Shadow JAR, Spigot API and Brigadier on the classpath.
2. Extract `io/github/toxicity188/ordel/argument` and `io/github/toxicity188/ordel/engine` from the Shadow JAR. Create `plugin.yml` with name `MappingProbe`, main `probe.MappingProbe`, version `'1.0'` and api-version `'1.21.4'`.
3. Package `io`, `probe` and `plugin.yml` twice with `jar cfm`. Set `paperweight-mappings-namespace` to `spigot` in one manifest and `mojang` in the other.
4. Start Paper once per JAR with `--add-plugin` and default remapping. Check the path after `Probe jar`, eight `Parsed` lines and `Mapping checks passed`. Stop each server before starting the next.

Both hosts use Mojang mappings from 26.1 onward. Run the regular fixtures on those builds.

## Fabric and Velocity

The Fabric 26.4.1 dedicated server used Java 25, Loader 0.20.1, Fabric API 0.170.1+26.4.1, the production Ordel JAR and the independently built smoke mod. The nested artifact scan found 21 distinct mod IDs and 1269 classes. The server printed `Ordel smoke OK`, one Usage message for `ordelsmoke play` and `Ordel smoke OK 5` for the complete invocation. After a server data reload, `ordelsmoke play 9` and `ordelsmoke help` succeeded.

Velocity 4.4.2-SNAPSHOT build 3 (e91d99da) ran the Shadow fixture on Java 25. The fixture registered, removed and reinstalled its native commands. The proxy produced the same three results for bare, incomplete and complete input, then shut down.

## Completion checks

On Spigot 4682 and Paper 94 for 26.4.1, a separate test plugin decoded the packet for a synthetic player. It found Vec3Argument, BlockPosArgument, EntityArgument and ResourceArgument with no custom providers. The client suggested `type=` at offset 19 for `oprobe entities @e[ty`, `minecraft:pig` at 12 for `oprobe type minecraft:pi` and `minecraft:plains` at 13 for `oprobe biome minecraft:pla`. A custom request for `oprobe after ~ ~ ~ ` read the position and inserted `x0` at 19. The synthetic player resolved through `@s` for both player and entity arguments. The player parser accepted a name and rejected a bare UUID in the packet. The entity parser accepted the UUID.

The Fabric fixture checks the command packet when the console runs `ordelsmoke`. An unprivileged synthetic player sees only `pick`. Completing `ordelsmoke pick ` makes one server request and inserts `5` after the space. The native checks inspect all eight probe routes under both root labels and verify completion offsets before and after reload. On Velocity the fixture calls `offerSuggestions` after reinstallation and checks that `ordelsmoke play ` returns `5`. Check the proxy log for initialization errors even if execution succeeds.

## Scope

The Gradle suite covers native dispatch, hidden routes, permissions, optional arguments, switches, event structure, search, localization, fallback, reload consistency and host adapters. The [packaging checks](packaging.md) exercise staged Gradle metadata and POM consumers and inspect the distributions.

No authenticated game client participated. In-game tree display, clicks, hover display, live player locale changes and inventory delivery still need the [manual checks](test-plugin.md). The version matrix samples the listed builds. It does not cover every hotfix.
