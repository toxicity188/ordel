# Ordel guides

Start with a Cloud manager and a sender adapter, or obtain a native builder from a platform factory. The following example uses the bundled language definitions and an in-memory engine. Call it during command registration in a method that handles IOException.

```java
var engine = Ordel.builder(manager).senderAdapter(adapter).build();
engine.command("tools").autoHelp().register(root ->
    root.command("ping").build(b -> b.handler(c ->
        adapter.audience(c.sender()).sendMessage(Component.text("pong")))));
```

Grant `tools.ping` and run `/tools ping` to receive `pong`. Grant `tools.help` to open `/tools help`; the ping row appears only when the same sender can use it. Continue with the language guide to replace the literal response with a translated message.

- [Registration](registration.md)
- [Interactive help](help.md)
- [Language and headers](language.md)
- [Cloud errors](captions.md)
- [Platform lifecycle](platforms.md)
- [Fabric distribution](fabric.md)
- [Artifact packaging](packaging.md)
- [Paper integration fixture](test-plugin.md)
