# Fabric server integration

Ordel supports Minecraft 26.4 and its 26.4.x hotfixes (`~26.4`). Compile with Java 25, Fabric Loader 0.20.1 and Fabric API 0.169.3+26.4. Use the matching Fabric API build on each server. Loom 1.20-SNAPSHOT builds the production artifact with `:fabric:jar`.

```java
var ordel = OrdelFabric.builder().build();
ordel.register("example", root -> root.permission(OrdelPermission.ANYONE)
    .required("amount", IntegerArgument.integer(1, 64))
    .executes(context -> IntegerArgument.getInteger(context, "amount")));
var registration = OrdelFabric.register(ordel);
```

Call this once from the mod initializer. The callback installs declarations on each new dispatcher, including data reloads. Closing the handle disconnects future rebuilds. Reload server data to discard the old command boxes. For a third-party parser that needs a build context, use your own `CommandRegistrationCallback`, build the declarations using its build context and call `OrdelFabric.install(dispatcher, ordel)` inside that callback. Pick one installation path. Duplicate roots fail before mutation.

Use `OrdelFabricArguments.registry("biome", Registries.BIOME)` or `OrdelFabricArguments.entityType("type")`. Minecraft 26.4 resolves the key against the current parse context. Read the value with `key.get(context)` in the handler. See [positions and selectors](registration.md#native-minecraft-arguments). The adapter maps Brigadier primitives to serializable wrappers. Minecraft 26.4.1 constructs separate ParseBox and SuggestionBox trees. Only compatible arguments can cross this boundary. The server executes against CommandSourceStack. The player suggestion bridge supplies a native source stack. Keep game mutations on the server thread.

`OrdelFabric.builder()` checks `COMMANDS_GAMEMASTER` for named permissions. To use Fabric Permissions API v0, pair `OrdelFabric.builderWithPermissions()` with `OrdelFabric.registerWithPermissions(ordel)`. Ordel checks each node through the installed provider. When the mod is absent or the node is unset, Ordel uses the server's operator level. The live binding requires Fabric API's `fabric-permission-api-v1`. Declare public commands with `OrdelPermission.ANYONE`. For third-party permissions, pass a live check to `OrdelFabric.builder((source, key) -> ...)` and subscribe with `OrdelFabric.registerWithPermissions(ordel)`. This overload requires Fabric API's `fabric-permission-api-v1` module. It checks the source stack or player during parsing and completion. A missing source denies access. Arbitrary sender predicates cannot be represented in the client's permission tree. Execution checks the actual source again. The Adventure bridge uses MinecraftServerAudiences and reads the current player language. Other sources use the default locale.

On 26.4.1, a custom argument beside a restricted literal can cause the server to include that literal in its completion response, even when the client tree omits it. Put dynamic arguments under their own literal when sibling names must stay private. The server still checks permission on execution.

Install `ordel-fabric-2.0.1.jar` alongside Fabric API or bundle Ordel once with your mod. Ordel embeds only core and engine. Gradle exposes Adventure Platform Fabric 7.3.0, Lexel (core and gaml), gaml and MochaFloats (runtime, parser and lexer) through `api`. Supply these libraries at runtime. Loom does not bundle them automatically when you include Ordel. Minecraft provides Brigadier.

Build the [isolated fixture](../verification/fabric/src/main/java/io/github/toxicity188/ordel/fixture/SmokeMod.java) after staging the publications. Install both JARs, Fabric API and the external runtime libraries on a dedicated server. Check for `Native packet OK` before and after a data reload. Run `ordelsmoke`, `ordelsmoke play` and `ordelsmoke play 5`.
