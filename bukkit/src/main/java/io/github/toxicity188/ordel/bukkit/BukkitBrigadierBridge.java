/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.bukkit;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.*;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.*;
import io.github.toxicity188.ordel.argument.BukkitArgumentBindings;
import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.*;
import java.util.*;
import java.util.function.Predicate;

/** CraftBukkit binds vanilla wrappers to the dispatcher used for both execution and client synchronization. */
final class BukkitBrigadierBridge {
    private final BukkitArgumentBindings bindings = new BukkitArgumentBindings();
    private final Server server;
    private final Method sender;
    private final @Nullable Constructor<?> permission;
    private final @Nullable Method suggestionSender;
    private final @Nullable SuggestionSource suggestionSource;
    private final @Nullable Class<?> suggestion;
    private final @Nullable Method toBrigadier;
    private final Map<CommandNode<CommandSender>, CommandNode<Object>> converted = new IdentityHashMap<>();

    private BukkitBrigadierBridge(Server server, Class<?> wrapper, boolean split) throws ReflectiveOperationException {
        this.server = server;
        sender = resolveSender(wrapper.getMethod("getListener", CommandSender.class).getReturnType());
        if (split) {
            permission = Class.forName(server.getClass().getPackageName() + ".command.BukkitCommandWrapper")
                .getConstructor(server.getClass(), Command.class);
            suggestionSender = resolveSender(Class.forName("net.minecraft.commands.suggestions.SuggestionContext"));
            suggestionSource = new SuggestionSource(server, sender.getDeclaringClass(), suggestionSender.getDeclaringClass());
            suggestion = Class.forName("net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion");
            toBrigadier = suggestion.getMethod("toBrigadier");
        } else {
            permission = null;
            suggestionSender = null;
            suggestionSource = null;
            suggestion = null;
            toBrigadier = null;
        }
    }

    private static Method resolveSender(Class<?> sourceType) throws NoSuchMethodException {
        var method = sourceType.getMethod("getBukkitSender");
        if (!CommandSender.class.isAssignableFrom(method.getReturnType())) {
            throw new NoSuchMethodException("Expected a Bukkit CommandSender from " + method);
        }
        return method;
    }

    // Only the 26.4 suggestion projection lacks an execution stack. Generic requests retain
    // their stack, while player requests expose the player and the request's permission set.
    private static final class SuggestionSource {
        private final Field stack;
        private final Method entity;
        private final Method createStack;
        private final Method permissions;
        private final Method withPermission;

        SuggestionSource(Server server, Class<?> source, Class<?> request) throws ReflectiveOperationException {
            stack = Class.forName(server.getClass().getPackageName() + ".command.GenericSuggestionContext")
                .getDeclaredField("sender");
            stack.setAccessible(true);
            entity = request.getMethod("entity");
            createStack = Class.forName("net.minecraft.server.level.ServerPlayer").getMethod("createCommandSourceStack");
            permissions = request.getMethod("permissions");
            withPermission = source.getMethod("withPermission", permissions.getReturnType());
        }

        CommandContext<Object> adapt(CommandContext<Object> context) throws ReflectiveOperationException {
            var request = context.getSource();
            if (stack.getDeclaringClass().isInstance(request)) return context.copyFor(stack.get(request));
            var player = entity.invoke(request);
            var source = createStack.invoke(player);
            return context.copyFor(withPermission.invoke(source, permissions.invoke(request)));
        }
    }

    record Installation(Map<String, Command> wrappers, Object commands, boolean split) {}

    // /execute run redirects into the original vanilla dispatcher, even after syncCommands().
    static AutoCloseable attach(Server server, Installation installation, Map<String, Command> owned)
        throws ReflectiveOperationException {
        var handle = server.getClass().getMethod("getServer").invoke(server);
        var vanilla = handle.getClass().getField("vanillaCommandDispatcher").get(handle);
        var commands = installation.commands();
        var type = vanilla.getClass();
        var roots = new IdentityHashMap<CommandNode<Object>, CommandNode<Object>>();
        if (installation.split()) {
            var full = type.getField("dispatcher");
            roots.put(dispatcher(full.get(vanilla)).getRoot(), dispatcher(full.get(commands)).getRoot());
            var projection = Class.forName("net.minecraft.commands.CommandBox").getDeclaredField("dispatcher");
            projection.setAccessible(true);
            for (var method : List.of("parseBox", "suggestionBox")) {
                var box = type.getMethod(method);
                roots.put(dispatcher(projection.get(box.invoke(vanilla))).getRoot(),
                    dispatcher(projection.get(box.invoke(commands))).getRoot());
            }
        } else {
            var accessor = dispatcherAccessor(type);
            roots.put(dispatcher(accessor.invoke(vanilla)).getRoot(), dispatcher(accessor.invoke(commands)).getRoot());
        }
        // Spigot patches this method into the server's copy of Brigadier.
        @SuppressWarnings("JavaReflectionMemberAccess")
        var remove = CommandNode.class.getMethod("removeCommand", String.class);
        var installed = new IdentityHashMap<CommandNode<Object>, List<CommandNode<Object>>>();
        for (var entry : roots.entrySet()) {
            var root = entry.getKey();
            var nodes = new ArrayList<CommandNode<Object>>();
            for (var command : owned.entrySet()) {
                var label = command.getKey();
                if (root.getChild(label) != null) throw new IllegalArgumentException("Vanilla command conflict: " + label);
                var node = entry.getValue().getChild(command.getValue().getName());
                if (label.equals(node.getName())) {
                    nodes.add(node);
                } else {
                    var alias = new LiteralCommandNode<>(label, node.getCommand(), node.getRequirement(), null, null, false);
                    node.getChildren().forEach(alias::addChild);
                    nodes.add(alias);
                }
            }
            installed.put(root, nodes);
        }
        installed.forEach((root, nodes) -> nodes.forEach(root::addChild));
        return () -> {
            for (var entry : installed.entrySet()) {
                var root = entry.getKey();
                for (var node : entry.getValue()) {
                    if (root.getChild(node.getName()) == node) remove.invoke(root, node.getName());
                }
            }
        };
    }

    private static Method dispatcherAccessor(Class<?> type) throws NoSuchMethodException {
        return Arrays.stream(type.getMethods()).filter(method -> method.getParameterCount() == 0
            && method.getReturnType() == CommandDispatcher.class).findFirst()
            .orElseThrow(() -> new NoSuchMethodException(type + " Brigadier dispatcher"));
    }

    static Installation create(Server server, List<LiteralCommandNode<CommandSender>> nodes)
        throws ReflectiveOperationException {
        var wrapper = Class.forName(server.getClass().getPackageName() + ".command.VanillaCommandWrapper");
        var constructor = Arrays.stream(wrapper.getConstructors())
            .filter(c -> c.getParameterCount() == 2 && c.getParameterTypes()[c.getParameterCount() - 1] == CommandNode.class)
            .findFirst().orElseThrow(() -> new NoSuchMethodException(wrapper.getName()));
        var type = constructor.getParameterTypes()[0];
        boolean split = Arrays.stream(type.getMethods()).anyMatch(m -> m.getName().equals("parseBox"));
        var bridge = new BukkitBrigadierBridge(server, wrapper, split);
        var dispatcher = new CommandDispatcher<>();
        Object commands = null;
        if (!split) {
            commands = type.getConstructor().newInstance();
            var accessor = dispatcherAccessor(type);
            dispatcher = dispatcher(accessor.invoke(commands));
        }
        for (var node : nodes) dispatcher.getRoot().addChild(bridge.toNativeNode(node));
        bridge.converted.clear();
        if (split) commands = type.getConstructor(CommandDispatcher.class).newInstance(dispatcher);
        var result = new LinkedHashMap<String, Command>();
        for (var node : dispatcher.getRoot().getChildren()) {
            var command = (Command) constructor.newInstance(commands, node);
            command.setPermission(null);
            result.put(node.getName(), command);
        }
        return new Installation(result, Objects.requireNonNull(commands), split);
    }

    @SuppressWarnings("unchecked")
    private static CommandDispatcher<Object> dispatcher(Object value) {
        return (CommandDispatcher<Object>) value;
    }

    private CommandSender sender(Object source) {
        try {
            var method = suggestionSender != null && suggestionSender.getDeclaringClass().isInstance(source)
                ? suggestionSender : sender;
            return (CommandSender) method.invoke(source);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Cannot map the native Bukkit sender", failure);
        }
    }

    private CommandContext<CommandSender> context(CommandContext<Object> nativeContext) {
        return bindings.context(nativeContext, sender(nativeContext.getSource()));
    }

    @SuppressWarnings("unchecked")
    private Predicate<Object> requirement(CommandNode<CommandSender> node) throws ReflectiveOperationException {
        if (permission == null) return source -> node.canUse(sender(source));
        // Spigot's ParseBox accepts only vanilla checks and CraftBukkit's permission wrapper.
        var check = new Command(node.getName()) {
            @Override
            public boolean testPermissionSilent(CommandSender sender) {
                return node.canUse(sender);
            }

            @Override
            public boolean execute(CommandSender sender, String label, String[] args) {
                throw new UnsupportedOperationException("Permission check only");
            }
        };
        return (Predicate<Object>) permission.newInstance(server, check);
    }

    private CommandNode<Object> toNativeNode(CommandNode<CommandSender> original) throws ReflectiveOperationException {
        var shared = converted.get(original);
        if (shared != null) return shared;
        var allowed = requirement(original);
        com.mojang.brigadier.Command<Object> action = c -> original.getCommand().run(context(c));
        CommandNode<Object> result;
        if (original instanceof ArgumentCommandNode<CommandSender, ?> arg) {
            var parser = bindings.bind(arg.getName(), arg.getType());
            var type = permission == null ? parser : serialized(parser);
            result = new ArgumentCommandNode<>(arg.getName(), type, action, allowed, null, null, false, suggestions(arg));
        } else {
            result = new LiteralCommandNode<>(original.getName(), action, allowed, null, null, false);
        }
        converted.put(original, result);
        for (var child : original.getChildren()) result.addChild(toNativeNode(child));
        return result;
    }

    @SuppressWarnings("unchecked")
    private @Nullable SuggestionProvider<Object> suggestions(ArgumentCommandNode<CommandSender, ?> arg)
        throws ReflectiveOperationException {
        var provider = arg.getCustomSuggestions();
        if (provider == null) return null;
        if (suggestion == null) return (c, builder) -> provider.getSuggestions(context(c), builder);
        var proxy = Proxy.newProxyInstance(suggestion.getClassLoader(), new Class<?>[]{suggestion}, (self, method, args) -> {
            if (method.isDefault()) return InvocationHandler.invokeDefault(self, method, args);
            return switch (method.getName()) {
                case "generate" -> {
                    var request = (CommandContext<Object>) args[1];
                    var nativeContext = Objects.requireNonNull(suggestionSource).adapt(request);
                    yield provider.getSuggestions(bindings.context(nativeContext, sender(request.getSource())),
                        (com.mojang.brigadier.suggestion.SuggestionsBuilder) args[2]);
                }
                case "hashCode" -> System.identityHashCode(self);
                case "equals" -> self == args[0];
                case "toString" -> "Ordel suggestions " + arg.getName();
                default -> throw new UnsupportedOperationException(method.toString());
            };
        });
        return (SuggestionProvider<Object>) Objects.requireNonNull(toBrigadier).invoke(proxy);
    }

    private static ArgumentType<?> serialized(ArgumentType<?> type) throws ReflectiveOperationException {
        var base = "net.minecraft.commands.arguments.";
        if (type instanceof StringArgumentType string) {
            var factory = switch (string.getType()) {
                case SINGLE_WORD -> "word";
                case QUOTABLE_PHRASE -> "string";
                case GREEDY_PHRASE -> "greedyString";
            };
            return (ArgumentType<?>) Class.forName(base + "StringArgument").getMethod(factory).invoke(null);
        }
        if (type instanceof BoolArgumentType) {
            return (ArgumentType<?>) Class.forName(base + "BooleanArgument").getMethod("bool").invoke(null);
        }
        if (type.getClass().getPackageName().equals("com.mojang.brigadier.arguments")) {
            var name = type.getClass().getSimpleName().replace("ArgumentType", "");
            var min = type.getClass().getMethod("getMinimum");
            var max = type.getClass().getMethod("getMaximum");
            var factory = name.equals("Integer") ? "integer" : name.toLowerCase(Locale.ROOT) + "Arg";
            return (ArgumentType<?>) Class.forName(base + name + "Argument")
                .getMethod(factory, min.getReturnType(), max.getReturnType()).invoke(null, min.invoke(type), max.invoke(type));
        }
        return type;
    }
}
