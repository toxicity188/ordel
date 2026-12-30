/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.velocity;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.velocitypowered.api.command.BrigadierCommand;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.ConsoleCommandSource;
import com.velocitypowered.api.proxy.Player;
import io.github.toxicity188.ordel.engine.OrdelArgument;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrdelVelocityTest {
    @Test
    void registeredCommandRequestsSuggestionsOnceAndRechecksAccess() throws Exception {
        var source = mock(Player.class);
        when(source.hasPermission(anyString())).thenReturn(true);
        var manager = mock(CommandManager.class);
        var builder = mock(CommandMeta.Builder.class, RETURNS_SELF);
        var meta = mock(CommandMeta.class);
        when(manager.metaBuilder(any(BrigadierCommand.class))).thenReturn(builder);
        when(builder.build()).thenReturn(meta);
        when(meta.getAliases()).thenReturn(List.of("tools"));
        var ordel = OrdelVelocity.builder().build();
        ordel.register("tools", root -> root.command("use").required("item", StringArgumentType.string())
            .suggests(OrdelArgument.strings(_ -> List.of("stone"))).executes(_ -> 1));
        try (var _ = OrdelVelocity.register(this, manager, ordel)) {
            var registered = ArgumentCaptor.forClass(BrigadierCommand.class);
            verify(manager).register(eq(meta), registered.capture());
            var dispatcher = new CommandDispatcher<CommandSource>();
            dispatcher.getRoot().addChild(registered.getValue().getNode());
            var input = "tools use ";
            var direct = ordel.engine().suggest(source, input).get(5, TimeUnit.SECONDS);
            assertEquals("stone", direct.getList().getFirst().getText());
            var parsed = dispatcher.parse(input, source);
            var parent = parsed.getContext().findSuggestionContext(input.length()).parent;
            assertEquals(1, parent.getChildren().stream()
                .filter(node -> node instanceof ArgumentCommandNode<?, ?> arg && arg.getCustomSuggestions() != null)
                .count());
            var suggestions = dispatcher.getCompletionSuggestions(parsed).get(5, TimeUnit.SECONDS).getList();
            assertEquals("stone", suggestions.getFirst().getText());
            when(source.hasPermission(anyString())).thenReturn(false);
            assertTrue(dispatcher.getCompletionSuggestions(parsed).get(5, TimeUnit.SECONDS).isEmpty());
        }
    }

    @Test
    void nativeLocaleAndDelivery() throws Exception {
        var player = mock(Player.class);
        var console = mock(ConsoleCommandSource.class);
        when(player.getEffectiveLocale()).thenReturn(Locale.KOREA);
        var engine = OrdelVelocity.builder().build();
        var english = engine.messages().render("errors.execution", console);
        var korean = engine.messages().render("errors.execution", player);
        assertNotEquals(english, korean);
        engine.messages().send("errors.execution", player);
        verify(player).sendMessage(korean);
        when(player.getEffectiveLocale()).thenReturn(null);
        assertEquals(english, engine.messages().render("errors.execution", player));
    }
}
