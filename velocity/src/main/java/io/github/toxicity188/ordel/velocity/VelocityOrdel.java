/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.velocity;

import io.github.toxicity188.ordel.*;
import io.github.toxicity188.ordel.sender.SenderAdapter;

import java.util.Locale;

import net.kyori.adventure.audience.Audience;
import org.jetbrains.annotations.Nullable;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.velocity.VelocityCommandManager;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;

/**
 * Creates Ordel builders during the caller's platform registration lifecycle.
 * @since 1.0.0
 */
public final class VelocityOrdel {
    private VelocityOrdel() {
    }

    /**
     * Wraps the supplied native manager without registering commands.
     * {@snippet :
     * var engine = VelocityOrdel.builder(manager).build();
     * }
     * @param manager caller-owned Cloud manager
     * @return new builder
     * @since 1.0.0
     */
    public static OrdelBuilder<CommandSource> builder(CommandManager<CommandSource> manager) {
        return Ordel.builder(manager).senderAdapter(new SenderAdapter<>() {
            @Override
            public Audience audience(CommandSource sender) {
                return sender;
            }

            @Override
            public @Nullable Locale locale(CommandSource sender) {
                return sender instanceof Player p ? p.getEffectiveLocale() : null;
            }

            @Override
            public boolean isPlayer(CommandSource sender) {
                return sender instanceof Player;
            }
        });
    }

    /**
     * Creates one native Cloud manager using the supplied coordinator.
     * {@snippet :
     * var engine = VelocityOrdel.create(container, proxy, ExecutionCoordinator.simpleCoordinator()).build();
     * }
     * @param plugin      owning plugin
     * @param proxy       Velocity proxy server
     * @param coordinator Cloud execution coordinator
     * @return new builder
     * @since 1.0.0
     */
    public static OrdelBuilder<CommandSource> create(com.velocitypowered.api.plugin.PluginContainer plugin, com.velocitypowered.api.proxy.ProxyServer proxy, ExecutionCoordinator<CommandSource> coordinator) {
        VelocityCommandManager<CommandSource> manager = new VelocityCommandManager<>(plugin, proxy, coordinator, org.incendo.cloud.SenderMapper.identity());
        return builder(manager);
    }
}
