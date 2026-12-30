# Standalone consumer

This Java 21 build reads a local Maven repository under its own build directory. Generate the JARs and publication metadata first, then run these commands from the Ordel root.

```sh
./gradlew -p verification/consumer stageArtifacts
./gradlew -p verification/consumer run verifyFabric
./gradlew -p verification/consumer -PpomOnly run verifyFabric
```

Keep the consumer version aligned with [gradle.properties](../../gradle.properties). The two runs check Gradle metadata and the POM independently. Both must execute the core example, inspect Paper's runtime exclusions and resolve the Fabric artifact. Do not replace artifact coordinates with project dependencies.
