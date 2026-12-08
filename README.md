# Ordel

Ordel adds hierarchical declarations, interactive help and localized Adventure messages to a caller-owned Cloud command manager. Cloud parses and executes every command.

| Artifact | Java | Runtime |
| --- | --- | --- |
| ordel-core | 21 | Cloud 2.1.0, Lexel 1.0.0 and Adventure 5.2.0 |
| ordel-bukkit | 25 | Paper 26.3 |
| ordel-velocity | 21 | Velocity 3.5.0 API snapshot |
| ordel-fabric | 25 | Minecraft 26.3 and Fabric |

Build with JDK 25 and `./gradlew clean test check build javadoc`. Gradle coordinates use group `io.github.toxicity188.ordel` and version `1.0.0`. Add Maven Central and the RedLance repository at `https://repo.redlance.org/public` for the MochaFloats runtime.

See the [API guides](docs/README.md) and [runnable Paper example](docs/test-plugin.md).
