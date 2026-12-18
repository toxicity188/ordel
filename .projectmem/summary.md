# projectmem - ordel

_Last updated: 2026-12-18_

## Project purpose
Ordel adds hierarchical declarations, interactive help and localized Adventure messages to a caller-owned Cloud command manager. Cloud parses and executes every command.

## Recent issues
- [DONE] #0001 Paper first enable fails with NoSuchFileException when gaml stages lang.yml under an absent plugin data directory. [core/src/main/java/io/github/toxicity188/ordel/message/CommandMessages.java:125] (fixed)

## Decisions
- Follow itemel's release convention. Enable signing, Maven Central and GitHub Packages only with -Prelease=true for the four Ordel libraries. Use Yumi Licenser for all Java sources including fixtures. [buildSrc/src/main/kotlin/ordel.library.gradle.kts]

## Notes
- gotcha: Cloud Velocity 2.0.1 requires PluginContainer. Fabric 26.3 needs networking and lifecycle event API on the compilation classpath for ServerPlayer.
- Verified clean Gradle build, Javadoc, all four Maven descriptors, isolated Gradle/POM consumption and Loom consumer compilation. Paper 26.3-273 discovered OrdelTest; Fabric Loader 0.20.1 discovered ordel and ordel_smoke. Both servers stopped at the Minecraft EULA before command execution.
- IDEA root inspection covers imported Ordel modules. The independent verification Gradle builds require separate project import for IDEA analysis; both validate using Gradle. Platform API classpaths report transitive dependency advisories.
- Ordel release verification passed offline. The four libraries produced 12 licensed JARs and matching metadata. GPG verified 20 signatures using a disposable key. Gradle dry-run included both registries and excluded test-plugin. A clean build removed the test key and signatures. No remote... [.github/workflows/release.yml]

## Key files
- `core/src/main/java/io/github/toxicity188/ordel/message/CommandMessages.java`
- `lang.yml`
- `buildSrc/src/main/kotlin/ordel.library.gradle.kts`
- `.github/workflows/release.yml`

## Open questions
- None logged yet.
