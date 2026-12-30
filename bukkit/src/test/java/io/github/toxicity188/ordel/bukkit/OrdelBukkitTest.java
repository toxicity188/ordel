/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.bukkit;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import io.github.toxicity188.ordel.bukkit.command.VanillaCommandWrapper;
import io.github.toxicity188.ordel.engine.OrdelArgument;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import org.bukkit.Server;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrdelBukkitTest {
    interface TestServer extends Server {}

    @Test
    void nativeWrapperRequestsSuggestionsOnceAndMapsTheSender() throws Exception {
        var player = mock(Player.class);
        when(player.hasPermission(anyString())).thenReturn(true);
        var source = VanillaCommandWrapper.getListener(player);
        var ordel = OrdelBukkit.builder(mock(BukkitAudiences.class)).build();
        ordel.register("tools", root -> root.pagedHelp("h").command("use").required("item", StringArgumentType.string())
            .suggests(OrdelArgument.strings(context -> List.of("stone"))).executes(context -> 1));
        var commands = BukkitBrigadierBridge.create(mock(TestServer.class), ordel.engine().rootNodes());
        var dispatcher = ((VanillaCommandWrapper) commands.wrappers().get("tools")).dispatcher;
        var root = dispatcher.getRoot().getChild("tools");
        assertTrue(root.getChildren().stream()
            .noneMatch(node -> node instanceof ArgumentCommandNode<?, ?> arg && arg.getCustomSuggestions() != null));
        var input = "tools use st";
        var parsed = dispatcher.parse(input, source);
        var parent = parsed.getContext().findSuggestionContext(input.length()).parent;
        assertEquals(1, parent.getChildren().stream()
            .filter(node -> node instanceof ArgumentCommandNode<?, ?> arg && arg.getCustomSuggestions() != null)
            .count());
        var suggestions = dispatcher.getCompletionSuggestions(parsed).get(5, TimeUnit.SECONDS).getList();
        assertEquals("stone", suggestions.getFirst().getText());
        when(player.hasPermission(anyString())).thenReturn(false);
        assertTrue(dispatcher.getCompletionSuggestions(parsed).get(5, TimeUnit.SECONDS).isEmpty());
    }

    @Test
    void deliveryUsesPlatformAudienceAndLiveBukkitPermissions() throws Exception {
        var player = mock(Player.class);
        var console = mock(ConsoleCommandSender.class);
        var audience = mock(Audience.class);
        var audiences = mock(BukkitAudiences.class);
        when(audiences.sender(player)).thenReturn(audience);
        when(player.getLocale()).thenReturn("ko_kr");
        var ordel = OrdelBukkit.builder(audiences).build();
        var english = ordel.messages().render("errors.execution", console);
        var korean = ordel.messages().render("errors.execution", player);
        assertNotEquals(english, korean);
        ordel.messages().send("errors.execution", player);
        verify(audience).sendMessage(korean);
        var command = ordel.register("sample", root -> root.executes(context -> 1));
        assertFalse(command.canExecute(player));
        when(player.hasPermission("sample")).thenReturn(true);
        assertTrue(command.canExecute(player));
    }
}
