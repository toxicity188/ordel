/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.bukkit;

import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import io.github.toxicity188.ordel.Ordel;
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

/** Main-thread Bukkit installation. Close before changing registrations or disabling the plugin. */
public final class OrdelBukkit implements OrdelRegistration, Listener {
    private final Plugin plugin;
    private final Ordel<CommandSender> ordel;
    private final CommandMap map;
    private final Map<String, Command> known;
    private final Map<String, Command> owned = new LinkedHashMap<>();
    private final java.lang.reflect.Method sync;

    /**
     * The plugin owns the Adventure platform and must close it after unregistering.
     *
     * @param audiences plugin-owned audience provider
     * @return configured Bukkit builder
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
     */
    public static SuggestionProvider<CommandSender> players() {
        return (context, builder) -> {
            for (var player : Bukkit.getOnlinePlayers()) {
                if (context.getSource() instanceof Player viewer && !viewer.canSee(player)) continue;
                if (player.getName().toLowerCase(Locale.ROOT).startsWith(builder.getRemainingLowerCase())) {
                    builder.suggest(player.getName());
                }
            }
            return builder.buildFuture();
        };
    }

    /**
     * Suggests inventory item names usable with a native word argument.
     *
     * @return material suggestions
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
     */
    public static OrdelBukkit register(Plugin plugin, Ordel<CommandSender> ordel) {
        checkThread();
        try {
            var registration = new OrdelBukkit(plugin, ordel);
            plugin.getServer().getPluginManager().registerEvents(registration, plugin);
            return registration;
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Cannot access the Bukkit command map on " + Bukkit.getVersion(), error);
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
        Map<String, Command> commands;
        try {
            commands = BukkitBrigadierBridge.create(server, ordel.engine().rootNodes());
        } catch (ReflectiveOperationException | LinkageError | NoSuchElementException error) {
            plugin.getLogger().log(Level.WARNING, "Native Brigadier registration unavailable on " + Bukkit.getVersion()
                + ". Using Bukkit execution and tab completion.", error);
            commands = new LinkedHashMap<>();
            for (var node : ordel.engine().rootNodes()) {
                commands.put(node.getName(), new Command(node.getName()) {
                    @Override
                    public boolean testPermissionSilent(CommandSender sender) {
                        return node.canUse(sender);
                    }

                    @Override
                    public boolean execute(CommandSender sender, String label, String[] args) {
                        ordel.engine().execute(sender, (getName() + " " + String.join(" ", args)).stripTrailing());
                        return true;
                    }

                    @Override
                    public List<String> tabComplete(CommandSender sender, String label, String[] args) {
                        var future = ordel.engine().suggest(sender, getName() + " " + String.join(" ", args));
                        if (!future.isDone()) return List.of();
                        return future.join().getList().stream().map(Suggestion::getText).toList();
                    }
                });
            }
        }
        try {
            for (var entry : commands.entrySet()) {
                var command = entry.getValue();
                owned.put(entry.getKey(), command);
                owned.put(namespace + ":" + entry.getKey(), command);
                if (!map.register(namespace, command)) throw new IllegalStateException("Cannot register " + entry.getKey());
            }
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
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onConsoleCommand(ServerCommandEvent event) {
        if (ordel.engine().rejectDenied(event.getSender(), event.getCommand())) event.setCancelled(true);
    }

    /**
     * Uses the same access checks before the server's player command parser.
     *
     * @param event host command event
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        if (ordel.engine().rejectDenied(event.getPlayer(), event.getMessage())) event.setCancelled(true);
    }

    /** Removes only entries still owned by this registration and refreshes connected clients. */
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
            sync.invoke(plugin.getServer());
        } catch (ReflectiveOperationException failure) {
            plugin.getLogger().log(Level.WARNING, "Could not synchronize the client command tree", failure);
        }
    }
}
