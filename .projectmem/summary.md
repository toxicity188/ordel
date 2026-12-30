# projectmem - ordel

_Last updated: 2026-12-30_

## Project purpose
Ordel compiles command declarations into Mojang Brigadier nodes. The engine handles permissions, arguments, registration, dispatch and suggestions. Core supplies localized help, usage and message delivery through Adventure, gaml and Lexel.

## Recent issues
- [DONE] #0023 IntelliJ IDEA reports 빈 줄은 무시됩니다 before Javadoc snippets. [core/src/main/java/io/github/toxicity188/ordel/Ordel.java:27] (fixed)
- [DONE] #0022 Ordel.handleFailure can discard localized syntax components and show English Usage. [core/src/main/java/io/github/toxicity188/ordel/Ordel.java] (fixed)
- [DONE] #0021 IntelliJ inspections report a redundant type argument in NativeArguments and an unresolved reflective removeCommand lookup in BukkitBrigadierBridge. Check all project sources and resolve diagnostics without breaking host compatibility. (fixed)
- [DONE] #0020 NativeArguments assumes 1.21.x uses Spigot names. Paper can expose Mojang mappings on the same game version. Resolve actual native symbols during binding instead. [bukkit/src/main/java/io/github/toxicity188/ordel/argument/NativeArguments.java:29] (fixed)
- [DONE] #0019 Fabric standalone consumer compilation cannot access PacketContextProvider through player.getUUID() when only the permissions module is installed. (fixed)
- [DONE] #0018 Spigot 26.4.1 custom provider after Vec3 received ServerPlayerSuggestionContext. Vec3Argument.getVec3 requires CommandSourceStack. Reproduced via restored command packet. (fixed)
- [DONE] #0017 Verification harness rebuilt Paper fixture while two hosts read it, yielding class loading failures. Some Spigot runs also queued marker selectors before chunk load. (fixed)
- [DONE] #0016 Spigot 1.21.4 and 26.4.1 /execute run cannot find wrapper-only plugin commands. Direct Vec3 and registry parsing succeed. (fixed)
- [DONE] #0015 Trace native argument binding, lost execution context, suggestion serialization and _invalid interference across Spigot, Paper and Fabric. (fixed)
- [DONE] #0014 OrdelBukkitTest fails JUnit discovery with missing Brigadier ArgumentType and CommandContext. The Bukkit build references libs.spigot instead of the shared Paper classpath. (fixed)
- ...and 13 older fixed issues not shown (`pjm search`, or `get_issue(issue_id)` via MCP)

## Decisions
- Replace the application command manager with a platform-neutral Brigadier engine. Reuse native platform dispatchers and host Brigadier. Keep Lexel 1.1.0 on Adventure 5.2.0 and isolate Bukkit plugin Adventure from host versions.
- Publish five Ordel 2 libraries including ordel-engine. Retain release-only signing and both registries behind -Prelease=true. Keep all server and consumer fixtures out of publication. [buildSrc/src/main/kotlin/ordel.library.gradle.kts]
- Use Ordel-first names for public platform entry points and command types. Keep command declarations and engine in one package, move help presentation under help, and share the registration close contract and permission evaluation across adapters.
- Provide separate ordel-bukkit and ordel-paper libraries for Spigot and Paper. Keep BukkitAudiences and its relocated implementation in the Spigot fixture. Paper uses native CommandSender audiences and the Paper commands lifecycle.
- Compile against Paper 26.4.1.build.+ and Spigot 26.4.1-R0.1-SNAPSHOT. Revalidate dynamic and changing versions on online classpath resolution, target Java 21, and check earlier releases through the separate Spigot and Paper matrix. [gradle/libs.versions.toml]
- Breaking change: feat!: replace Cloud with a native Brigadier command engine for Ordel 2.0.0 [buildSrc/src/main/kotlin/ordel.java.gradle.kts]
- Keep parser type independent of OrdelArgument<T> output. Bind Bukkit factories per dispatcher and carry the original Brigadier context alongside CommandSender. Fabric 26.4 ResourceArgument takes a registry key and reads the host parse context.
- Breaking change: feat!: integrate native Minecraft arguments and preserve Brigadier suggestions [bukkit/src/main/java/io/github/toxicity188/ordel/argument/NativeArguments.java]
- Use BetterRender's numeric MinecraftVersion comparison in the Bukkit adapter. Parse Bukkit revision and Paper build suffixes, probe the runtime namespace through 1.21.11, and use Mojang mappings on later releases. [bukkit/src/main/java/io/github/toxicity188/ordel/argument/MinecraftVersion.java]
- Ordel 2.0.1 Fabric nests only core and engine. Consumers supply Adventure Platform Fabric, Lexel, gaml and MochaFloats exposed via api. [fabric/build.gradle.kts]
- Match gaml, lexel and viewel Renovate settings with config:recommended, ignoring org.jetbrains:annotations and GitHub Actions java-jdk updates. [renovate.json]

## Notes
- gotcha: Minecraft 26.4.1 uses separate ParseBox and SuggestionBox projections. Fabric requires SerializableArgument wrappers and native permission checks. Spigot uses BukkitCommandWrapper permission predicates. Paper forwards its Bukkit command map to the dispatcher. [bukkit/src/main/java/io/github/toxicity188/ordel/bukkit/NativeCommands.java]
- Ordel 2.0 verification passed 19 tests, clean build, Javadoc, publication metadata, Gradle and POM consumers and Fabric artifact scan. Verified 18 Spigot/Paper console sessions, Fabric 26.4.1 data reload and Velocity 4.4.2-SNAPSHOT commands. No authenticated game client tested. [docs/verification.md]
- Post-rename verification passed 20 tests, Javadoc, 5 distributions, 2 plugins, Gradle and POM consumers, Fabric 26.4.1 reload and Velocity 4.4.2-SNAPSHOT. IDEA root reported no Java diagnostics across 33 files. Four Gradle warnings remain for dynamic aliases, the repository API and the Spigot... [docs/verification.md]
- Separated Paper and Spigot. Passed 22 tests plus 15 Adventure 4 reruns, 18 host sessions and Paper minecraft:reload on 1.21.4 and 26.4.1. Checked 6 libraries, 3 plugin fixtures, GMM and POM exclusions, and major version 65 on both adapters. No authenticated client. [docs/verification.md]
- Root AGENTS.md now indexes scoped instructions. README DicePlugin built against staged 2.0.0 with a local Maven repository and run-paper. On Paper 26.4.1 the console returned a roll, two usage hints for two invalid inputs, and two help pages. Checked 98 local link and anchor references. [README.md]
- Published six Ordel 2.0.0 modules to Maven Local only. All 30 files matched the build. A standalone offline Gradle build resolved every JAR from mavenLocal(), ran the Java 21 consumer, and checked Paper and Fabric with both default and POM-only metadata.
- New feature: feat: extend command handling and platform support [buildSrc/src/main/kotlin/ordel.library.gradle.kts]
- Spigot/Paper 1.21.4 and 26.4.1 and Fabric 26.4.1 matched vanilla anchored eyes Y=67.7775000333786. On 26.4.1 the Bukkit hosts' decoded player argument rejects bare UUID, while entity accepts it. Verify native fixture logs with -Native. [docs/verification.md]
- gotcha: On Paper 1.21.x the reflection rewriter can map WorldData to LevelData even for a mojang manifest. Use getWorldData and its actual return type. The mapping probe must exercise ordel-bukkit, since ordel-paper uses the public API. [verification/MappingProbe.java]
- gotcha: Run verification/consumer stageArtifacts separately from run verifyFabric to avoid Gradle implicit dependency errors. Both metadata modes and the Fabric 26.4.1 fixture built offline for 2.0.1. Artifact scan found 3 mod IDs and 36 classes. [verification/consumer/build.gradle.kts]

## Key files
- `docs/verification.md`
- `buildSrc/src/main/kotlin/ordel.library.gradle.kts`
- `README.md`
- `bukkit/src/main/java/io/github/toxicity188/ordel/bukkit/BukkitBrigadierBridge.java`
- `AGENTS.md`
- `bukkit/AGENTS.md`
- `bukkit/src/test/java/io/github/toxicity188/ordel/argument/OrdelBukkitArgumentsTest.java`
- `core/src/main/java/io/github/toxicity188/ordel/help/OrdelHelpRenderer.java`
- `bukkit/src/main/java/io/github/toxicity188/ordel/bukkit/OrdelBukkit.java`
- `docs/platforms.md`
- `bukkit/src/main/java/io/github/toxicity188/ordel/argument/NativeArguments.java`
- `core/src/main/java/io/github/toxicity188/ordel/Ordel.java`
- `test-plugin/build.gradle.kts`
- `bukkit/src/main/java/io/github/toxicity188/ordel/bukkit/NativeCommands.java`
- `verify-bukkit-log.ps1`
- `paper/build.gradle.kts`
- `core/src/main/java/io/github/toxicity188/ordel/OrdelBuilder.java`
- `bukkit/src/shared/java/io/github/toxicity188/ordel/argument/OrdelBukkitArguments.java`
- `bukkit/src/test/java/io/github/toxicity188/ordel/bukkit/OrdelBukkitTest.java`
- `docs/fabric.md`

## Open questions
- None logged yet.
