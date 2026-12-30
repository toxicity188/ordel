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
