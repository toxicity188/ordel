/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel;

import io.github.toxicity188.lexel.context.Context;
import io.github.toxicity188.ordel.message.MessageType;
import io.github.toxicity188.ordel.sender.SenderAdapter;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.internal.CommandRegistrationHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@org.jetbrains.annotations.NotNullByDefault
class OrdelTest {
    @Test
    void bareGroupHelpUsesConfiguredPageSize() throws Exception {
        var engine = Ordel.builder(manager).senderAdapter(adapter).pageSize(1)
            .lexel(builder -> builder.dictionary(d -> d.put("app.name", "Tools"))).build();
        engine.command("tools").bareHelp().register(root -> {
            root.command("first").build(b -> b.handler(c -> fail()));
            root.command("second").build(b -> b.handler(c -> fail()));
        });
        manager.commandExecutor().executeCommand("console", "tools").get(2, TimeUnit.SECONDS);
        assertEquals(2, engine.help().render("console", "tools", 1).pages());
    }

    @Test
    void preservesCallerHandlersUnlessExplicitlyInstalled() throws Exception {
        var calls = new AtomicInteger();
        manager.exceptionController().registerHandler(org.incendo.cloud.exception.CommandExecutionException.class,
            ctx -> calls.incrementAndGet());
        var engine = Ordel.builder(manager).senderAdapter(adapter).build();
        engine.command("broken").register(root -> root.build(b -> b.handler(c -> { throw new IllegalStateException("fixture"); })));
        manager.commandExecutor().executeCommand("console", "broken").handle((result, error) -> null).get(2, TimeUnit.SECONDS);
        assertEquals(1, calls.get());
        Ordel.builder(manager).senderAdapter(adapter).exceptionHandlers(error -> calls.addAndGet(10)).build();
        manager.commandExecutor().executeCommand("console", "broken").handle((result, error) -> null).get(2, TimeUnit.SECONDS);
        assertEquals(11, calls.get());
        manager.exceptionController().registerHandler(org.incendo.cloud.exception.CommandExecutionException.class,
            ctx -> calls.addAndGet(100));
        manager.commandExecutor().executeCommand("console", "broken").handle((result, error) -> null).get(2, TimeUnit.SECONDS);
        assertEquals(111, calls.get());
    }

    @Test
    void emptyHeaderAndMultilineBodyPreserveComponentEvents() throws Exception {
        String defaults;
        try (var input = Ordel.class.getResourceAsStream("lang.yml")) {
            defaults = new String(java.util.Objects.requireNonNull(input).readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)
                .replace("messages: {}", "messages:\n  result: '[context:body]<newline>Second line'");
        }
        var engine = Ordel.builder(manager).senderAdapter(adapter).disableHeader(MessageType.WARN)
            .defaults(new java.io.ByteArrayInputStream(defaults.getBytes(java.nio.charset.StandardCharsets.UTF_8))).build();
        var body = Component.text("action").hoverEvent(Component.text("hint"))
            .clickEvent(net.kyori.adventure.text.event.ClickEvent.suggestCommand("/test"));
        var context = Context.builder().put("body", body).build();
        var typed = engine.messages().render(MessageType.INFO, "messages.result", "console", context);
        var raw = engine.messages().render("messages.result", "console", context);
        assertEquals(1, flatten(typed).chars().filter(ch -> ch == '!').count());
        assertEquals(raw, typed.children().getLast());
        assertTrue(hasHover(raw));
        assertEquals(raw, engine.messages().render(MessageType.WARN, "messages.result", "console", context));
    }
    @Test
    void invalidSenderSyntaxAndPermissionUseOuterHeaderOnly() throws Exception {
        var output = new java.util.ArrayList<Component>();
        var manager = new CommandManager<CharSequence>(ExecutionCoordinator.simpleCoordinator(),
            CommandRegistrationHandler.nullCommandRegistrationHandler()) {
            @Override public boolean hasPermission(CharSequence sender, String permission) { return !permission.endsWith("private"); }
        };
        var engine = Ordel.builder(manager).senderAdapter(new SenderAdapter<>() {
            public Audience audience(CharSequence sender) { return new Audience() {
                @Override public void sendMessage(Component message) { output.add(message); }
            }; }
            public Locale locale(CharSequence sender) { return Locale.KOREA; }
            public boolean isPlayer(CharSequence sender) { return false; }
        }).exceptionHandlers(org.junit.jupiter.api.Assertions::fail).build();
        engine.command("sample").register(root -> {
            root.command("private").build(b -> b.handler(c -> fail()));
            root.command("typed").build(b -> b.senderType(StringBuilder.class).handler(c -> fail()));
            root.command("number").build(b -> b.required("id", org.incendo.cloud.parser.standard.IntegerParser.integerParser()).handler(c -> fail()));
        });
        assertEquals(3, engine.help().render("console", "sample", 1).lines().size());
        for (String input : java.util.List.of("sample private", "sample typed", "sample number")) {
            output.clear();
            manager.commandExecutor().executeCommand("console", input).handle((v, e) -> null).get(2, TimeUnit.SECONDS);
            assertEquals(1, output.size(), input);
            var text = flatten(output.getFirst());
            assertEquals(1, text.chars().filter(ch -> ch == '!').count(), input);
            assertFalse(text.contains("private"), input);
        }
    }
    @Test
    void rawFlagAndSuggestionProviderRemainCloudOwned() throws Exception {
        var engine = Ordel.builder(manager).senderAdapter(adapter).build();
        var calls = new AtomicInteger();
        var executed = new java.util.concurrent.atomic.AtomicBoolean();
        var flag = manager.flagBuilder("verbose").withAliases("v").build();
        engine.command("lookup").register(root -> root.build(b -> b
            .required("name", org.incendo.cloud.parser.standard.StringParser.stringParser(),
                org.incendo.cloud.suggestion.SuggestionProvider.blockingStrings((context, input) -> {
                    calls.incrementAndGet();
                    return java.util.List.of("stone");
                }))
            .flag(flag).handler(c -> executed.set(c.flags().contains(flag)))));
        String row = flatten(engine.help().render("console", "lookup", 1).lines().get(1));
        assertTrue(row.contains("--verbose"));
        assertEquals(0, calls.get());
        manager.suggestionFactory().suggest("console", "lookup ").get(2, TimeUnit.SECONDS);
        assertTrue(calls.get() > 0);
        manager.commandExecutor().executeCommand("console", "lookup stone --verbose").get(2, TimeUnit.SECONDS);
        assertTrue(executed.get());
    }
    @Test
    void versionUpdatePreservesUserTextAndAddsDefaults(@TempDir Path directory) throws Exception {
        var path = directory.resolve("lang.yml");
        var original = Ordel.builder(manager).senderAdapter(adapter).language(path).build();
        String bundled = Files.readString(path);
        Files.writeString(path, bundled.replace("Command failed.", "Custom text."));
        var updated = bundled.replace("config-version: 1", "config-version: 2")
            .replace("messages: {}", "messages:\n  # Added in version two\n  new-key: New message.");
        var stream = new java.io.ByteArrayInputStream(updated.getBytes(java.nio.charset.StandardCharsets.UTF_8)) {
            @Override public void close() { fail("Caller owns this stream"); }
        };
        var second = Ordel.builder(manager).senderAdapter(adapter).language(path).defaults(stream).build();
        assertTrue(flatten(second.messages().render("errors.execution", "console")).contains("Custom text."));
        assertEquals("New message.", flatten(second.messages().render("messages.new-key", "console")));
        assertTrue(Files.readString(path).contains("Added in version two"));
        assertFalse(original.messages().find("messages.new-key", "console", Context.empty()).isPresent());
        Files.writeString(path, "dictionary: [unterminated");
        assertThrows(RuntimeException.class, second::reloadLanguage);
        assertEquals("dictionary: [unterminated", Files.readString(path));
        assertEquals("New message.", flatten(second.messages().render("messages.new-key", "console")));
    }
    @Test
    void externalScopeCompoundPermissionsAndSearch() throws Exception {
        var permission = org.incendo.cloud.permission.Permission.allOf(
            org.incendo.cloud.permission.Permission.of("read"), org.incendo.cloud.permission.Permission.of("root.private"));
        var engine = Ordel.builder(manager).senderAdapter(adapter).build();
        engine.command("root").helpAlias().register(root -> {
            root.command("open").aliases("visible").build(b -> b.handler(c -> {}));
            root.command("restricted").permission(permission).build(b -> b.handler(c -> fail()));
            root.group("internal").command("secret").hidden().build(b -> b.handler(c -> fail()));
        });
        var outside = manager.commandBuilder("external").handler(c -> {}).build();
        manager.command(outside);
        assertEquals(2, engine.help().render("console", "external", 1).lines().size());
        engine.help().include(outside);
        assertEquals(3, engine.help().render("console", "external", 1).lines().size());
        assertEquals(3, engine.help().render("console", "root", 1).lines().size());
        assertEquals(2, engine.help().search("console", "root", "restricted", 1).lines().size());
        assertEquals(3, engine.help().search("console", "root", "visible", 1).lines().size());
        manager.commandExecutor().executeCommand("console", "root h search visible").get(2, TimeUnit.SECONDS);
    }

    @Test
    void concurrentReloadPreservesRenderingSession(@TempDir Path directory) throws Exception {
        var path = directory.resolve("lang.yml");
        var engine = Ordel.builder(manager).senderAdapter(adapter).language(path).build();
        var old = engine.messages().session("console");
        var expected = old.render(MessageType.ERROR, "errors.execution", Context.empty());
        var latch = new java.util.concurrent.CountDownLatch(1);
        var result = java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            try { assertTrue(latch.await(4, TimeUnit.SECONDS)); }
            catch (InterruptedException e) { throw new AssertionError(e); }
            return old.render(MessageType.ERROR, "errors.execution", Context.empty());
        });
        try {
            Files.writeString(path, Files.readString(path).replace("Command failed.", "After reload.")
                .replace("<red>!</red>", "<red>New header</red>"));
            engine.reloadLanguage();
        } finally { latch.countDown(); }
        assertEquals(expected, result.get(5, TimeUnit.SECONDS));
        assertNotEquals(expected, engine.messages().render(MessageType.ERROR, "errors.execution", "console"));
    }
    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({"0,1", "1,1", "5,1", "10,2"})
    void paginationAfterVisibility(int count, int expected) throws Exception {
        var engine = Ordel.builder(manager).senderAdapter(adapter).build();
        engine.command("sample").register(root -> {
            root.command("secret").hidden().build(b -> b.handler(c -> fail()));
            root.command("restricted").build(b -> b.permission("sample.private").handler(c -> fail()));
            for (int i = 0; i < count; i++) root.command("item" + i).build(b -> b.handler(c -> fail()));
        });
        var page = engine.help().render("console", "sample", Integer.MAX_VALUE);
        assertEquals(expected, page.page());
        assertEquals(expected, page.pages());
        assertEquals(2 + Math.min(count, 5), page.lines().size());
    }

    @Test
    void argumentsKeepHoverAndStopSuggestionAtVariable() throws Exception {
        var engine = Ordel.builder(manager).senderAdapter(adapter).build();
        var calls = new AtomicInteger();
        engine.command("run").register(root -> root.command("task").build(b -> b
            .required("id", org.incendo.cloud.parser.standard.IntegerParser.integerParser())
            .literal("end").optional("value", org.incendo.cloud.parser.standard.IntegerParser.integerParser(),
                org.incendo.cloud.component.DefaultValue.dynamic(c -> calls.incrementAndGet()))
            .handler(c -> calls.incrementAndGet())));
        var row = engine.help().render("console", "run", 1).lines().get(1);
        assertEquals(net.kyori.adventure.text.event.ClickEvent.suggestCommand("/run task "), row.clickEvent());
        assertTrue(hasHover(row));
        assertEquals(0, calls.get());
    }

    private static boolean hasHover(Component component) {
        return component.hoverEvent() != null || component.children().stream().anyMatch(OrdelTest::hasHover);
    }

    @Test
    void customParserCaptionIsLocalizedInsideOneErrorHeader(@TempDir Path directory) throws Exception {
        var path = directory.resolve("lang.yml");
        var output = new java.util.ArrayList<Component>();
        var engine = Ordel.builder(manager).senderAdapter(new SenderAdapter<>() {
            public Audience audience(String sender) {
                return new Audience() {
                    @Override
                    public void sendMessage(Component message) {
                        output.add(message);
                    }
                };
            }

            public Locale locale(String sender) {
                return Locale.KOREA;
            }

            public boolean isPlayer(String sender) {
                return false;
            }
        }).language(path).exceptionHandlers(org.junit.jupiter.api.Assertions::fail).build();
        Files.writeString(path, Files.readString(path).replace("captions:", "captions:\n  custom.input: 'Marker [context:input]'"));
        engine.reloadLanguage();
        var caption = org.incendo.cloud.caption.Caption.of("custom.input");
        manager.captionRegistry().registerProvider((key, sender) -> key.equals(caption) ? "Original {input}" : null);
        var parser = org.incendo.cloud.parser.ParserDescriptor.<String, String>of((context, input) ->
            org.incendo.cloud.parser.ArgumentParseResult.failure(new org.incendo.cloud.exception.parsing.ParserException(
                OrdelTest.class, context, caption, org.incendo.cloud.caption.CaptionVariable.of("input", input.readString())) {
            }), String.class);
        engine.command("sample").register(root -> root.build(b -> b.required("value", parser).handler(c -> fail())));
        manager.commandExecutor().executeCommand("console", "sample <red>literal").handle((value, ex) -> null).get(2, TimeUnit.SECONDS);
        assertEquals(1, output.size());
        assertTrue(flatten(output.getFirst()).contains("Marker <red>literal"));
        assertEquals(1, flatten(output.getFirst()).chars().filter(ch -> ch == '!').count());
    }

    private static String flatten(Component component) {
        var text = new StringBuilder(component instanceof net.kyori.adventure.text.TextComponent value ? value.content() : "");
        component.children().forEach(child -> text.append(flatten(child)));
        return text.toString();
    }

    @Test
    void executionFailureIsLoggedAndDeliveredOnce() throws Exception {
        var output = new java.util.ArrayList<Component>();
        var cause = new IllegalStateException("private test detail");
        var logged = new java.util.concurrent.atomic.AtomicReference<@org.jetbrains.annotations.Nullable Throwable>();
        var engine = Ordel.builder(manager).senderAdapter(new SenderAdapter<>() {
            public Audience audience(String sender) {
                return new Audience() {
                    @Override
                    public void sendMessage(Component message) {
                        output.add(message);
                    }
                };
            }

            public Locale locale(String sender) {
                return Locale.KOREA;
            }

            public boolean isPlayer(String sender) {
                return false;
            }
        }).exceptionHandlers(logged::set).build();
        engine.command("sample").register(root -> root.build(b -> b.handler(c -> {
            throw cause;
        })));
        manager.commandExecutor().executeCommand("console", "sample").handle((result, ex) -> null).get(2, TimeUnit.SECONDS);
        assertSame(cause, logged.get());
        assertEquals(java.util.List.of(engine.messages().render(MessageType.ERROR, "errors.execution", "console")), output);
    }

    final CommandManager<String> manager = new CommandManager<>(ExecutionCoordinator.simpleCoordinator(),
        CommandRegistrationHandler.nullCommandRegistrationHandler()) {
        @Override
        public boolean hasPermission(String sender, String permission) {
            return !permission.endsWith("private");
        }
    };
    final SenderAdapter<String> adapter = new SenderAdapter<>() {
        public Audience audience(String sender) {
            return Audience.empty();
        }

        public @org.jetbrains.annotations.Nullable Locale locale(String sender) {
            return null;
        }

        public boolean isPlayer(String sender) {
            return false;
        }
    };

    @Test
    void nestedAliasExecutionAndVisiblePages() throws Exception {
        var engine = Ordel.builder(manager).senderAdapter(adapter).build();
        var count = new AtomicInteger();
        engine.command("root").aliases("r").autoHelp().register(root -> {
            var group = root.group("group").aliases("g");
            for (int i = 0; i < 10; i++)
                group.command("entry" + i).build(b -> b.handler(c -> count.incrementAndGet()));
            group.command("private").build(b -> b.handler(c -> fail()));
        });
        manager.commandExecutor().executeCommand("console", "r g entry3").get(2, TimeUnit.SECONDS);
        var page = engine.help().render("console", "r g", 30);
        assertEquals(2, page.pages());
        assertEquals(2, page.page());
        assertEquals(7, page.lines().size());
        assertEquals(net.kyori.adventure.text.event.ClickEvent.suggestCommand("/root group entry5"), page.lines().get(1).clickEvent());
        assertEquals(1, count.get());
    }

    @Test
    void collisionPrecedesCloudMutation() throws Exception {
        var engine = Ordel.builder(manager).senderAdapter(adapter).build();
        assertThrows(IllegalArgumentException.class, () -> engine.command("root").autoHelp().register(root -> root.command("other").aliases("help")));
        assertTrue(manager.commands().isEmpty());
    }

    @Test
    void localeAndHeaderStayTogetherAcrossReload(@TempDir Path directory) throws Exception {
        var samples = new AtomicInteger();
        var localized = new SenderAdapter<String>() {
            public Audience audience(String sender) {
                return Audience.empty();
            }

            public @org.jetbrains.annotations.Nullable Locale locale(String sender) {
                samples.incrementAndGet();
                return Locale.forLanguageTag(sender);
            }

            public boolean isPlayer(String sender) {
                return false;
            }
        };
        var path = directory.resolve("lang.yml");
        var engine = Ordel.builder(manager).senderAdapter(localized).language(path)
            .disableHeader(MessageType.WARN).header(MessageType.INFO, "header.error").build();
        String original = Files.readString(path);
        String expanded = original + "\napp:\n  label: {value: Default, lang: {ko: {value: Korean}, ko_kr: {value: Exact}}}\n";
        Files.writeString(path, expanded);
        engine.reloadLanguage();
        var messages = engine.messages();
        var captured = messages.session("ko-KR");
        var before = captured.render(MessageType.INFO, "app.label", Context.empty());
        assertEquals(1, samples.get());
        assertEquals(messages.render(MessageType.ERROR, "app.label", "ko-KR"), before);
        assertNotEquals(messages.render("app.label", "ko-KR"), messages.render("app.label", "ko-KP"));
        assertNotEquals(messages.render("app.label", "ko-KP"), messages.render("app.label", "en-US"));
        assertEquals(messages.render("app.label", "ko-KR"), messages.render(MessageType.WARN, "app.label", "ko-KR"));
        Files.writeString(path, expanded.replace("Exact", "Updated").replace("<red>!</red>", "<red>NEW</red>"));
        engine.reloadLanguage();
        assertEquals(before, captured.render(MessageType.INFO, "app.label", Context.empty()));
        assertNotEquals(before, messages.render(MessageType.INFO, "app.label", "ko-KR"));
    }

    @Test
    void reloadRetainsSnapshotAndFile(@TempDir Path directory) throws Exception {
        var path = directory.resolve("plugins/OrdelTest/lang.yml");
        var engine = Ordel.builder(manager).senderAdapter(adapter).language(path).build();
        var messages = engine.messages();
        var raw = messages.render("errors.execution", "console");
        assertEquals(raw, messages.render(MessageType.RAW, "errors.execution", "console"));
        assertNotEquals(raw, messages.render(MessageType.ERROR, "errors.execution", "console"));
        var session = messages.session("console");
        var invalid = Files.readString(path).replace("header.error:", "removed:");
        Files.writeString(path, invalid);
        assertThrows(RuntimeException.class, engine::reloadLanguage);
        assertEquals(invalid, Files.readString(path));
        assertEquals(raw, messages.render("errors.execution", "console"));
        var click = Component.text("example").clickEvent(net.kyori.adventure.text.event.ClickEvent.suggestCommand("/example"));
        assertEquals(click, session.decorate(MessageType.INFO, click, Context.empty()).children().getLast());
    }
}
