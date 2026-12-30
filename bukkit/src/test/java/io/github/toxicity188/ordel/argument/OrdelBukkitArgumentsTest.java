/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.argument;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrdelBukkitArgumentsTest {
    @Test
    void nativeResolversKeepTheSenderAndWholeSelector() throws Exception {
        var player = mock(Player.class);
        when(player.getLocation()).thenReturn(new Location(null, 10, 20, 30));
        var dispatcher = new CommandDispatcher<CommandSender>();
        var selector = "@e[type=pig, limit=2]";
        for (var name : List.of("at", "select")) {
            dispatcher.register(LiteralArgumentBuilder.<CommandSender>literal(name)
                .then(RequiredArgumentBuilder.<CommandSender, String>argument("value", StringArgumentType.greedyString())
                    .executes(context -> name.equals("at")
                        ? OrdelBukkitArguments.location(context, "value").getBlockX()
                        : OrdelBukkitArguments.entities(context, "value").size())));
        }
        assertEquals(12, dispatcher.execute("at ~2 ~ ~", player));
        var other = mock(Player.class);
        try (var api = mockStatic(Bukkit.class)) {
            api.when(() -> Bukkit.selectEntities(player, selector)).thenReturn(List.of(player, other));
            assertEquals(2, dispatcher.execute("select " + selector, player));
            api.when(() -> Bukkit.selectEntities(player, "@bad")).thenThrow(IllegalArgumentException.class);
            assertThrows(CommandSyntaxException.class, () -> dispatcher.execute("select @bad", player));
        }
    }

    @Test
    void resolvesWorldAndLocalAxesWithoutMixingFrames() throws Exception {
        var origin = new Location(null, 10, 20, 30, 90, 0);
        var relative = OrdelBukkitArguments.resolve(origin.clone(), "~2 3 ~-5.5");
        assertArrayEquals(new double[]{12, 3, 24.5}, new double[]{relative.getX(), relative.getY(), relative.getZ()});
        var local = OrdelBukkitArguments.resolve(origin.clone(), "^1 ^2 ^3");
        assertArrayEquals(new double[]{7, 22, 31}, new double[]{local.getX(), local.getY(), local.getZ()}, 1e-8);
        for (var input : new String[]{"^ ~ ~", "1 2", "1 2 3 4", "~a ~ ~", "NaN 0 0", "^ ^ ^Infinity"}) {
            assertThrows(CommandSyntaxException.class, () -> OrdelBukkitArguments.resolve(origin.clone(), input));
        }
    }
}
