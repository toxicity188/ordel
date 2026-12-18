/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.bukkit;

import org.bukkit.entity.Player;
import org.bukkit.command.ConsoleCommandSender;

import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BukkitOrdelTest {
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"true,true,true", "false,true,true", "false,true,false", "false,false,true"})
    void nativeCompletionCapabilities(boolean brigadier, boolean asynchronous, boolean enabled) {
        var manager = mock(org.incendo.cloud.paper.LegacyPaperCommandManager.class);
        BukkitOrdel.configureCompletions(manager, brigadier, enabled && asynchronous);
        verify(manager, times(brigadier ? 1 : 0)).registerBrigadier();
        verify(manager, times(!brigadier && asynchronous && enabled ? 1 : 0)).registerAsynchronousCompletions();
    }
    @Test
    void nativeLocaleAndDelivery() throws Exception {
        var player = mock(Player.class);
        var console = mock(ConsoleCommandSender.class);
        when(player.locale()).thenReturn(Locale.KOREA);
        var engine = BukkitOrdel.builder(mock()).build();
        var english = engine.messages().render("errors.execution", console);
        var korean = engine.messages().render("errors.execution", player);
        assertNotEquals(english, korean);
        engine.messages().send("errors.execution", player);
        verify(player).sendMessage(korean);
    }
}
