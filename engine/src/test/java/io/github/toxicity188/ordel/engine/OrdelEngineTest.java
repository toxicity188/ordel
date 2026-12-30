/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.engine;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class OrdelEngineTest {
    @Test
    void onlyExplicitProvidersOverrideNativeCompletion() throws Exception {
        var engine = new OrdelEngine<String>((s, key) -> true, (s, r) -> true, r -> fail(), error -> fail());
        var parser = IntegerArgumentType.integer();
        var number = OrdelArgument.resolved("number", parser, (context, name) ->
            "value-" + context.getArgument(name, Integer.class));
        var pending = new CompletableFuture<Suggestions>();
        engine.register("tools", root -> root.aliases("t").argument(number)
            .optional("mode", StringArgumentType.word()).suggests((context, builder) -> {
                var offset = builder.createOffset(builder.getStart() + 1);
                var value = number.get(context);
                return pending.thenApply(ignored -> offset.suggest(value, () -> "hint").build());
            }).executes(context -> 1));
        var first = (ArgumentCommandNode<?, ?>) engine.rootNodes().getFirst().getChild("number");
        assertSame(parser, first.getType());
        assertNull(first.getCustomSuggestions());
        assertEquals(1, first.getChildren().size());
        var a = engine.suggest("sender", "t 12 x");
        var b = engine.suggest("sender", "tools 34 y");
        assertFalse(a.isDone());
        assertFalse(b.isDone());
        pending.complete(Suggestions.empty().join());
        var suggestion = a.get(2, TimeUnit.SECONDS).getList().getFirst();
        assertEquals(6, suggestion.getRange().getStart());
        assertEquals("value-12", suggestion.getText());
        assertEquals("hint", suggestion.getTooltip().getString());
        assertEquals("value-34", b.get(2, TimeUnit.SECONDS).getList().getFirst().getText());
    }

    private static OrdelEngine<String> itemActionEngine() {
        var engine = new OrdelEngine<String>((s, key) -> true, (s, r) -> true, r -> fail(), error -> fail());
        engine.register("tools", root -> root.aliases("t").command("use")
            .required("item", StringArgumentType.string())
            .suggests(OrdelArgument.strings(c -> List.of("two words")))
            .required("action", StringArgumentType.string())
            .suggests(OrdelArgument.strings(c -> List.of(c.getArgument("item", String.class) + "-action")))
            .executes(c -> fail()));
        return engine;
    }

    @Test
    void trailingSpaceCompletesNextArgumentInsteadOfGreedyErrorRoute() throws Exception {
        var engine = itemActionEngine();
        for (var input : List.of("t use item ", "tools use \"two words\" ")) {
            var result = engine.suggest("user", input).get(2, TimeUnit.SECONDS);
            assertEquals(input.length(), result.getRange().getStart());
            assertEquals(1, result.getList().size());
        }
    }

    @Test
    void namespacedAliasKeepsTheOriginalSuggestionOffset() throws Exception {
        var engine = itemActionEngine();
        var host = new CommandDispatcher<String>();
        var alias = LiteralArgumentBuilder.<String>literal("plugin:t").build();
        engine.rootNodes().getFirst().getChildren().forEach(alias::addChild);
        host.getRoot().addChild(alias);
        var input = new StringReader("/plugin:t use item ");
        input.skip();
        var suggestions = host.getCompletionSuggestions(host.parse(input, "user")).get(2, TimeUnit.SECONDS);
        assertEquals(input.getTotalLength(), suggestions.getRange().getStart());
        assertEquals("item-action", suggestions.getList().getFirst().getText());
    }

    @Test
    void mappedSourcesKeepTypedArgumentsAndQuotedSuggestions() throws Exception {
        var engine = new OrdelEngine<String>((s, key) -> true, (s, r) -> true, r -> fail(), error -> assertNull(error.cause()));
        var seen = new ArrayList<String>();
        engine.register("run", root -> root.required("name", StringArgumentType.string())
            .suggests(OrdelArgument.strings(c -> List.of("two words", "single")))
            .optional("mode", StringArgumentType.word()).executesMapped(String::length, (length, context) -> {
                var mode = OrdelArgument.getOrNull(context, "mode", String.class);
                var value = mode == null ? null : OrdelArgument.enumValue(context, "mode", Thread.State.class);
                seen.add(length + ":" + context.getArgument("name", String.class) + ":" + value);
            }).aliases("r"));
        assertEquals("\"two words\"", engine.suggest("user", "run tw").get(2, TimeUnit.SECONDS).getList().getFirst().getText());
        assertEquals(1, engine.execute("user", "run \"two words\""));
        assertEquals(1, engine.execute("user", "r single rUnNaBle"));
        assertEquals(0, engine.execute("user", "run single nope"));
        assertEquals(List.of("4:two words:null", "4:single:RUNNABLE"), seen);
    }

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
