/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.paper;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.toxicity188.ordel.engine.OrdelArgument;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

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
    void pageStaysLocalAndDynamicArgumentRequestsSuggestionsOnce() throws Exception {
        var source = mock(CommandSourceStack.class);
        var player = mock(Player.class);
        when(source.getSender()).thenReturn(player);
        when(player.hasPermission(anyString())).thenReturn(true);
        var ordel = OrdelPaper.builder().build();
        ordel.register("tools", root -> {
            root.aliases("t").pagedHelp("h");
            root.command("use").required("item", StringArgumentType.string())
                .suggests(OrdelArgument.strings(context -> List.of("stone"))).executes(context -> 1);
        });
        var tree = new PaperCommandTree();
        var dispatcher = new CommandDispatcher<CommandSourceStack>();
        ordel.engine().rootNodes().forEach(node -> dispatcher.getRoot().addChild(tree.literal(node)));
        for (var input : List.of("t u", "tools use st")) {
            var parsed = dispatcher.parse(input, source);
            var parent = parsed.getContext().findSuggestionContext(input.length()).parent;
            assertEquals(input.equals("t u") ? 0 : 1, parent.getChildren().stream()
                .filter(node -> node instanceof ArgumentCommandNode<?, ?> arg && arg.getCustomSuggestions() != null)
                .count(), input);
            var suggestions = dispatcher.getCompletionSuggestions(parsed).get(2, TimeUnit.SECONDS).getList();
            assertEquals(input.equals("t u") ? "use" : "stone", suggestions.getFirst().getText());
        }
    }

    @Test
    void clientUsageOmitsFallbackAndListsOnlyAccessibleDirectPages() throws IOException {
        var player = mock(Player.class);
        when(player.hasPermission(anyString())).thenReturn(true);
        var source = mock(CommandSourceStack.class);
        when(source.getSender()).thenReturn(player);
        var ordel = OrdelPaper.builder().pageSize(1).helpHeader((page, lines) -> fail("Rendered help")).build();
        ordel.register("tools", root -> {
            root.aliases("t").pagedHelp("h");
            root.command("show").required("page", StringArgumentType.word()).executes(context -> 1);
            root.command("other").permission("extra").executes(context -> 1);
            root.command("secret").hidden().executes(context -> 1);
        });
        var server = ordel.engine().rootNodes().getFirst();
        var dispatcher = new CommandDispatcher<CommandSourceStack>();
        var client = new PaperCommandTree().literal(server);
        dispatcher.getRoot().addChild(client);
        PaperCommandTree.prepareClient(client, "tools", ordel, player);
        assertTrue(dispatcher.getSmartUsage(client, source).keySet().stream().allMatch(LiteralCommandNode.class::isInstance));
        assertNotNull(client.getChild("1"));
        assertNotNull(client.getChild("2"));
        assertNull(client.getChild("3"));
        assertNotNull(client.getChild("show").getChild("page"));
        assertNotNull(client.getChild("h").getChild("page"));
        assertNull(client.getChild("show").getChild("page").getChild("_invalid"));
        assertNull(server.getChild("_invalid"));
        assertNull(client.getChild("secret"));
        assertNotNull(server.getChild("secret"));
        assertNotNull(server.getChild("page"));

        when(player.hasPermission("extra")).thenReturn(false);
        var alias = new PaperCommandTree().literal(ordel.engine().rootNodes().getLast());
        PaperCommandTree.prepareClient(alias, "t", ordel, player);
        assertNotNull(alias.getChild("1"));
        assertNull(alias.getChild("2"));
        when(player.hasPermission("tools.help")).thenReturn(false);
        var denied = new PaperCommandTree().literal(server);
        PaperCommandTree.prepareClient(denied, "tools", ordel, player);
        assertNull(denied.getChild("1"));
        assertNull(denied.getChild("page"));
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
