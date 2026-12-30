/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.argument;

import io.github.toxicity188.ordel.engine.OrdelArgument;
import org.bukkit.Keyed;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.List;
import java.util.function.Supplier;

import static io.github.toxicity188.ordel.argument.BukkitArgumentBindings.argument;

/**
 * Spigot arguments bound to the native parser during registration.
 * {@snippet :
 * var target = OrdelBukkitArguments.player("target");
 * root.argument(target).executes(context -> target.get(context).getEntityId());
 * }
 *
 * @since 2.0.0
 */
@NotNullByDefault
public final class OrdelBukkitArguments {
    private OrdelBukkitArguments() {}

    /**
     * Resolves absolute, relative or local coordinates.
     *
     * @param name argument name
     * @return vanilla position with centering on integral X and Z
     * @since 2.0.0
     */
    public static OrdelArgument<Location> vec3(String name) {
        return argument(name, () -> NativeArguments.position(false));
    }

    /**
     * Resolves a block position without requiring a loaded chunk.
     *
     * @param name argument name
     * @return block coordinates in the execution world
     * @since 2.0.0
     */
    public static OrdelArgument<Location> blockPos(String name) {
        return argument(name, () -> NativeArguments.position(true));
    }

    /**
     * Requires a single player.
     *
     * @param name argument name
     * @return a selector for one player
     * @since 2.0.0
     */
    public static OrdelArgument<Player> player(String name) {
        return argument(name, () -> NativeArguments.single(Player.class));
    }

    /**
     * Selects one or more players.
     *
     * @param name argument name
     * @return a selector for players
     * @since 2.0.0
     */
    public static OrdelArgument<List<Player>> players(String name) {
        return argument(name, () -> NativeArguments.multiple(Player.class));
    }

    /**
     * Requires a single entity.
     *
     * @param name argument name
     * @return a selector for one entity
     * @since 2.0.0
     */
    public static OrdelArgument<Entity> entity(String name) {
        return argument(name, () -> NativeArguments.single(Entity.class));
    }

    /**
     * Selects one or more entities.
     *
     * @param name argument name
     * @return a selector for entities
     * @since 2.0.0
     */
    public static OrdelArgument<List<Entity>> entities(String name) {
        return argument(name, () -> NativeArguments.multiple(Entity.class));
    }

    /**
     * Looks up a registered entity type.
     *
     * @param name argument name
     * @return an entry in the entity type registry
     * @since 2.0.0
     */
    public static OrdelArgument<EntityType> entityType(String name) {
        return registry(name, NamespacedKey.minecraft("entity_type"), () -> Registry.ENTITY_TYPE);
    }

    /**
     * Looks up entries by their namespaced identifiers.
     *
     * @param <T> Bukkit registry value type
     * @param name argument name
     * @param key Minecraft registry identifier
     * @param registry supplies the matching Bukkit registry
     * @return a native registry argument
     * @since 2.0.0
     */
    public static <T extends Keyed> OrdelArgument<T> registry(
        String name, NamespacedKey key, Supplier<Registry<T>> registry
    ) {
        return argument(name, () -> NativeArguments.registry(key, registry.get()));
    }
}
