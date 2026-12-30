/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.argument;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import io.github.toxicity188.ordel.engine.OrdelArgument;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.BlockCommandSender;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNullByDefault;

import java.util.List;

/** Bukkit and Paper resolvers for native string arguments. Resolve world data on the server thread. */
@NotNullByDefault
public final class OrdelBukkitArguments {
    private OrdelBukkitArguments() {}

    /** {@return online player names visible to the sender} */
    public static SuggestionProvider<CommandSender> players() {
        return OrdelArgument.strings(context -> Bukkit.getOnlinePlayers().stream()
            .filter(player -> !(context.getSource() instanceof Player viewer) || viewer.canSee(player))
            .map(Player::getName).toList());
    }

    /**
     * Resolves an online player by Bukkit name matching.
     * @param context current invocation
     * @param name string argument
     * @return matching player
     * @throws CommandSyntaxException if no player matches
     */
    public static Player player(CommandContext<CommandSender> context, String name) throws CommandSyntaxException {
        var player = Bukkit.getPlayer(context.getArgument(name, String.class));
        if (player == null) throw invalid();
        return player;
    }

    /**
     * Resolves a selector using the sender's world and permissions.
     * @param context current invocation
     * @param name greedy string argument
     * @return selected entities
     * @throws CommandSyntaxException for an invalid selector
     */
    public static List<Entity> entities(CommandContext<CommandSender> context, String name) throws CommandSyntaxException {
        var input = context.getArgument(name, String.class);
        try {
            return Bukkit.selectEntities(context.getSource(), input);
        } catch (IllegalArgumentException invalidSelector) {
            throw invalid();
        }
    }

    /**
     * Resolves three absolute, relative or local coordinates. Console coordinates use the first world.
     * @param context current invocation
     * @param name greedy string argument
     * @return target with the sender's rotation
     * @throws CommandSyntaxException for malformed, mixed local or non-finite coordinates
     */
    public static Location location(CommandContext<CommandSender> context, String name) throws CommandSyntaxException {
        var origin = switch (context.getSource()) {
            case Entity entity -> entity.getLocation();
            case BlockCommandSender block -> block.getBlock().getLocation();
            default -> new Location(Bukkit.getWorlds().getFirst(), 0, 0, 0);
        };
        return resolve(origin, context.getArgument(name, String.class));
    }

    static Location resolve(Location origin, String input) throws CommandSyntaxException {
        var parts = input.strip().split(" +");
        if (parts.length != 3) throw invalid();
        boolean local = parts[0].startsWith("^");
        double[] values = {origin.getX(), origin.getY(), origin.getZ()};
        for (int i = 0; i < parts.length; i++) {
            var part = parts[i];
            if (part.startsWith("^") != local) throw invalid();
            boolean relative = part.startsWith("~");
            if (local || relative) part = part.substring(1);
            try {
                double offset = part.isEmpty() ? 0 : Double.parseDouble(part);
                values[i] = relative ? values[i] + offset : offset;
                if (!Double.isFinite(values[i])) throw invalid();
            } catch (NumberFormatException malformed) {
                throw invalid();
            }
        }
        if (!local) {
            origin.setX(values[0]);
            origin.setY(values[1]);
            origin.setZ(values[2]);
            return origin;
        }
        var yaw = Math.toRadians(origin.getYaw());
        var left = new Vector(Math.cos(yaw), 0, Math.sin(yaw));
        var forward = origin.getDirection();
        var up = forward.getCrossProduct(left);
        return origin.add(left.multiply(values[0])).add(up.multiply(values[1])).add(forward.multiply(values[2]));
    }

    private static CommandSyntaxException invalid() {
        return CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument().create();
    }
}
