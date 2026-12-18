/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.velocity;

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ConsoleCommandSource;

import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VelocityOrdelTest {
    @Test
    void nativeLocaleAndDelivery() throws Exception {
        var player = mock(Player.class);
        var console = mock(ConsoleCommandSource.class);
        when(player.getEffectiveLocale()).thenReturn(Locale.KOREA);
        var engine = VelocityOrdel.builder(mock()).build();
        var english = engine.messages().render("errors.execution", console);
        var korean = engine.messages().render("errors.execution", player);
        assertNotEquals(english, korean);
        engine.messages().send("errors.execution", player);
        verify(player).sendMessage(korean);
        when(player.getEffectiveLocale()).thenReturn(null);
        assertEquals(english, engine.messages().render("errors.execution", player));
    }
}
