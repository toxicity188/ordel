/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.paper;

import com.destroystokyo.paper.event.brigadier.AsyncPlayerSendCommandsEvent;
import com.mojang.brigadier.tree.CommandNode;
import io.github.toxicity188.ordel.Ordel;
import io.github.toxicity188.ordel.OrdelBuilder;
import io.github.toxicity188.ordel.OrdelRegistration;
import io.github.toxicity188.ordel.sender.OrdelSenderAdapter;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.audience.Audience;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.server.ServerCommandEvent;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Paper command lifecycle binding. Register during plugin enable and close on the server thread.
 * {@snippet :
 * var ordel = OrdelPaper.builder().build();
 * ordel.register("ping", root -> root.executes(context -> 1));
 * var registration = OrdelPaper.register(plugin, ordel);
 * }
 *
 * @since 2.0.0
 */
public final class OrdelPaper implements OrdelRegistration, Listener {
    private final Plugin plugin;
    private final Ordel<CommandSender> ordel;
    private final AtomicReference<@Nullable OrdelPaper> active = new AtomicReference<>();
    private final Map<String, CommandNode<CommandSourceStack>> installed = new LinkedHashMap<>();
    private @Nullable CommandNode<CommandSourceStack> root;

    private OrdelPaper(Plugin plugin, Ordel<CommandSender> ordel) {
        this.plugin = plugin;
        this.ordel = ordel;
    }

    /**
     * {@return a builder using Paper's native audiences and live player locales}
     *
     * @since 2.0.0
     */
    public static OrdelBuilder<CommandSender> builder() {
        return Ordel.builder(new OrdelSenderAdapter<>() {
            @Override
            public Audience audience(CommandSender sender) {
                return sender;
            }

            @Override
            public @Nullable Locale locale(CommandSender sender) {
                return sender instanceof Player player ? player.locale() : null;
            }

            @Override
            public boolean isPlayer(CommandSender sender) {
                return sender instanceof Player;
            }

            @Override
            public boolean hasPermission(CommandSender sender, String permission) {
                return sender.hasPermission(permission);
            }
        });
    }

    /**
     * Subscribes to Paper's command lifecycle, including subsequent dispatcher rebuilds.
     * Conflicts fail during the commands event, before adding any nodes.
     *
     * @param plugin owning plugin
     * @param ordel configured commands
     * @return binding to close before the plugin is disabled
     * @since 2.0.0
     */
    public static OrdelPaper register(Plugin plugin, Ordel<CommandSender> ordel) {
        checkThread();
        var binding = new OrdelPaper(plugin, ordel);
        var active = binding.active;
        active.set(binding);
        try {
            plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
                var current = active.get();
                if (current != null) current.install(event.registrar());
            });
            plugin.getServer().getPluginManager().registerEvents(binding, plugin);
            return binding;
        } catch (RuntimeException failure) {
            binding.close();
            throw failure;
        }
    }

    private static void checkThread() {
        if (!Bukkit.isPrimaryThread()) throw new IllegalStateException("Paper registration requires the main thread");
    }

    private void install(Commands commands) {
        var dispatcherRoot = commands.getDispatcher().getRoot();
        var nodes = ordel.engine().rootNodes();
        var namespace = plugin.getName().toLowerCase(Locale.ROOT);
        for (var node : nodes) {
            var name = node.getName();
            if (dispatcherRoot.getChild(name) != null || dispatcherRoot.getChild(namespace + ":" + name) != null) {
                throw new IllegalArgumentException("Paper command conflict: " + name);
            }
        }
        root = dispatcherRoot;
        installed.clear();
        var tree = new PaperCommandTree();
        try {
            for (var node : nodes) {
                for (var name : commands.register(tree.literal(node))) {
                    installed.put(name, dispatcherRoot.getChild(name));
                }
            }
        } catch (RuntimeException failure) {
            removeCommands();
            throw failure;
        }
    }

    private void removeCommands() {
        if (root == null) return;
        var known = plugin.getServer().getCommandMap().getKnownCommands();
        for (var entry : installed.entrySet()) {
            if (root.getChild(entry.getKey()) == entry.getValue()) known.remove(entry.getKey());
        }
        installed.clear();
        root = null;
    }

    /**
     * Filters the outgoing command tree on Paper's synchronous pass, after permission checks.
     *
     * @param event player-specific command tree
     * @since 2.0.0
     */
    @SuppressWarnings("UnstableApiUsage") // Paper exposes the outgoing Brigadier tree through this event.
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSendCommands(AsyncPlayerSendCommandsEvent<?> event) {
        if (event.isAsynchronous() || root == null) return;
        for (var entry : installed.entrySet()) {
            var label = entry.getKey();
            if (root.getChild(label) != entry.getValue()) continue;
            var node = event.getCommandNode().getChild(label);
            if (node == null || node == entry.getValue()) continue;
            PaperCommandTree.prepareClient(node, label.substring(label.indexOf(':') + 1), ordel, event.getPlayer());
        }
    }

    /**
     * Handles denied console paths before Paper reports a parse error.
     *
     * @param event console command
     * @since 2.0.0
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onConsoleCommand(ServerCommandEvent event) {
        if (ordel.engine().rejectInvalid(event.getSender(), event.getCommand())) event.setCancelled(true);
    }

    /**
     * Handles denied player paths before Paper reports a parse error.
     *
     * @param event player command
     * @since 2.0.0
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        if (ordel.engine().rejectInvalid(event.getPlayer(), event.getMessage())) event.setCancelled(true);
    }

    /**
     * Detaches the callbacks and removes only commands still owned by this binding.
     *
     * @since 2.0.0
     */
    @Override
    public void close() {
        checkThread();
        if (active.getAndSet(null) == null) return;
        HandlerList.unregisterAll(this);
        removeCommands();
    }
}
