# Fabric

The library and smoke mod each generate their descriptor with the Resource Factory Fabric convention plugin. Edit the corresponding Gradle script's `fabricModJson` block to change metadata. Loom adds the nested JAR entries when it assembles the production archive.

Build with JDK 25 and `./gradlew :fabric:jar`. The production artifact for unobfuscated Minecraft 26.3 is `fabric/build/libs/ordel-fabric-1.0.0.jar`. Install this library mod once alongside compatible Fabric Loader and Fabric API. Ordel supplies no entrypoint or automatic commands. A consuming mod creates its manager once during server mod initialization using FabricOrdel.create(coordinator). Cloud Fabric connects it to Fabric registration events. For a manager the application already owns, use FabricOrdel.builder(manager).

The outer mod includes Ordel core, Cloud Fabric, Cloud Minecraft Extras, Adventure Platform Fabric, gaml, Lexel core and gaml, and MochaFloats runtime, parser and lexer. Cloud Fabric supplies Cloud core, services, Brigadier, modded common and GeAnTyRef in its own nested JARs. Adventure Platform Fabric supplies Adventure API and MiniMessage. Minecraft provides Netty. Host requirements are declared in fabric.mod.json.

Maven dependencies describe the Java API for compile-time consumers. A Fabric installation loads nested JARs through Loader. Avoid installing a second copy of the same library mod as well as embedding it.

After staging the consumer repository described in packaging.md, run `./gradlew -p verification/fabric build`. Install the resulting ordel-fabric-smoke JAR alongside the production library and Fabric API in a separate 26.3 server. After accepting the Minecraft EULA yourself and starting the server, execute `ordelsmoke` from the console. The expected message contains “Ordel smoke OK”.

## Register during mod initialization

```java
var engine = FabricOrdel.create(ExecutionCoordinator.simpleCoordinator()).build();
engine.command("ordelsmoke").register(root -> root.permission(Permission.empty())
    .build(b -> b.handler(c -> engine.messages().send("help.header", c.sender(),
        Context.builder().put("name", "Ordel smoke OK").build()))));
```

Call this once from the consuming mod's initializer and handle IOException there. Running `ordelsmoke` in the dedicated server console should display `Ordel smoke OK`. The [smoke mod](../verification/fabric/src/main/java/io/github/toxicity188/ordel/fixture/SmokeMod.java) contains the complete initializer.
