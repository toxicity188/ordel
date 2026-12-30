/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.bukkit;

import com.mojang.brigadier.suggestion.SuggestionProvider;
import io.github.toxicity188.ordel.Ordel;
import io.github.toxicity188.ordel.engine.OrdelArgument;
import io.github.toxicity188.ordel.OrdelBuilder;
import io.github.toxicity188.ordel.OrdelRegistration;
import io.github.toxicity188.ordel.sender.OrdelSenderAdapter;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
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

import java.util.*;
import java.util.logging.Level;

/**
 * Main-thread Bukkit installation. Close before changing registrations or disabling the plugin.
 * {@snippet :
 * var ordel = OrdelBukkit.builder(audiences).build();
 * ordel.register("ping", root -> root.executes(context -> 1));
 * var registration = OrdelBukkit.register(plugin, ordel);
 * }
 *
 * @since 2.0.0
 */
public final class OrdelBukkit implements OrdelRegistration, Listener {
    private final Plugin plugin;
    private final Ordel<CommandSender> ordel;
    private final CommandMap map;
    private final Map<String, Command> known;
    private final Map<String, Command> owned = new LinkedHashMap<>();
    private final java.lang.reflect.Method sync;
    private @Nullable AutoCloseable vanilla;

    /**
     * The plugin owns the Adventure platform and must close it after unregistering.
     *
     * @param audiences plugin-owned audience provider
     * @return configured Bukkit builder
     * @since 2.0.0
     */
    public static OrdelBuilder<CommandSender> builder(BukkitAudiences audiences) {
        return Ordel.builder(new OrdelSenderAdapter<>() {
            @Override
            public Audience audience(CommandSender sender) {
                return audiences.sender(sender);
            }

            @Override
            public @Nullable Locale locale(CommandSender sender) {
                return sender instanceof Player p ? Locale.forLanguageTag(p.getLocale().replace('_', '-')) : null;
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
     * Suggests only online players visible to the requesting player.
     *
     * @return player suggestions
     * @since 2.0.0
     */
    public static SuggestionProvider<CommandSender> players() {
        return OrdelArgument.strings(context -> Bukkit.getOnlinePlayers().stream()
            .filter(player -> !(context.getSource() instanceof Player viewer) || viewer.canSee(player))
            .map(Player::getName).toList());
    }

    /**
     * Suggests inventory item names usable with a native word argument.
     *
     * @return material suggestions
     * @since 2.0.0
     */
    public static SuggestionProvider<CommandSender> materials() {
        return (context, builder) -> {
            for (var material : Material.values()) {
                var name = material.name().toLowerCase(Locale.ROOT);
                if (name.startsWith(builder.getRemainingLowerCase()) && !material.name().startsWith("LEGACY_")
                    && material.isItem() && !material.isAir()) builder.suggest(name);
            }
            return builder.buildFuture();
        };
    }

    /**
     * Installs all aliases as independent roots. Fails before registration on collisions.
     *
     * @param plugin owning plugin instance
     * @param ordel configured command engine
     * @return registration to close on disable
     * @throws IllegalArgumentException if a name conflicts with an existing registration
     * @since 2.0.0
     */
    public static OrdelBukkit register(Plugin plugin, Ordel<CommandSender> ordel) {
        checkThread();
        try {
            var registration = new OrdelBukkit(plugin, ordel);
            plugin.getServer().getPluginManager().registerEvents(registration, plugin);
            return registration;
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Cannot install native Brigadier commands on " + Bukkit.getVersion(), error);
        }
    }

    private static void checkThread() {
        if (!Bukkit.isPrimaryThread()) throw new IllegalStateException("Bukkit registration requires the main thread");
    }

    @SuppressWarnings("unchecked")
    private OrdelBukkit(Plugin plugin, Ordel<CommandSender> ordel) throws ReflectiveOperationException {
        this.plugin = plugin;
        this.ordel = ordel;
        var server = plugin.getServer();
        map = (CommandMap) server.getClass().getMethod("getCommandMap").invoke(server);
        known = (Map<String, Command>) map.getClass().getMethod("getKnownCommands").invoke(map);
        if (known.getClass().getName().endsWith(".BukkitBrigForwardingMap")) {
            throw new IllegalStateException("Use ordel-paper on Paper's forwarding command map");
        }
        sync = server.getClass().getMethod("syncCommands");
        var namespace = plugin.getName().toLowerCase(Locale.ROOT);
        for (var root : ordel.engine().rootNodes()) {
            var name = root.getName();
            if (map.getCommand(name) != null || map.getCommand(namespace + ":" + name) != null) {
                throw new IllegalArgumentException("Bukkit command conflict: " + name);
            }
        }
        var commands = BukkitBrigadierBridge.create(server, ordel.engine().rootNodes());
        try {
            for (var entry : commands.wrappers().entrySet()) {
                var command = entry.getValue();
                owned.put(entry.getKey(), command);
                owned.put(namespace + ":" + entry.getKey(), command);
                if (!map.register(namespace, command)) throw new IllegalStateException("Cannot register " + entry.getKey());
            }
            if (!owned.isEmpty()) vanilla = BukkitBrigadierBridge.attach(server, commands, owned);
            sync.invoke(server);
        } catch (ReflectiveOperationException | RuntimeException failure) {
            close();
            throw failure;
        }
    }

    /**
     * Stops the host from exposing denied literal paths in console diagnostics.
     *
     * @param event host command event
     * @since 2.0.0
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onConsoleCommand(ServerCommandEvent event) {
        if (ordel.engine().rejectInvalid(event.getSender(), event.getCommand())) event.setCancelled(true);
    }

    /**
     * Uses the same access checks before the server's player command parser.
     *
     * @param event host command event
     * @since 2.0.0
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        if (ordel.engine().rejectInvalid(event.getPlayer(), event.getMessage())) event.setCancelled(true);
    }

    /**
     * Removes only entries still owned by this registration and refreshes connected clients.
     *
     * @since 2.0.0
     */
    @Override
    public void close() {
        checkThread();
        HandlerList.unregisterAll(this);
        if (owned.isEmpty()) return;
        owned.forEach((key, command) -> {
            if (known.get(key) == command) known.remove(key);
        });
        new HashSet<>(owned.values()).forEach(command -> command.unregister(map));
        owned.clear();
        try {
            if (vanilla != null) vanilla.close();
        } catch (Exception failure) {
            plugin.getLogger().log(Level.WARNING, "Could not remove native command redirects", failure);
        }
        try {
            sync.invoke(plugin.getServer());
        } catch (ReflectiveOperationException failure) {
            plugin.getLogger().log(Level.WARNING, "Could not synchronize the client command tree", failure);
        }
    }
}
