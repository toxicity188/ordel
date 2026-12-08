# projectmem - ordel

_Last updated: 2026-12-08_

## Project purpose
Ordel adds hierarchical declarations, interactive help and localized Adventure messages to a caller-owned Cloud command manager. Cloud parses and executes every command.

## Recent issues
- [DONE] #0001 Paper first enable fails with NoSuchFileException when gaml stages lang.yml under an absent plugin data directory. [core/src/main/java/io/github/toxicity188/ordel/message/CommandMessages.java:125] (fixed)

## Decisions
- No decisions logged yet.

## Notes
- gotcha: Cloud Velocity 2.0.1 requires PluginContainer. Fabric 26.3 needs networking and lifecycle event API on the compilation classpath for ServerPlayer.
- Verified clean Gradle build, Javadoc, all four Maven descriptors, isolated Gradle/POM consumption and Loom consumer compilation. Paper 26.3-273 discovered OrdelTest; Fabric Loader 0.20.1 discovered ordel and ordel_smoke. Both servers stopped at the Minecraft EULA before command execution.
- IDEA root inspection covers imported Ordel modules. The independent verification Gradle builds require separate project import for IDEA analysis; both validate using Gradle. Platform API classpaths report transitive dependency advisories.

## Key files
- `2.0.1`
- `26.3`
- `0.20.1`
- `lang.yml`

## Open questions
- None logged yet.
