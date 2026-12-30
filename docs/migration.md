# Migrating from 1.x

2.0 is a source and binary break. Remove Cloud modules and imports from the application. Recompile every consumer. Use the host's Brigadier classes. Ordel no longer accepts a Cloud manager or registers exception controllers, captions or external commands.

| 1.x | 2.0 |
| --- | --- |
| `Ordel.builder(manager).senderAdapter(adapter)` | `Ordel.builder(adapter)` |
| `command("root").register(...)` | `register("root", root -> ...)` |
| Builder callback and handler | `root.command("run").executes(context -> 1)` |
| Parser descriptors | Native `ArgumentType<T>` or a typed `OrdelArgument<T>` |
| Sender narrowing | `executes(Player.class, (player, context) -> ...)` |
| Cloud permissions | `OrdelPermission.named`, `OrdelPermission.any`, `OrdelPermission.all`, `OrdelPermission.ANYONE` |
| `HelpRenderer.HIDDEN` | `hidden()` on the declaration or an application `helpFilter` |
| Caption handlers and `correctSyntax` | `errors.syntax` with `[context:syntax]`, or `errors.invalid` with `[context:help]` |
| Execution coordinator | Host invocation thread and the caller's scheduler |

Update the defaults document to `config-version: 2`. Copy the new `help.empty` and `errors` entries from the [bundled YAML](../core/src/main/resources/io/github/toxicity188/ordel/lang.yml). Retire the old captions section. Existing custom translations stay on disk during reconciliation. No compatibility lookup for `correctSyntax` remains.

Register all roots before attaching the host. Close the old host registration before replacing roots. Call `reloadLanguage()` for translations alone. The [platform guide](platforms.md) describes the new dependency scope and lifecycle.

## Migrating an early 2.0 checkout

Recompile consumers after updating imports. All package names below are relative to `io.github.toxicity188.ordel`.

| Previous name | Current name |
| --- | --- |
| `Engine`, `CommandSpec` | `engine.OrdelEngine`, `engine.OrdelCommand` |
| `Argument`, `Permission` | `engine.OrdelArgument`, `engine.OrdelPermission` |
| `HelpRenderer`, `HelpPage`, `Usage.Kind` | `help.OrdelHelpRenderer`, `help.OrdelHelpPage`, `help.OrdelUsageToken` |
| `SenderAdapter` | `sender.OrdelSenderAdapter` |
| `CommandMessages`, `MessageType` | `message.OrdelMessages`, `message.OrdelMessageType` |
| `BukkitOrdel`, `FabricOrdel`, `VelocityOrdel` | `bukkit.OrdelBukkit`, `fabric.OrdelFabric`, `velocity.OrdelVelocity` |

Pass the adapter to `Ordel.builder(adapter)` once. Replace `exceptionHandlers` with `errorLogger`, `engine.find` with `engine.commandOrNull` and `engine.nodes` with `engine.rootNodes`. Use `isExecutable` for declaration state and `canExecute` for sender access. Store the result of each platform's `register` call as an `OrdelRegistration`. Close it on the registration thread before replacing it. Fabric applies the change on the next dispatcher rebuild.

## Choosing the server adapter

Spigot plugins keep `OrdelBukkit.builder(audiences)`. Paper plugins replace `ordel-bukkit` with `ordel-paper`, remove BukkitAudiences creation and shutdown, and use `OrdelPaper.builder()` and `OrdelPaper.register(plugin, ordel)` during enable. Remove Adventure Platform and private Adventure relocation from the Paper package. Both adapters use Bukkit CommandSender. See the [platform guide](platforms.md).

## Migrating argument keys

Replace string-based `OrdelBukkitArguments.location(context, name)`, `player(context, name)` and `entities(context, name)` with [typed declarations](registration.md#native-minecraft-arguments). Use `vec3(name)` for a position. Pass the key to `argument(key)` and read it with `key.get(context)`. Remove the old greedy string and player-name provider. Coordinates and selectors can now precede other arguments.

`OrdelArgument<T>` describes the value returned by `get`. Its parser has type `ArgumentType<?>`. Use `OrdelArgument.resolved` when the parsed value needs conversion. Java callers must handle or propagate `CommandSyntaxException`. The sender-specific `executes` overload now accepts `OrdelCommand.MappedHandler`. Recompile plugins and replace any stored `BiConsumer` with a compatible lambda.
