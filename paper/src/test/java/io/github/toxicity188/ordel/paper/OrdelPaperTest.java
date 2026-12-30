/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.paper;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrdelPaperTest {
    @Test
    void usesTheNativeAudienceAndPlayerLocale() throws IOException {
        var player = mock(Player.class);
        when(player.locale()).thenReturn(Locale.KOREA, Locale.ENGLISH);
        var console = mock(ConsoleCommandSender.class);
        var messages = OrdelPaper.builder().build().messages();
        var english = messages.render("errors.execution", console);
        assertNotEquals(english, messages.render("errors.execution", player));
        messages.send("errors.execution", player);
        verify(player).sendMessage(english);
    }

    @Test
    void preservesArgumentsPermissionsAndHiddenSuggestions() throws Exception {
        var player = mock(Player.class);
        var source = mock(CommandSourceStack.class);
        when(source.getSender()).thenReturn(player);
        when(player.hasPermission(anyString())).thenReturn(true);
        var ordel = OrdelPaper.builder().build();
        ordel.register("test", root -> {
            root.aliases("t");
            root.command("play").permission("custom.play").required("amount", IntegerArgumentType.integer(1))
                .executes(context -> {
                    assertSame(player, context.getSource());
                    return IntegerArgumentType.getInteger(context, "amount");
                });
            root.command("playtest").hidden().executes(context -> 1);
        });
        var tree = new PaperCommandTree();
        var dispatcher = new CommandDispatcher<CommandSourceStack>();
        ordel.engine().rootNodes().forEach(node -> dispatcher.getRoot().addChild(tree.literal(node)));
        assertEquals(5, dispatcher.execute("t play 5", source));
        assertEquals(0, dispatcher.execute("t play", source));
        verify(player).sendMessage(any(Component.class));
        assertEquals(1, dispatcher.getCompletionSuggestions(dispatcher.parse("t ", source)).join().getList().size());
        when(player.hasPermission("custom.play")).thenReturn(false);
        assertTrue(dispatcher.getCompletionSuggestions(dispatcher.parse("t ", source)).join().getList().isEmpty());
    }
}
