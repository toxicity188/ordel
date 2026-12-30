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
import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.*;
import java.util.*;
import java.util.function.Predicate;

/** CraftBukkit binds vanilla wrappers to the dispatcher used for both execution and client synchronization. */
final class BukkitBrigadierBridge {
    private final Server server;
    private final Method sender;
    private final @Nullable Constructor<?> permission;
    private final @Nullable Method suggestionSender;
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
            suggestion = Class.forName("net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion");
            toBrigadier = suggestion.getMethod("toBrigadier");
        } else {
            permission = null;
            suggestionSender = null;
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

    static Map<String, Command> create(Server server, List<LiteralCommandNode<CommandSender>> nodes)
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
            var accessor = Arrays.stream(type.getMethods()).filter(m -> m.getParameterCount() == 0
                && m.getReturnType() == CommandDispatcher.class).findFirst().orElseThrow();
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
        return result;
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

    // Only the source changes. Parsed Brigadier values and node ranges are preserved.
    @SuppressWarnings("unchecked")
    private CommandContext<CommandSender> context(CommandContext<Object> nativeContext) {
        return (CommandContext<CommandSender>) (CommandContext<?>) nativeContext.copyFor(sender(nativeContext.getSource()));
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
            var type = permission == null ? arg.getType() : serialized(arg.getType());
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
                case "generate" -> provider.getSuggestions(context((CommandContext<Object>) args[1]),
                    (com.mojang.brigadier.suggestion.SuggestionsBuilder) args[2]);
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
