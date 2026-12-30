/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.argument;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.toxicity188.ordel.engine.OrdelArgument;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Binds deferred parsers and their resolvers to one host dispatcher.
 *
 * @since 2.0.0
 */
@ApiStatus.Internal
@NotNullByDefault
public final class BukkitArgumentBindings {
    record Binding<T>(ArgumentType<?> type, OrdelArgument.Resolver<T> resolver) {}

    @FunctionalInterface
    interface Factory<T> {
        Binding<T> bind() throws ReflectiveOperationException;
    }

    private record NativeArgument<T>(Factory<T> factory) implements ArgumentType<Object> {
        @Override
        public Object parse(StringReader reader) {
            throw new IllegalStateException("Install Bukkit arguments with OrdelBukkit or OrdelPaper");
        }
    }

    private final Map<Factory<?>, Binding<?>> bindings = new IdentityHashMap<>();

    /**
     * Creates an empty set of bindings.
     *
     * @since 2.0.0
     */
    public BukkitArgumentBindings() {}

    static <T> OrdelArgument<T> argument(String name, Factory<T> factory) {
        return OrdelArgument.resolved(name, new NativeArgument<>(factory), (context, key) -> {
            if (!(context instanceof SenderContext sender)) {
                throw new IllegalStateException("Missing native Bukkit context for " + key);
            }
            return sender.resolve(factory, key);
        });
    }

    /**
     * Creates each parser once per dispatcher.
     *
     * @param name argument name for diagnostics
     * @param type declared parser
     * @return the native parser for this registration
     * @since 2.0.0
     */
    public ArgumentType<?> bind(String name, ArgumentType<?> type) {
        if (!(type instanceof NativeArgument<?>(var factory))) return type;
        return bindings.computeIfAbsent(factory, key -> {
            try {
                return key.bind();
            } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
                throw new IllegalStateException("Cannot bind native argument " + name, failure);
            }
        }).type();
    }

    /**
     * Preserves the native source for resolution.
     *
     * @param context original host invocation
     * @param sender Bukkit sender for the handler
     * @return a sender view retaining the parsed arguments and the native source
     * @since 2.0.0
     */
    @SuppressWarnings("unchecked")
    public CommandContext<CommandSender> context(CommandContext<?> context, CommandSender sender) {
        var original = (CommandContext<CommandSender>) context;
        return bindings.isEmpty() ? original.copyFor(sender) : new SenderContext(original, sender);
    }

    private final class SenderContext extends CommandContext<CommandSender> {
        private final CommandContext<CommandSender> original;

        SenderContext(CommandContext<CommandSender> context, CommandSender sender) {
            super(sender, context.getInput(), Map.of(), context.getCommand(), context.getRootNode(), context.getNodes(),
                context.getRange(), context.getChild(), context.getRedirectModifier(), context.isForked());
            original = context;
        }

        @Override
        public CommandContext<CommandSender> copyFor(CommandSender source) {
            return source == getSource() ? this : new SenderContext(original, source);
        }

        @Override
        public <V> V getArgument(String name, Class<V> type) {
            return original.getArgument(name, type);
        }

        @SuppressWarnings("unchecked")
        <T> T resolve(Factory<T> factory, String name) throws CommandSyntaxException {
            // Each factory supplies only its own Binding<T>.
            var binding = (Binding<T>) bindings.get(factory);
            return binding.resolver().resolve(original, name);
        }
    }
}
