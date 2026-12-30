/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.argument;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class OrdelBukkitArgumentsTest {
    @Test
    void comparesMinecraftReleasesWithoutBukkitRevisionsOrPaperBuilds() {
        var last = MinecraftVersion.V1_21_11;
        assertTrue(MinecraftVersion.parse("1.21.9-R0.1-SNAPSHOT").compareTo(last) < 0);
        assertEquals(0, MinecraftVersion.parse("1.21.11-R0.2-SNAPSHOT").compareTo(last));
        assertTrue(MinecraftVersion.parse("1.21.12").compareTo(last) > 0);
        assertTrue(MinecraftVersion.parse("26.1").compareTo(last) > 0);
        assertEquals(MinecraftVersion.parse("26.1.0"), MinecraftVersion.parse("26.1.build.42-stable"));
        assertEquals(new MinecraftVersion(26, 1, 2), MinecraftVersion.parse("26.1.2.build.74-stable"));
        assertThrows(IllegalArgumentException.class, () -> MinecraftVersion.parse("1.21.invalid"));
    }

    @Test
    void keepsParsedArgumentsAndTheNativeSourcePerRegistration() throws Exception {
        var sender = mock(CommandSender.class);
        var value = BukkitArgumentBindings.argument("value", () -> new BukkitArgumentBindings.Binding<>(
            IntegerArgumentType.integer(), (context, name) -> context.getSource() + ":" + context.getArgument(name, Integer.class)));
        for (int i = 0; i < 2; i++) {
            var bindings = new BukkitArgumentBindings();
            var dispatcher = new CommandDispatcher<String>();
            var type = bindings.bind(value.name(), value.type());
            dispatcher.register(LiteralArgumentBuilder.<String>literal("test")
                .then(RequiredArgumentBuilder.argument(value.name(), type)));
            var parsed = dispatcher.parse("test 42", "native").getContext().build("test 42");
            var context = bindings.context(parsed, sender);
            assertSame(sender, context.getSource());
            assertEquals("native:42", value.get(context));
            assertEquals(42, context.getArgument("value", Integer.class));
            assertSame(parsed.getNodes().getLast().getRange(), context.getNodes().getLast().getRange());
            assertEquals("native:42", value.get(context.copyFor(mock(CommandSender.class))));
        }
    }

    @Test
    void nativeDeclarationsNeverFallBackToStringParsing() {
        var type = OrdelBukkitArguments.vec3("at").type();
        assertThrows(IllegalStateException.class, () -> type.parse(new StringReader("~ ~ ~")));
    }
}
