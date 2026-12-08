# Platforms

Paper plugins may call `BukkitOrdel.create(plugin, ExecutionCoordinator.simpleCoordinator(), true)` during enable. The factory prefers native Brigadier and otherwise enables asynchronous completions if requested and supported. Use the main server thread for Bukkit mutations.

Velocity plugins may call `VelocityOrdel.create(container, proxy, coordinator)` during initialization. A player's effective locale selects translations. Console senders use the default.

All three platforms accept an existing native manager via builder(manager). For an application-defined sender type use Ordel.builder(existingManager).senderAdapter(adapter). The application owns the original mapper and manager. The engine introduces no scheduler. See the [Fabric lifecycle](fabric.md).

## Use a Paper plugin's data directory

```java
try (var defaults = Objects.requireNonNull(plugin.getResource("lang.yml"))) {
    var engine = BukkitOrdel.create(plugin, ExecutionCoordinator.simpleCoordinator(), true)
        .defaults(defaults)
        .language(plugin.getDataFolder().toPath().resolve("lang.yml"))
        .build();
    engine.command("tools").autoHelp().register(root ->
        root.command("ready").build(b -> b.handler(c ->
            engine.messages().info(c.sender(), "messages.ready"))));
}
```

Bundle a complete lang.yml containing messages.ready in the plugin. The stream can close immediately after configuration. The registered handler reads the live message service on every invocation.
