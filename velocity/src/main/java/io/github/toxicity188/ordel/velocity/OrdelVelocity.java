/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.velocity;

import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.velocitypowered.api.command.BrigadierCommand;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import io.github.toxicity188.ordel.Ordel;
import io.github.toxicity188.ordel.OrdelBuilder;
import io.github.toxicity188.ordel.OrdelRegistration;
import io.github.toxicity188.ordel.sender.OrdelSenderAdapter;
import net.kyori.adventure.audience.Audience;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Native proxy registration. Install during proxy initialization and close on shutdown.
 * {@snippet :
 * var ordel = OrdelVelocity.builder().build();
 * ordel.register("ping", root -> root.executes(context -> 1));
 * var registration = OrdelVelocity.register(plugin, manager, ordel);
 * }
 *
 * @since 2.0.0
 */
public final class OrdelVelocity implements OrdelRegistration {
    private final CommandManager manager;
    private final List<CommandMeta> installed = new ArrayList<>();

    private OrdelVelocity(CommandManager manager) {
        this.manager = manager;
    }

    /**
     * Uses Velocity's Adventure audience, effective locale and permission service.
     *
     * @return configured proxy builder
     * @since 2.0.0
     */
    public static OrdelBuilder<CommandSource> builder() {
        return Ordel.builder(new OrdelSenderAdapter<>() {
            @Override
            public Audience audience(CommandSource source) {
                return source;
            }

            @Override
            public @Nullable Locale locale(CommandSource source) {
                return source instanceof Player player ? player.getEffectiveLocale() : null;
            }

            @Override
            public boolean isPlayer(CommandSource source) {
                return source instanceof Player;
            }

            @Override
            public boolean hasPermission(CommandSource source, String key) {
                return source.hasPermission(key);
            }
        });
    }

    /**
     * Registers all owned names using the caller's plugin instance. Conflicts fail before mutation.
     *
     * @param plugin owning plugin instance
     * @param manager proxy command registry
     * @param ordel configured command engine
     * @return registration to close on shutdown
     * @throws IllegalArgumentException if a name conflicts with an existing registration
     * @since 2.0.0
     */
    public static OrdelVelocity register(Object plugin, CommandManager manager, Ordel<CommandSource> ordel) {
        var registration = new OrdelVelocity(manager);
        var nodes = ordel.engine().rootNodes();
        for (var node : nodes) {
            if (manager.hasCommand(node.getName())) throw new IllegalArgumentException("Velocity command conflict: " + node.getName());
        }
        try {
            var copies = new IdentityHashMap<CommandNode<CommandSource>, CommandNode<CommandSource>>();
            for (var node : nodes) {
                var root = node.createBuilder().build();
                copyChildren(node, root, copies);
                var command = new BrigadierCommand(root);
                var meta = manager.metaBuilder(command).plugin(plugin).build();
                manager.register(meta, command);
                registration.installed.add(meta);
            }
            return registration;
        } catch (RuntimeException failure) {
            registration.close();
            throw failure;
        }
    }

    // Velocity rebuilds plugin-owned nodes and tries argument siblings even after an exact literal.
    // A context requirement survives that rebuild and keeps greedy arguments from consuming the literal.
    private static void copyChildren(CommandNode<CommandSource> original, CommandNode<CommandSource> copy,
                                     Map<CommandNode<CommandSource>, CommandNode<CommandSource>> copies) {
        for (var child : original.getChildren()) {
            var converted = copies.get(child);
            if (converted == null) {
                var builder = child.createBuilder();
                if (child instanceof ArgumentCommandNode<?, ?>) {
                    builder.requiresWithContext((context, reader) -> {
                        var nodes = context.getNodes();
                        var parent = nodes.get(nodes.size() - 2).getNode();
                        var input = reader.getString();
                        int start = nodes.getLast().getRange().getStart();
                        int end = input.indexOf(' ', start);
                        return !(parent.getChild(input.substring(start, end < 0 ? input.length() : end))
                            instanceof LiteralCommandNode<?>);
                    });
                }
                converted = builder.build();
                copies.put(child, converted);
                copyChildren(child, converted, copies);
            }
            copy.addChild(converted);
        }
    }

    /**
     * Removes this plugin's registrations without removing a later replacement.
     *
     * @since 2.0.0
     */
    @Override
    public void close() {
        for (var meta : installed) {
            if (manager.getCommandMeta(meta.getAliases().iterator().next()) == meta) manager.unregister(meta);
        }
        installed.clear();
    }
}
