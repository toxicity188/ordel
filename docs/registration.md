# Registration

Create one engine per Cloud manager. Supply a SenderAdapter when using the generic builder. The platform factories supply native adapters. Declare commands during the manager's registration lifecycle on its owning thread.

```java
engine.command("tools").aliases("t").autoHelp().register(root -> {
    root.command("status").aliases("st").build(builder -> builder.handler(context ->
        engine.messages().info(context.sender(), "messages.ready")));
});
```

Supply `messages.ready` in the default document. Use `group(name).configure(...)` for nested declarations. A group can also supply its own handler. Each build callback returns a Cloud builder and may add arguments, flags, preprocessors, permissions, custom suggestions or senderType restrictions.

Use `helpAlias()` to enable the h alias, or `bareHelp()` to bind the group's own literal to help. Bare help conflicts with a group handler. Use `hidden()` to suppress an entire declaration from help. Hidden commands retain their normal Cloud execution permissions.

Permissions default to the dot-separated canonical path including the root. A string permission sets the prefix for generated descendant permissions. A Cloud Permission object overrides only the executable command and preserves the inherited prefix for descendants. Auto-help uses the group prefix plus `.help`. Alias conflicts within a declaration fail before registration. Cloud can reject an extension callback or registration after earlier siblings have registered. Registration has no rollback. Register once per manager lifecycle.

## Register a nested command

This example registers `/tools world time <ticks>` on Paper. Cloud parses the integer and narrows the sender before the handler runs. Register it with a coordinator that executes world mutations on the server thread.

```java
engine.command("tools").aliases("t").autoHelp().register(root ->
    root.group("world").aliases("w").autoHelp().configure(world ->
        world.command("time").argumentDescription("ticks", "arguments.ticks")
            .build(b -> b.senderType(Player.class)
                .required("ticks", IntegerParser.integerParser(0, 23999))
                .handler(c -> c.sender().getWorld().setTime(c.<Integer>get("ticks"))))));
```

Both `/tools world time 6000` and `/t w time 6000` require `tools.world.time`. The help route has its own permission, `tools.world.help`.
