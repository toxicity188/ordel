/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.argument;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.toxicity188.ordel.argument.BukkitArgumentBindings.Binding;
import io.github.toxicity188.ordel.engine.OrdelArgument;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.BlockPositionResolver;
import io.papermc.paper.command.brigadier.argument.resolvers.FinePositionResolver;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.EntitySelectorArgumentResolver;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.List;

import static io.github.toxicity188.ordel.argument.BukkitArgumentBindings.argument;

/**
 * Native Paper arguments. Each commands event creates fresh argument types.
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

    private static CommandSourceStack source(CommandContext<?> context) {
        return (CommandSourceStack) context.getSource();
    }

    private static <T> List<T> targets(List<T> values) throws CommandSyntaxException {
        if (values.isEmpty()) throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument().create();
        return values;
    }

    /**
     * Resolves absolute, relative or local coordinates.
     *
     * @param name argument name
     * @return vanilla position with centering on integral X and Z
     * @since 2.0.0
     */
    @SuppressWarnings("UnstableApiUsage") // Paper's native resolver returns an experimental Position.
    public static OrdelArgument<Location> vec3(String name) {
        return argument(name, () -> new Binding<>(ArgumentTypes.finePosition(true), (context, key) -> {
            var source = source(context);
            return context.getArgument(key, FinePositionResolver.class).resolve(source).toLocation(source.getLocation().getWorld());
        }));
    }

    /**
     * Resolves a block position without requiring a loaded chunk.
     *
     * @param name argument name
     * @return block coordinates in the execution world
     * @since 2.0.0
     */
    @SuppressWarnings("UnstableApiUsage") // Paper's native resolver returns an experimental Position.
    public static OrdelArgument<Location> blockPos(String name) {
        return argument(name, () -> new Binding<>(ArgumentTypes.blockPosition(), (context, key) -> {
            var source = source(context);
            return context.getArgument(key, BlockPositionResolver.class).resolve(source).toLocation(source.getLocation().getWorld());
        }));
    }

    /**
     * Requires a single player.
     *
     * @param name argument name
     * @return a selector for one player
     * @since 2.0.0
     */
    public static OrdelArgument<Player> player(String name) {
        return argument(name, () -> new Binding<>(ArgumentTypes.player(), (context, key) ->
            targets(context.getArgument(key, PlayerSelectorArgumentResolver.class).resolve(source(context))).getFirst()));
    }

    /**
     * Selects one or more players.
     *
     * @param name argument name
     * @return a selector for players
     * @since 2.0.0
     */
    public static OrdelArgument<List<Player>> players(String name) {
        return argument(name, () -> new Binding<>(ArgumentTypes.players(), (context, key) ->
            targets(context.getArgument(key, PlayerSelectorArgumentResolver.class).resolve(source(context)))));
    }

    /**
     * Requires a single entity.
     *
     * @param name argument name
     * @return a selector for one entity
     * @since 2.0.0
     */
    public static OrdelArgument<Entity> entity(String name) {
        return argument(name, () -> new Binding<>(ArgumentTypes.entity(), (context, key) ->
            targets(context.getArgument(key, EntitySelectorArgumentResolver.class).resolve(source(context))).getFirst()));
    }

    /**
     * Selects one or more entities.
     *
     * @param name argument name
     * @return a selector for entities
     * @since 2.0.0
     */
    public static OrdelArgument<List<Entity>> entities(String name) {
        return argument(name, () -> new Binding<>(ArgumentTypes.entities(), (context, key) ->
            targets(context.getArgument(key, EntitySelectorArgumentResolver.class).resolve(source(context)))));
    }

    /**
     * Looks up a registered entity type.
     *
     * @param name argument name
     * @return an entry in the entity type registry
     * @since 2.0.0
     */
    public static OrdelArgument<EntityType> entityType(String name) {
        return registry(name, RegistryKey.ENTITY_TYPE, EntityType.class);
    }

    /**
     * Looks up entries by their namespaced identifiers.
     *
     * @param <T> Paper registry value type
     * @param name argument name
     * @param registry target registry
     * @param type runtime value class
     * @return a native registry argument
     * @since 2.0.0
     */
    public static <T> OrdelArgument<T> registry(String name, RegistryKey<T> registry, Class<T> type) {
        return argument(name, () -> new Binding<>(ArgumentTypes.resource(registry),
            (context, key) -> context.getArgument(key, type)));
    }
}
