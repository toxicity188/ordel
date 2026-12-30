/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.velocity;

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
import java.util.List;
import java.util.Locale;

/** Native proxy registration. Install during proxy initialization and close on shutdown. */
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
     */
    public static OrdelVelocity register(Object plugin, CommandManager manager, Ordel<CommandSource> ordel) {
        var registration = new OrdelVelocity(manager);
        var nodes = ordel.engine().rootNodes();
        for (var node : nodes) {
            if (manager.hasCommand(node.getName())) throw new IllegalArgumentException("Velocity command conflict: " + node.getName());
        }
        try {
            for (var node : nodes) {
                var command = new BrigadierCommand(node);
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

    /** Removes this plugin's registrations without removing a later replacement. */
    @Override
    public void close() {
        for (var meta : installed) {
            if (manager.getCommandMeta(meta.getAliases().iterator().next()) == meta) manager.unregister(meta);
        }
        installed.clear();
    }
}
