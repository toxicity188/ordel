/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.engine;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class OrdelEngineTest {
    @Test
    void senderNarrowingAndStaticDefaultSurviveSameNamedLiteral() {
        var errors = new ArrayList<OrdelEngine.Failure<CharSequence>>();
        var engine = new OrdelEngine<CharSequence>((sender, permission) -> true, (s, command) -> true,
            route -> fail(), errors::add);
        var key = OrdelArgument.of("amount", IntegerArgumentType.integer(1, 4), Integer.class).optional(3);
        var count = new AtomicInteger();
        engine.register("amount", root -> root.argument(key).executes(StringBuilder.class, (sender, context) -> {
            sender.append("called");
            count.set(key.get(context));
        }));
        var player = new StringBuilder();
        assertEquals(1, engine.execute(player, "amount"));
        assertEquals(3, count.get());
        assertEquals(1, engine.execute(player, "amount 4"));
        assertEquals(4, count.get());
        assertEquals("calledcalled", player.toString());
        assertTrue(engine.rejectDenied("console", "/amount 4"));
        assertFalse(engine.rejectDenied("console", "/external amount"));
        assertEquals(0, engine.execute("console", "amount 3"));
        assertEquals(2, errors.size());
        assertEquals(4, count.get());
    }

    @Test
    void repeatedAliasesAndUnreachableSwitchesFailBeforeMutation() {
        var engine = new OrdelEngine<String>((s, permission) -> true, (s, command) -> true,
            route -> fail(), error -> fail());
        assertThrows(IllegalArgumentException.class, () -> engine.register("test", root -> {
            root.command("play").aliases("p").executes(context -> 1);
            root.command("p").executes(context -> 2);
        }));
        assertThrows(IllegalArgumentException.class, () -> engine.register("test", root ->
            root.required("rest", StringArgumentType.greedyString()).flag("quiet").executes(context -> 1)));
        assertThrows(IllegalArgumentException.class, () -> engine.register("test", root ->
            root.displayAs("undeclared").executes(context -> 1)));
        assertTrue(engine.rootNodes().isEmpty());
    }
}
