# projectmem - ordel

_Last updated: 2026-12-30_

## Project purpose
Ordel compiles command declarations into Mojang Brigadier nodes. The engine handles permissions, arguments, registration, dispatch and suggestions. Core supplies localized help, usage and message delivery through Adventure, gaml and Lexel.

## Recent issues
- [DONE] #0014 OrdelBukkitTest fails JUnit discovery with missing Brigadier ArgumentType and CommandContext. The Bukkit build references libs.spigot instead of the shared Paper classpath. (fixed)
- [DONE] #0013 Move Fabric Permissions API support into Ordel and keep host APIs off adapter consumer classpaths. (fixed)
- [DONE] #0012 Native Paper 1.21.4 Adventure 4.20 reports NoSuchMethodError TextComponent.Builder.build() returning Component while rendering usage compiled with Adventure 5. (fixed)
- [DONE] #0011 run-paper auto-detected the Spigot fixture from its own project and also remapped the Paper artifact passed via pluginJars. [test-plugin/build.gradle.kts] (fixed)
- [DONE] #0010 Paper 26.4.1.build.94-beta declares JVM 25. Gradle rejected it on the Java 21 target compile classpath. [paper/build.gradle.kts] (fixed)
- [DONE] #0009 Spigot 26.4.1 console smoke passed through fallback because the renamed numeric NMS class suffix became IntegerOrdelArgument. [bukkit/src/main/java/io/github/toxicity188/ordel/bukkit/BukkitBrigadierBridge.java] (fixed)
- [DONE] #0008 IDEA reports older commons-codec and Guava through the license plugin and Spigot test classpath. Check resolved versions separately from host dependencies. (fixed)
- [DONE] #0007 IDEA inspection found nullable help path and generated action, unchecked Fabric root lookup and subscription nullability, and warnings in Bukkit reflection, sender adapters and tests. [core/src/main/java/io/github/toxicity188/ordel/HelpRenderer.java] (fixed)
- [DONE] #0006 Velocity compileClasspath resolved both Mojang and Velocity Brigadier via engine compileOnlyApi and velocity-api. Runtime JARs did not bundle either copy. [velocity/build.gradle.kts] (fixed)
- [DONE] #0005 A native requires rejection can occur before Ordel's syntax handler. Console input ot heal produced host feedback that echoed raw input. [bukkit/src/main/java/io/github/toxicity188/ordel/bukkit/BukkitOrdel.java] (fixed)
- ...and 4 older fixed issues not shown (`pjm search`, or `get_issue(issue_id)` via MCP)

## Decisions
- Replace the application command manager with a platform-neutral Brigadier engine. Reuse native platform dispatchers and host Brigadier. Keep Lexel 1.1.0 on Adventure 5.2.0 and isolate Bukkit plugin Adventure from host versions.
- Publish five Ordel 2 libraries including ordel-engine. Retain release-only signing and both registries behind -Prelease=true. Keep all server and consumer fixtures out of publication. [buildSrc/src/main/kotlin/ordel.library.gradle.kts]
- Use Ordel-first names for public platform entry points and command types. Keep command declarations and engine in one package, move help presentation under help, and share the registration close contract and permission evaluation across adapters.
- Provide separate ordel-bukkit and ordel-paper libraries for Spigot and Paper. Keep BukkitAudiences and its relocated implementation in the Spigot fixture. Paper uses native CommandSender audiences and the Paper commands lifecycle.
- Compile against Paper 26.4.1.build.+ and Spigot 26.4.1-R0.1-SNAPSHOT. Revalidate dynamic and changing versions on online classpath resolution, target Java 21, and check earlier releases through the separate Spigot and Paper matrix. [gradle/libs.versions.toml]
- Breaking change: feat!: replace Cloud with a native Brigadier command engine for Ordel 2.0.0 [buildSrc/src/main/kotlin/ordel.java.gradle.kts]

## Notes
- gotcha: Cloud Velocity 2.0.1 requires PluginContainer. Fabric 26.3 needs networking and lifecycle event API on the compilation classpath for ServerPlayer.
- Verified clean Gradle build, Javadoc, all four Maven descriptors, isolated Gradle/POM consumption and Loom consumer compilation. Paper 26.3-273 discovered OrdelTest; Fabric Loader 0.20.1 discovered ordel and ordel_smoke. Both servers stopped at the Minecraft EULA before command execution.
- IDEA root inspection covers imported Ordel modules. The independent verification Gradle builds require separate project import for IDEA analysis; both validate using Gradle. Platform API classpaths report transitive dependency advisories.
- Ordel release verification passed offline. The four libraries produced 12 licensed JARs and matching metadata. GPG verified 20 signatures using a disposable key. Gradle dry-run included both registries and excluded test-plugin. A clean build removed the test key and signatures. No remote... [.github/workflows/release.yml]
- gotcha: Minecraft 26.4.1 uses separate ParseBox and SuggestionBox projections. Fabric requires SerializableArgument wrappers and native permission checks. Spigot uses BukkitCommandWrapper permission predicates. Paper forwards its Bukkit command map to the dispatcher. [bukkit/src/main/java/io/github/toxicity188/ordel/bukkit/NativeCommands.java]
- Ordel 2.0 verification passed 19 tests, clean build, Javadoc, publication metadata, Gradle and POM consumers and Fabric artifact scan. Verified 18 Spigot/Paper console sessions, Fabric 26.4.1 data reload and Velocity 4.4.2-SNAPSHOT commands. No authenticated game client tested. [docs/verification.md]
- Post-rename verification passed 20 tests, Javadoc, 5 distributions, 2 plugins, Gradle and POM consumers, Fabric 26.4.1 reload and Velocity 4.4.2-SNAPSHOT. IDEA root reported no Java diagnostics across 33 files. Four Gradle warnings remain for dynamic aliases, the repository API and the Spigot... [docs/verification.md]
- Separated Paper and Spigot. Passed 22 tests plus 15 Adventure 4 reruns, 18 host sessions and Paper minecraft:reload on 1.21.4 and 26.4.1. Checked 6 libraries, 3 plugin fixtures, GMM and POM exclusions, and major version 65 on both adapters. No authenticated client. [docs/verification.md]
- Root AGENTS.md now indexes scoped instructions. README DicePlugin built against staged 2.0.0 with a local Maven repository and run-paper. On Paper 26.4.1 the console returned a roll, two usage hints for two invalid inputs, and two help pages. Checked 98 local link and anchor references. [README.md]
- Published six Ordel 2.0.0 modules to Maven Local only. All 30 files matched the build. A standalone offline Gradle build resolved every JAR from mavenLocal(), ran the Java 21 consumer, and checked Paper and Fabric with both default and POM-only metadata.

## Key files
- `buildSrc/src/main/kotlin/ordel.library.gradle.kts`
- `docs/verification.md`
- `test-plugin/build.gradle.kts`
- `bukkit/src/main/java/io/github/toxicity188/ordel/bukkit/NativeCommands.java`
- `verify-bukkit-log.ps1`
- `AGENTS.md`
- `README.md`
- `lang.yml`
- `core/src/main/java/io/github/toxicity188/ordel/message/CommandMessages.java`
- `.github/workflows/release.yml`
- `core/src/main/java/io/github/toxicity188/ordel/CloudErrors.java`
- `plugin.yml`
- `bukkit/src/main/java/io/github/toxicity188/ordel/bukkit/BukkitOrdel.java`
- `velocity/build.gradle.kts`
- `core/src/main/java/io/github/toxicity188/ordel/HelpRenderer.java`
- `bukkit/src/main/java/io/github/toxicity188/ordel/bukkit/BukkitBrigadierBridge.java`
- `paper/build.gradle.kts`
- `gradle/libs.versions.toml`
- `buildSrc/build.gradle.kts`
- `buildSrc/AGENTS.md`

## Open questions
- None logged yet.
