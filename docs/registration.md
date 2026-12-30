# Registration

```java
var ordel = Ordel.builder(adapter).build();
ordel.register("tools", root -> {
    root.aliases("t").displayAs("t").autoHelp();
    root.group("world", world -> {
        world.aliases("w").autoHelp();
        world.command("time").permission(OrdelPermission.any(
            OrdelPermission.named("tools.manage"), OrdelPermission.named("custom.time")))
            .required("ticks", IntegerArgumentType.integer(0, 23999))
            .suggests((context, builder) -> builder.suggest(6000).buildFuture())
            .executes(context -> IntegerArgumentType.getInteger(context, "ticks"));
    });
});
```

The callback configures a single mutable declaration. A successful registration freezes it. Names use lowercase ASCII letters, digits, underscores and hyphens and must start with a letter or digit. Duplicate root names, sibling aliases, argument names and automatic help collisions fail before publication. A group can execute and have children. Literal children take Brigadier precedence over positional arguments.

The default permission is the dot-separated canonical path. A string override changes the descendant prefix. An expression affects its own handler. The parent handler's permission does not gate children. Use `requires` or `senderType` for an inherited restriction. A sender adapter denies named permissions by default. Choose `OrdelPermission.ANYONE` explicitly for a public handler. Help has a separate `.help` permission. `bareHelp()` installs the same handler at the group and conflicts with an existing handler.

Append required parameters before optional ones. Use `OrdelArgument.of("size", IntegerArgumentType.integer(1), Integer.class).optional(5)` or `.dynamic(context -> 5)`. Read the same key with `size.get(context)`. Dynamic defaults run on each omitted read. With `optional(name, type)`, use the native context to detect omission. Kotlin callers can use the same Java SAM callbacks.

Boolean flags are native literals. Declare `flag("quiet").flag("force", OrdelPermission.named("admin.force"))` and read `OrdelCommand.hasFlag(context, "force")`. Write them after positional values, once each in declaration order. Omit any optional suffix before the first switch. Greedy strings must be terminal. Native suggestion providers attach to the preceding argument. Make providers safe on the host's completion thread.

Use `ordel.engine().suggest(sender, "t world ")` for standalone completion. Install the native nodes for server execution. Registration is a lifecycle operation. Close host bindings before calling `engine.unregister("t")` and installing new declarations. Do not mutate registrations concurrently with dispatch.

In the example above, type `/t w time ` with a trailing space. A sender with either time permission gets `6000`. A sender with neither permission gets no tick values. Test the registered command as well as the engine. The client can cancel a pending request if a second argument at the same cursor also asks the server.

## Mapped handlers and optional inputs

Use `executesMapped(mapper, handler)` to wrap a sender after access checks. The handler receives the wrapper and the original Brigadier context. Apply `senderType` or `requires` before mapping. A resolver can throw `CommandSyntaxException` to request safe usage.

`OrdelArgument.present(context, name)` ignores same-named literals. `getOrNull(context, name, Integer.class)` returns null only for an omitted value. For a string argument, `enumValue(context, name, Mode.class)` matches constant names without regard to case. Attach `OrdelArgument.strings(context -> names)` to a quotable string for prefix filtering and escaping. See the [executable examples](../engine/src/test/java/io/github/toxicity188/ordel/engine/OrdelEngineTest.java).

## Native Minecraft arguments

Use `io.github.toxicity188.ordel.argument.OrdelBukkitArguments` on Paper or Spigot. Both expose the same position and selector factories. Use the [Fabric factories](fabric.md) for Minecraft result types.

```java
var where = OrdelBukkitArguments.vec3("position");
var targets = OrdelBukkitArguments.entities("targets");
ordel.register("inspect", root -> root.argument(where).argument(targets).executes(context -> {
    var location = where.get(context);
    var entities = targets.get(context);
    context.getSource().sendMessage(location + " " + entities.size());
    return entities.size();
}));
```

Run `/inspect ~ ~ ~ @e[type=minecraft:pig,limit=2]`. The permission is `inspect`. Minecraft resolves each argument against the command source at execution. An earlier position argument does not move the source for a later selector. Use `execute positioned` to move it.

| Factory | Bukkit result | Fabric result |
| --- | --- | --- |
| `vec3` | `Location` | `Vec3` |
| `blockPos` | `Location` with block coordinates | `BlockPos` |
| `player`, `players` | `Player`, `List<Player>` | `ServerPlayer`, `Collection<ServerPlayer>` |
| `entity`, `entities` | `Entity`, `List<Entity>` | `Entity`, `Collection<? extends Entity>` |
| `entityType` | `EntityType` | `EntityType<?>` |

`vec3` centers integral absolute X and Z. Both coordinate arguments support relative and local coordinates. A single selector rejects expressions that can match more than one target. Empty selections fail resolution. Bind these declarations through the host adapter. The standalone engine has no Minecraft execution source.

On Spigot and Paper 26.4.1, the player argument accepts a name or player selector. The client parser rejects a bare UUID for that argument. Use `entity` for UUID input and check the resolved type if you need a player.

Leave `suggests` unset for native completion. An explicit provider replaces completion for that argument only. Return its future directly. Use the supplied builder or `builder.createOffset(start)` to keep replacement ranges in the original input. Read preceding arguments with the same keys. Respect the host's threading rules when accessing game state.
