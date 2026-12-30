# Platform lifecycle

## Bukkit on Spigot

Compile the Bukkit adapter and its fixture against `org.spigotmc:spigot-api:26.4.1-R0.1-SNAPSHOT`. The server supplies Brigadier at runtime. Use Java 21 for Minecraft 1.21.x and Java 25 for 26.x. The integration uses Bukkit CommandSender, Player.getLocale, hasPermission and a plugin-owned BukkitAudiences instance. Console recipients use the default language.

```java
var audiences = BukkitAudiences.create(plugin);
var ordel = OrdelBukkit.builder(audiences).build();
ordel.register("hello", root -> root.permission(OrdelPermission.ANYONE).executes(context -> 1));
var registration = OrdelBukkit.register(plugin, ordel);
```

Run registration, removal and world mutations on the main thread. Keep the handle. Call `registration.close()` before `audiences.close()` on disable. Use [native arguments](registration.md#native-minecraft-arguments) for positions, selectors and entries in a registry.

Spigot builds its client tree from CraftBukkit's command map. Ordel installs vanilla wrappers for the same nodes used for dispatch. On 26.4.1, the separate command boxes require serializable argument wrappers, Bukkit permission checks and server-only suggestions. The bridge resolves accessors at registration and converts only the source on the invocation path. After mutation, the server synchronizes player commands. Refresh a player's commands after changing permissions with `player.updateCommands()` on the server thread.

Registration fails with the underlying cause if CraftBukkit cannot bind a native command. Ordel also installs its roots in the vanilla dispatcher used by `execute run`. Closing removes only the nodes this registration owns. Install again if the host replaces the dispatcher. A language reload only swaps translations.

Use the [Spigot fixture](../test-plugin/build.gradle.kts) as a packaging example. It relocates its private Adventure implementation and Bukkit platform. Never expose relocated components to other plugins.

For a Spigot biome, use `OrdelBukkitArguments.registry("biome", NamespacedKey.minecraft("worldgen/biome"), () -> Registry.BIOME)`. Supply the Bukkit registry that matches the Minecraft registry ID. On 1.21.x through 26.3 the adapter builds the parser with the server's registry access and enabled features. On 26.4.1 Minecraft supplies the lookup while parsing. See the [Spigot fixture](../test-plugin/src/main/java/io/github/toxicity188/ordel/example/OrdelTest.java).

Through Minecraft 1.21.11, Paper can remap a plugin according to its `paperweight-mappings-namespace` manifest attribute. The Bukkit adapter checks which command classes the plugin can load before it binds native arguments. From 26.1 onward, both Spigot and Paper use Mojang mappings. See the [mapping checks](verification.md#paper-plugin-mappings).

## Paper

Depend on `io.github.toxicity188.ordel:ordel-paper:2.0.1` and declare the server's `io.papermc.paper:paper-api` as a compile-only dependency. Keep Adventure, MiniMessage, Brigadier and Netty on the host. The [Paper fixture](../verification/paper/build.gradle.kts) needs no BukkitAudiences, relocation or reflection.

```java
var ordel = OrdelPaper.builder().build();
ordel.register("hello", root -> root.permission(OrdelPermission.ANYONE).executes(context -> 1));
var registration = OrdelPaper.register(plugin, ordel);
```

Subscribe during plugin enable on the main thread. Paper installs the nodes during `LifecycleEvents.COMMANDS` and rebuilds them on dispatcher reload. Conflicts surface during that event. The adapter uses `CommandSourceStack.getSender()` for access checks, suggestions and execution. Handlers receive Bukkit CommandSender. Paper supplies the audience and the current player locale. Close the registration during disable. The plugin owns no audience resources.

On the synchronous pass of Paper's `AsyncPlayerSendCommandsEvent`, Ordel filters hidden commands and lists [direct help pages](help.md#custom-pages) as numeric literals. The server keeps the original commands for execution and error handling. Refresh the player's command tree after a permission change with `player.updateCommands()` on the server thread.

Paper creates argument types on each commands event. It resolves positions and selectors with the original Paper stack. A handler still sees a Bukkit sender. Use `OrdelBukkitArguments.registry("biome", RegistryKey.BIOME, Biome.class)` for a biome. See the [Paper fixture](../verification/paper/src/main/java/io/github/toxicity188/ordel/example/OrdelTest.java).

Both adapters use JDK 25 to compile Java 21 bytecode. Each module declares its host API with `compileOnly`. The catalog tracks Spigot `26.4.1-R0.1-SNAPSHOT` and Paper `26.4.1.build.+`. Consumers declare their own host API. Offline builds can only use local metadata. The [server matrix](verification.md) checks earlier releases. Keep the descriptor API version at the oldest supported server.

## Velocity

Velocity 4.4.2-SNAPSHOT requires Java 25. The proxy supplies Brigadier and Adventure 5.2.0. Each literal is registered as a native BrigadierCommand with plugin metadata. Register during ProxyInitializeEvent. Keep the returned handle and close it on ProxyShutdownEvent or before replacing commands.

```java
var ordel = OrdelVelocity.builder().build();
ordel.register("proxytest", root -> root.permission(OrdelPermission.ANYONE).executes(context -> 1));
var installation = OrdelVelocity.register(plugin, proxy.getCommandManager(), ordel);
```

Velocity rebuilds plugin commands when it registers them. Ordel keeps an exact literal ahead of sibling arguments so a trailing space after a subcommand starts completion for its first argument.

The proxy owns execution and completion threads. Use thread-safe handlers and the proxy scheduler for asynchronous work. CommandSource supplies the audience and permissions. A player supplies the effective locale when available. See the [runnable fixture](../verification/velocity/src/main/java/io/github/toxicity188/ordel/fixture/SmokePlugin.java).
