/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.fabric;

import com.mojang.brigadier.context.CommandContext;
import io.github.toxicity188.ordel.engine.OrdelArgument;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;

/**
 * Typed access to Minecraft arguments on the server thread.
 * {@snippet :
 * var target = OrdelFabricArguments.player("target");
 * root.argument(target).executes(context -> target.get(context).getId());
 * }
 *
 * @since 2.0.0
 */
public final class OrdelFabricArguments {
    private OrdelFabricArguments() {}

    @SuppressWarnings("unchecked")
    private static CommandContext<CommandSourceStack> source(CommandContext<?> context) {
        return (CommandContext<CommandSourceStack>) context;
    }

    /**
     * Resolves absolute, relative or local coordinates.
     *
     * @param name argument name
     * @return vanilla position with centering on integral X and Z
     * @since 2.0.0
     */
    public static OrdelArgument<Vec3> vec3(String name) {
        return OrdelArgument.resolved(name, Vec3Argument.vec3(),
            (context, key) -> Vec3Argument.getVec3(source(context), key));
    }

    /**
     * Resolves a block position without requiring a loaded chunk.
     *
     * @param name argument name
     * @return block coordinates in the execution world
     * @since 2.0.0
     */
    public static OrdelArgument<BlockPos> blockPos(String name) {
        return OrdelArgument.resolved(name, BlockPosArgument.blockPos(),
            (context, key) -> BlockPosArgument.getBlockPos(source(context), key));
    }

    /**
     * Requires a single player.
     *
     * @param name argument name
     * @return a selector for one player
     * @since 2.0.0
     */
    public static OrdelArgument<ServerPlayer> player(String name) {
        return OrdelArgument.resolved(name, EntityArgument.player(),
            (context, key) -> EntityArgument.getPlayer(source(context), key));
    }

    /**
     * Selects one or more players.
     *
     * @param name argument name
     * @return a selector for players
     * @since 2.0.0
     */
    public static OrdelArgument<Collection<ServerPlayer>> players(String name) {
        return OrdelArgument.resolved(name, EntityArgument.players(),
            (context, key) -> EntityArgument.getPlayers(source(context), key));
    }

    /**
     * Requires a single entity.
     *
     * @param name argument name
     * @return a selector for one entity
     * @since 2.0.0
     */
    public static OrdelArgument<Entity> entity(String name) {
        return OrdelArgument.resolved(name, EntityArgument.entity(),
            (context, key) -> EntityArgument.getEntity(source(context), key));
    }

    /**
     * Selects one or more entities.
     *
     * @param name argument name
     * @return a selector for entities
     * @since 2.0.0
     */
    public static OrdelArgument<Collection<? extends Entity>> entities(String name) {
        return OrdelArgument.resolved(name, EntityArgument.entities(),
            (context, key) -> EntityArgument.getEntities(source(context), key));
    }

    /**
     * Looks up a registered entity type.
     *
     * @param name argument name
     * @return an entry in the entity type registry
     * @since 2.0.0
     */
    public static OrdelArgument<EntityType<?>> entityType(String name) {
        return registry(name, Registries.ENTITY_TYPE);
    }

    /**
     * Minecraft 26.4 looks up entries in the active parse context.
     *
     * @param <T> registry value type
     * @param name argument name
     * @param registry target registry
     * @return a native registry argument
     * @since 2.0.0
     */
    public static <T> OrdelArgument<T> registry(String name, ResourceKey<Registry<T>> registry) {
        return OrdelArgument.resolved(name, ResourceArgument.resource(registry),
            (context, key) -> ResourceArgument.getResource(context, key, registry).value());
    }
}
