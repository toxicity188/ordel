# Packaging

The six library modules apply the buildSrc library convention and Vanniktech Maven Publish. Coordinates are `io.github.toxicity188.ordel:ordel-MODULE:2.0.1`. Each library builds binary, sources and Javadoc archives. Engine, core, Bukkit and Paper target Java 21. Velocity and Fabric target Java 25. The integration fixtures have no publications.

The host provides the platform API and Brigadier. Declare the host API with `compileOnly` in the consuming project. The Bukkit adapter compiles against Spigot API and the Paper adapter compiles against Paper API. Published metadata excludes Spigot, Paper and Velocity APIs. A standalone consumer must supply Brigadier explicitly from `https://libraries.minecraft.net/`. The consumer fixture uses 1.3.10. Fabric embeds only Ordel core and engine. Consumers must supply the [external runtime libraries](fabric.md). The Bukkit fixture relocates its private Adventure 5 classes. Paper and Velocity use host Adventure. Paper also uses host Netty and Brigadier.

After generating the archives and metadata, run the following independent consumer checks from the repository root.

```sh
./gradlew clean test check build javadoc generatePomFileForMavenPublication generateMetadataFileForMavenPublication
pwsh -File verification/verify-distributions.ps1
pwsh -File fabric/verify-artifact.ps1
./gradlew -p verification/consumer stageArtifacts
./gradlew -p verification/consumer run verifyFabric
./gradlew -p verification/consumer -PpomOnly run verifyFabric
./gradlew -p verification/fabric build
```

The fixture assembles a local repository from generated files, executes a command using the core artifact and checks the Paper runtime exclusions and resolves the Fabric artifact. These checks do not require a publication task.

## Build and inspect one distribution

```sh
./gradlew :fabric:jar :fabric:generatePomFileForMavenPublication :fabric:generateMetadataFileForMavenPublication
jar tf fabric/build/libs/ordel-fabric-2.0.1.jar
```

Look for one root fabric.mod.json and the embedded libraries under META-INF/jars. Compare the generated Maven descriptors under fabric/build/publications/maven with the dependencies needed by your consumer. Use the independent consumer tasks above to verify resolution.

## License

Each library includes the [MIT license](../LICENSE.md) in `META-INF/LICENSE.md` in its binary, sources and Javadoc JARs.
Run `./gradlew applyLicenses` to apply [the header](../LICENSE_HEADER) to Java sources, tests and verification fixtures.
`./gradlew check` verifies the headers without changing files.

## Release

The [release workflow](../.github/workflows/release.yml) runs when a stable GitHub release is published.
The tag must exactly match `project_version` in `gradle.properties`, for example `2.0.1` without a `v` prefix.
After a successful build, the workflow signs and publishes `ordel-engine`, `ordel-core`, `ordel-bukkit`, `ordel-paper`, `ordel-velocity` and `ordel-fabric`.
GitHub Packages runs even if Maven Central fails, so check both registries before retrying a release.

Configure these GitHub Actions secrets before releasing.

- `MAVEN_CENTRAL_USERNAME` and `MAVEN_CENTRAL_PASSWORD` hold the Central Portal user token credentials.
- `SIGNING_KEY` holds the ASCII-armored private PGP key. `SIGNING_PASSWORD` holds its passphrase.

GitHub Actions supplies `GITHUB_ACTOR` and `GITHUB_TOKEN` for the repository at `https://maven.pkg.github.com/toxicity188/ordel`.
Only `-Prelease=true` enables signing and remote repositories. Inspect the task graph without uploading anything with this command.

```sh
./gradlew --no-configuration-cache -Prelease=true --dry-run publishAndReleaseToMavenCentral publishAllPublicationsToGitHubPackagesRepository
```
