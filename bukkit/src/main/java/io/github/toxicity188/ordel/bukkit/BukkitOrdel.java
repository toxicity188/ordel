/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.bukkit;

import io.github.toxicity188.ordel.*;
import io.github.toxicity188.ordel.sender.SenderAdapter;

import java.util.Locale;

import net.kyori.adventure.audience.Audience;
import org.jetbrains.annotations.Nullable;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.paper.LegacyPaperCommandManager;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Creates Ordel builders during the caller's platform registration lifecycle.
 * @since 1.0.0
 */
public final class BukkitOrdel {
    private BukkitOrdel() {
    }

    /**
     * Wraps the supplied native manager without registering commands.
     * {@snippet :
     * var engine = BukkitOrdel.builder(manager).build();
     * }
     * @param manager caller-owned Cloud manager
     * @return new builder
     * @since 1.0.0
     */
    public static OrdelBuilder<CommandSender> builder(CommandManager<CommandSender> manager) {
        return Ordel.builder(manager).senderAdapter(new SenderAdapter<>() {
            @Override
            public Audience audience(CommandSender sender) {
                return sender;
            }

            @Override
            public @Nullable Locale locale(CommandSender sender) {
                return sender instanceof Player p ? p.locale() : null;
            }

            @Override
            public boolean isPlayer(CommandSender sender) {
                return sender instanceof Player;
            }
        });
    }

    /**
     * Creates one native Cloud manager using the supplied coordinator.
     * {@snippet :
     * var engine = BukkitOrdel.create(plugin, ExecutionCoordinator.simpleCoordinator(), true).build();
     * }
     * @param plugin           owning plugin
     * @param coordinator      Cloud execution coordinator
     * @param asyncCompletions whether to enable supported asynchronous completions when native Brigadier is unavailable
     * @return new builder
     * @since 1.0.0
     */
    public static OrdelBuilder<CommandSender> create(org.bukkit.plugin.Plugin plugin, ExecutionCoordinator<CommandSender> coordinator, boolean asyncCompletions) {
        var manager = LegacyPaperCommandManager.createNative(plugin, coordinator);
        configureCompletions(manager, manager.hasCapability(org.incendo.cloud.bukkit.CloudBukkitCapabilities.NATIVE_BRIGADIER),
            asyncCompletions && manager.hasCapability(org.incendo.cloud.bukkit.CloudBukkitCapabilities.ASYNCHRONOUS_COMPLETION));
        return builder(manager);
    }

    static void configureCompletions(LegacyPaperCommandManager<?> manager, boolean nativeBrigadier, boolean asyncCompletions) {
        if (nativeBrigadier) manager.registerBrigadier();
        else if (asyncCompletions) manager.registerAsynchronousCompletions();
    }
}
