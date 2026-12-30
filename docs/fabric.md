# Fabric server integration

Target Minecraft 26.4.1 only. Use Java 25, Fabric Loader 0.20.1 and Fabric API 0.170.1+26.4.1. Loom 1.20-SNAPSHOT builds the production artifact with `:fabric:jar`.

```java
var ordel = OrdelFabric.builder().build();
ordel.register("example", root -> root.permission(OrdelPermission.ANYONE)
    .required("amount", IntegerArgument.integer(1, 64))
    .executes(context -> IntegerArgument.getInteger(context, "amount")));
var registration = OrdelFabric.register(ordel);
```

Call this once from the mod initializer. The callback installs declarations on each new dispatcher, including data reloads. Closing the handle disconnects future rebuilds. Reload server data to discard the old command boxes. For registry-dependent arguments, use your own `CommandRegistrationCallback`, build the declarations using its build context and call `OrdelFabric.install(dispatcher, ordel)` inside that callback. Pick one installation path. Duplicate roots fail before mutation.

Use Minecraft's native `net.minecraft.commands.arguments` factories for registry types. The adapter maps Brigadier primitives to serializable wrappers. Minecraft 26.4.1 constructs separate ParseBox and SuggestionBox trees. Only compatible arguments can cross this boundary. The server executes against CommandSourceStack. The player suggestion bridge supplies a native source stack. Keep game mutations on the server thread.

Vanilla has permission levels. Each named permission uses COMMANDS_GAMEMASTER. Declare public commands with `OrdelPermission.ANYONE`. Named third-party permission nodes need an application-provided policy. Arbitrary sender predicates cannot be represented in the client's permission tree. Execution checks the actual source again. The Adventure bridge uses MinecraftServerAudiences and reads the current player language. Other sources use the default locale.

Install `ordel-fabric-2.0.0.jar` once alongside Fabric API or include that artifact once in a consumer. The runtime JAR includes engine, core, Adventure Platform Fabric 7.3.0, Lexel, gaml and MochaFloats. Minecraft provides Brigadier. Loader and Fabric API stay external. Maven metadata exposes types for compilation. Avoid packaging transitive copies alongside the nested distribution.

Build the [isolated fixture](../verification/fabric/src/main/java/io/github/toxicity188/ordel/fixture/SmokeMod.java) after staging the publications. Install both JARs and Fabric API on a dedicated server. Check `ordelsmoke`, `ordelsmoke play` and `ordelsmoke play 5`.
