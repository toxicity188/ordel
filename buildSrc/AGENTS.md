# Build conventions

Use the [wrapper](../gradle/wrapper/gradle-wrapper.properties) and keep dependency versions in the [catalog](../gradle/libs.versions.toml). Run Gradle with JDK 25 and make JDK 21 available for older hosts, the standalone consumer and the Adventure 4 suite.

- [ordel.java](src/main/kotlin/ordel.java.gradle.kts) configures Java, test dependencies, encoding and license headers. When Gradle runs online, have it check for new Spigot snapshots and Paper builds. Check both compiler requirements and emitted bytecode.
- [ordel.library](src/main/kotlin/ordel.library.gradle.kts) configures the six publications. Keep sources, Javadoc, licenses, Maven scopes and Gradle variants consistent. Apply this convention only to published modules.
- Keep host dependencies out of runtime archives. Inspect both POM and Gradle metadata after changing dependency scopes or exclusions.

Run the [packaging checks](../docs/packaging.md) after convention changes. Check both [CI](../.github/workflows/build.yml) and [release](../.github/workflows/release.yml) for toolchain requirements. Never use real signing keys or a remote publication to test a local build.
