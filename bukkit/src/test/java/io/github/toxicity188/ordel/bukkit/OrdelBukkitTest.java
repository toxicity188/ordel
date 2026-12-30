/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.bukkit;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OrdelBukkitTest {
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
