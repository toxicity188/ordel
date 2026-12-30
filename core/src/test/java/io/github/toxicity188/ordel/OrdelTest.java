/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.toxicity188.lexel.context.Context;
import io.github.toxicity188.ordel.engine.OrdelArgument;
import io.github.toxicity188.ordel.engine.OrdelCommand;
import io.github.toxicity188.ordel.engine.OrdelPermission;
import io.github.toxicity188.ordel.help.OrdelUsageToken;
import io.github.toxicity188.ordel.message.OrdelMessageType;
import io.github.toxicity188.ordel.sender.OrdelSenderAdapter;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.Style;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@org.jetbrains.annotations.NotNullByDefault
class OrdelTest {
    private final List<Component> output = new ArrayList<>();
    private final Set<String> denied = new HashSet<>();
    private final OrdelSenderAdapter<String> adapter = new OrdelSenderAdapter<>() {
        public Audience audience(String sender) {
            return new Audience() {
                @Override
                public void sendMessage(Component message) {
                    output.add(message);
                }
            };
        }

        public Locale locale(String sender) { return sender.equals("ko") ? Locale.KOREA : Locale.ENGLISH; }
        public boolean isPlayer(String sender) { return sender.equals("player"); }
        public boolean hasPermission(String sender, String permission) { return !denied.contains(permission); }
    };

    private static Stream<Component> components(Component component) {
        return Stream.concat(Stream.of(component), component.children().stream().flatMap(OrdelTest::components));
    }

    private static String flatten(Component component) {
        return components(component).filter(TextComponent.class::isInstance).map(TextComponent.class::cast)
            .map(TextComponent::content).collect(java.util.stream.Collectors.joining());
    }

    private static boolean hasHover(Component component) {
        return components(component).anyMatch(c -> c.hoverEvent() != null);
    }

    private static boolean click(Component component, String value) {
        return components(component).anyMatch(c -> Objects.equals(c.clickEvent(), ClickEvent.suggestCommand(value)));
    }

    @Test
    void pagedAliasesUseFilteredPagesAndKeepRowEvents() throws Exception {
        var pages = new ArrayList<List<Component>>();
        var lang = new String(Objects.requireNonNull(Ordel.class.getResourceAsStream("lang.yml")).readAllBytes(),
            java.nio.charset.StandardCharsets.UTF_8).replace("\r", "").replace("help:\n", """
            help:
              first_page: 'Links'
              aliases: '[context:alias_lines]'
              entry_hover: 'Permission: [context:permission]'
              hint: 'Help'
            """);
        var ordel = Ordel.builder(adapter).pageSize(1).showPermissions().canonicalSuggestions()
            .defaults(new java.io.ByteArrayInputStream(lang.getBytes(java.nio.charset.StandardCharsets.UTF_8)))
            .helpHeader((page, lines) -> page == 1 ? List.of(Component.empty(), lines.getLast()) : List.of())
            .helpDelivery((audience, lines) -> pages.add(lines)).build();
        ordel.register("tools", root -> {
            root.aliases("t").pagedHelp("h").displayAs("t");
            root.command("hide").hidden().executes(c -> 1);
            root.command("one").aliases("a").permission("custom").executes(c -> 1);
            root.command("two").executes(c -> 1);
        });
        for (var input : List.of("t", "tools help", "t 2", "t h 2", "t h search two")) {
            assertEquals(1, ordel.engine().execute("console", input));
        }
        assertEquals(5, pages.size());
        assertEquals(pages.get(0), pages.get(1));
        assertEquals(pages.get(2), pages.get(3));
        assertEquals("Links", flatten(pages.getFirst().get(1)));
        var entry = pages.getFirst().get(2);
        assertEquals("/t one ", flatten(entry));
        assertEquals(ClickEvent.suggestCommand("/tools one"), entry.clickEvent());
        assertEquals("Permission: custom", flatten((Component) Objects.requireNonNull(entry.hoverEvent()).value()));
        assertTrue(components(entry).anyMatch(component -> {
            var event = component.hoverEvent();
            return event != null && event.value() instanceof Component hover && flatten(hover).equals("one\na");
        }));
        assertEquals("/t two ", flatten(pages.get(2).getFirst()));
        denied.add("custom");
        assertEquals(1, ordel.help().render("console", "t", 2).pages());
        denied.add("tools.help");
        assertEquals(0, ordel.engine().execute("console", "t 2"));
        assertEquals(0, ordel.engine().execute("console", "t h"));
        assertEquals(5, pages.size());
    }

    @Test
    void nativeDispatcherHandlesMissingAndInvalidArgumentsBeforeHandler() throws Exception {
        var ordel = Ordel.builder(adapter).showPermissions().usageStyle(OrdelUsageToken.REQUIRED, Style.style(NamedTextColor.BLUE))
            .helpFilter((source, route) -> !route.name().equals("filtered")).build();
        var dispatcher = new CommandDispatcher<String>();
        ordel.register("test", root -> {
            root.aliases("t").autoHelp();
            root.command("play").permission("custom.play").required("amount", IntegerArgumentType.integer(1))
                .flag("secret", OrdelPermission.named("private.flag")).executes(context -> fail());
            root.command("playtest").hidden().executes(context -> 9);
            root.command("filtered").required("x", StringArgumentType.word()).executes(context -> fail());
        });
        denied.add("private.flag");
        ordel.engine().rootNodes().forEach(dispatcher.getRoot()::addChild);
        var usage = ordel.help().usage("console", "test play").orElseThrow();
        assertTrue(click(usage, "/test play "));
        assertTrue(components(usage).anyMatch(c -> NamedTextColor.BLUE.equals(c.color()) && c.hoverEvent() != null));
        assertTrue(components(usage).anyMatch(component -> {
            var hover = component.hoverEvent();
            return hover != null && hover.value() instanceof Component text && flatten(text).contains("custom.play");
        }));
        for (var input : List.of("t play", "t play bad", "test play 0", "t play 1 extra")) {
            output.clear();
            assertEquals(0, dispatcher.execute(input, "console"));
            assertEquals(1, output.size());
            assertEquals("[!] Usage: /test play <amount>", flatten(output.getFirst()));
            assertTrue(components(output.getFirst()).anyMatch(usage::equals));
        }
        output.clear();
        assertEquals(9, dispatcher.execute("t playtest", "console"));
        dispatcher.execute("t playtest invalid", "console");
        dispatcher.execute("t filtered", "console");
        dispatcher.execute("t", "console");
        assertEquals(3, output.size());
        for (var error : output) {
            assertEquals("[!] Invalid command. /test help", flatten(error));
            assertTrue(click(error, "/test help"));
        }
        denied.add("custom.play");
        denied.add("test.help");
        output.clear();
        assertEquals(0, ordel.engine().execute("ko", "/t play 2"));
        assertEquals("[!] 잘못된 명령입니다. ", flatten(output.getFirst()));
        assertTrue(ordel.help().usage("console", "t play").isEmpty());
        assertTrue(ordel.engine().suggest("console", "t ").join().getList().isEmpty());
    }

    @Test
    void executionFailureIsLoggedOnceAndLanguageFailuresFallBack(@TempDir Path directory) throws Exception {
        var logs = new ArrayList<Throwable>();
        var file = directory.resolve("lang.yml");
        var ordel = Ordel.builder(adapter).language(file).errorLogger(logs::add).build();
        var cause = new IllegalStateException("sensitive");
        ordel.register("t", root -> root.command("play").required("id", StringArgumentType.word())
            .executes(context -> { throw cause; }));
        Files.writeString(file, Files.readString(file).replace("  syntax:", "  unused:").replace("  execution:", "  other:"));
        ordel.reloadLanguage();
        ordel.engine().execute("console", "t play");
        assertEquals("[!] Usage: /t play <id>", flatten(output.getFirst()));
        ordel.engine().execute("console", "t play x");
        assertEquals(List.of(cause), logs);
        assertEquals(2, output.size());
        assertEquals("[!] Command failed.", flatten(output.getLast()));
        Files.writeString(file, Files.readString(file).replace("  unused:", "  syntax:").replace("[context:syntax]", "[context:syntax"));
        assertThrows(RuntimeException.class, ordel::reloadLanguage);
        ordel.engine().execute("console", "t play");
        assertEquals("[!] Usage: /t play <id>", flatten(output.getLast()));
    }

    @Test
    void localizedFailuresKeepInteractiveComponents(@TempDir Path directory) throws Exception {
        var file = directory.resolve("lang.yml");
        var ordel = Ordel.builder(adapter).language(file).build();
        Files.writeString(file, Files.readString(file)
            .replace("[context:syntax]", "<yellow>[context:syntax]</yellow>")
            .replace("[context:help]", "<yellow>[context:help]</yellow>"));
        ordel.reloadLanguage();
        ordel.register("test", root -> root.autoHelp().command("play")
            .required("id", StringArgumentType.word()).executes(context -> fail()));

        ordel.engine().execute("ko", "test play");
        assertEquals("[!] 사용법: /test play <id>", flatten(output.getFirst()));
        assertTrue(hasHover(output.getFirst()));
        assertTrue(click(output.getFirst(), "/test play "));
        ordel.engine().execute("ko", "test unknown");
        assertEquals("[!] 잘못된 명령입니다. /test help", flatten(output.getLast()));
        assertTrue(click(output.getLast(), "/test help"));
    }

    @Test
    void invalidTranslationCannotRemoveUsageOrTriggerRepeatedDelivery(@TempDir Path directory) throws Exception {
        var file = directory.resolve("lang.yml");
        var logs = new ArrayList<Throwable>();
        var ordel = Ordel.builder(adapter).language(file).errorLogger(logs::add)
            .lexel(builder -> builder.registerPlaceholder("broken", key -> (recipient, context) -> {
                throw new IllegalStateException("private rendering failure");
            })).build();
        ordel.register("test", root -> root.aliases("t").displayAs("t").command("play")
            .required("id", StringArgumentType.word()).executes(context -> fail()));
        var yaml = Files.readString(file);
        for (var value : List.of("<syntax>", "[broken:test]")) {
            Files.writeString(file, yaml.replace("<red>Usage:</red> [context:syntax]", value));
            ordel.reloadLanguage();
            output.clear();
            ordel.engine().execute("console", "test play");
            assertEquals(1, output.size());
            assertEquals("[!] Usage: /t play <id>", flatten(output.getFirst()));
        }
        assertFalse(logs.isEmpty());
    }

    @Test
    void searchPreservesQuotedFullPathsAndFiltersBeforePagination() throws Exception {
        var ordel = Ordel.builder(adapter).pageSize(1).build();
        ordel.register("test", root -> root.group("audio", group -> {
            group.aliases("a");
            for (var name : List.of("play", "player")) group.command(name).executes(c -> 1);
            group.command("playtest").hidden().executes(c -> 1);
        }).autoHelp().aliases("t"));
        var first = ordel.help().search("console", "t", "audio play", 1);
        assertEquals(2, first.pages());
        assertTrue(click(first.lines().get(1), "/t audio play"));
        assertTrue(click(first.lines().getLast(), "/t help search \"audio play\" 2"));
        assertEquals(1, ordel.engine().execute("console", "t help search \"audio play\" 2"));
        assertTrue(flatten(output.get(1)).contains("player"));
        assertTrue(click(output.getLast(), "/test help search \"audio play\" 1"));
        assertTrue(click(ordel.help().usage("console", "t a play").orElseThrow(), "/t a play"));
        assertEquals("검색 결과가 없습니다.", flatten(ordel.help().search("ko", "t", "none", 32).lines().get(1)));
    }

    @ParameterizedTest
    @CsvSource({"0,1", "1,1", "5,1", "10,2"})
    void paginationAfterVisibility(int count, int expected) throws Exception {
        var ordel = Ordel.builder(adapter).build();
        ordel.register("sample", root -> {
            root.command("secret").hidden().executes(c -> fail());
            root.command("restricted").requires(adapter::isPlayer).executes(c -> fail());
            for (int i = 0; i < count; i++) root.command("item" + i).executes(c -> fail());
        });
        var page = ordel.help().render("console", "sample", Integer.MAX_VALUE);
        assertEquals(expected, page.page());
        assertEquals(expected, page.pages());
        assertEquals(2 + Math.clamp(count, 1, 5), page.lines().size());
    }

    @Test
    void dynamicPermissionsFlagsAndDefaultsStayOutOfHelp() throws Exception {
        var defaults = new AtomicInteger();
        var suggestions = new AtomicInteger();
        var ordel = Ordel.builder(adapter).build();
        var amount = OrdelArgument.of("amount", IntegerArgumentType.integer(1, 10), Integer.class).dynamic(c -> defaults.incrementAndGet());
        ordel.register("sample", root -> {
            root.bareHelp().aliases("s");
            var group = root.command("world").aliases("w").executes(c -> 23);
            group.command("run").permission(OrdelPermission.all(OrdelPermission.named("a"),
                OrdelPermission.any(OrdelPermission.named("b"), OrdelPermission.named("c"))))
                .argument(amount).suggests((context, builder) -> {
                    suggestions.incrementAndGet();
                    return builder.suggest(7).buildFuture();
                }).flag("fast").flag("force", OrdelPermission.named("override"))
                .executes(c -> amount.get(c) + (OrdelCommand.hasFlag(c, "force") ? 10 : 0));
        });
        var engine = ordel.engine();
        assertEquals(1, engine.execute("player", "s"));
        assertEquals(23, engine.execute("player", "s w"));
        assertTrue(hasHover(ordel.help().render("player", "s w", 1).lines().get(1)));
        assertEquals(0, defaults.get());
        assertEquals(0, suggestions.get());
        denied.add("override");
        var completions = engine.suggest("player", "s w run ").join().getList().stream().map(com.mojang.brigadier.suggestion.Suggestion::getText).toList();
        assertEquals(Set.of("--fast", "7"), new HashSet<>(completions));
        assertEquals(1, suggestions.get());
        assertEquals(0, engine.execute("player", "s w run --force"));
        assertEquals(1, engine.execute("player", "s w run --fast"));
        denied.clear();
        assertEquals(17, engine.execute("player", "s w run 7 --fast --force"));
        assertEquals(0, engine.execute("player", "s w run --fast --fast"));
        assertEquals(1, defaults.get());
        denied.addAll(Set.of("b", "c"));
        assertEquals(0, engine.execute("player", "s w run 7"));
        assertTrue(engine.suggest("player", "s w ").join().getList().isEmpty());
        assertTrue(ordel.help().usage("player", "s w run").isEmpty());
    }

    @Test
    void registrationRejectsConflictsWithoutPublishingPartialTrees() throws Exception {
        var ordel = Ordel.builder(adapter).build();
        var registered = ordel.register("test", r -> r.aliases("t").executes(c -> 1));
        assertThrows(IllegalStateException.class, () -> registered.aliases("new"));
        assertThrows(IllegalArgumentException.class, () -> ordel.register("other", r -> r.aliases("t").executes(c -> 1)));
        assertThrows(IllegalArgumentException.class, () -> ordel.register("foo", r -> r.autoHelp().command("help").executes(c -> 1)));
        assertThrows(IllegalArgumentException.class, () -> ordel.register("bad", r -> r.optional("x", StringArgumentType.word())
            .required("y", StringArgumentType.word()).executes(c -> 1)));
        assertEquals(2, ordel.engine().rootNodes().size());
        assertTrue(ordel.engine().unregister("t"));
        assertTrue(ordel.engine().rootNodes().isEmpty());
        ordel.register("test", r -> r.executes(c -> 2));
        assertEquals(2, ordel.engine().execute("console", "test"));
    }

    @Test
    void emptyHeaderAndMultilineBodyPreserveComponentEvents() throws Exception {
        String defaults;
        try (var input = Ordel.class.getResourceAsStream("lang.yml")) {
            defaults = new String(java.util.Objects.requireNonNull(input).readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)
                .replace("messages: {}", "messages:\n  result: '[context:body]<newline>Second line'");
        }
        var engine = Ordel.builder(adapter).disableHeader(OrdelMessageType.WARN)
            .defaults(new java.io.ByteArrayInputStream(defaults.getBytes(java.nio.charset.StandardCharsets.UTF_8))).build();
        var body = Component.text("action").hoverEvent(Component.text("hint"))
            .clickEvent(net.kyori.adventure.text.event.ClickEvent.suggestCommand("/test"));
        var context = Context.builder().put("body", body).build();
        var typed = engine.messages().render(OrdelMessageType.INFO, "messages.result", "console", context);
        var raw = engine.messages().render("messages.result", "console", context);
        assertEquals(1, flatten(typed).chars().filter(ch -> ch == '!').count());
        assertEquals(raw, typed.children().getLast());
        assertTrue(hasHover(raw));
        assertEquals(raw, engine.messages().render(OrdelMessageType.WARN, "messages.result", "console", context));
    }
    @Test
    void versionUpdatePreservesUserTextAndAddsDefaults(@TempDir Path directory) throws Exception {
        var path = directory.resolve("lang.yml");
        var original = Ordel.builder(adapter).language(path).build();
        String bundled = Files.readString(path);
        Files.writeString(path, bundled.replace("Command failed.", "Custom text."));
        var updated = bundled.replace("config-version: 2", "config-version: 3")
            .replace("messages: {}", "messages:\n  # Added in version two\n  new-key: New message.");
        var stream = new java.io.ByteArrayInputStream(updated.getBytes(java.nio.charset.StandardCharsets.UTF_8)) {
            @Override public void close() { fail("Caller owns this stream"); }
        };
        var second = Ordel.builder(adapter).language(path).defaults(stream).build();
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
    void concurrentReloadPreservesRenderingSession(@TempDir Path directory) throws Exception {
        var path = directory.resolve("lang.yml");
        var engine = Ordel.builder(adapter).language(path).build();
        var old = engine.messages().session("console");
        var expected = old.render(OrdelMessageType.ERROR, "errors.execution", Context.empty());
        var latch = new java.util.concurrent.CountDownLatch(1);
        var result = java.util.concurrent.CompletableFuture.supplyAsync(() -> {
            try { assertTrue(latch.await(4, TimeUnit.SECONDS)); }
            catch (InterruptedException e) { throw new AssertionError(e); }
            return old.render(OrdelMessageType.ERROR, "errors.execution", Context.empty());
        });
        try {
            Files.writeString(path, Files.readString(path).replace("Command failed.", "After reload.")
                .replace("<red>!</red>", "<red>New header</red>"));
            engine.reloadLanguage();
        } finally { latch.countDown(); }
        assertEquals(expected, result.get(5, TimeUnit.SECONDS));
        assertNotEquals(expected, engine.messages().render(OrdelMessageType.ERROR, "errors.execution", "console"));
    }
    @Test
    void localeAndHeaderStayTogetherAcrossReload(@TempDir Path directory) throws Exception {
        var samples = new AtomicInteger();
        var localized = new OrdelSenderAdapter<String>() {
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
        var engine = Ordel.builder(localized).language(path)
            .disableHeader(OrdelMessageType.WARN).header(OrdelMessageType.INFO, "header.error").build();
        String original = Files.readString(path);
        String expanded = original + "\napp:\n  label: {value: Default, lang: {ko: {value: Korean}, ko_kr: {value: Exact}}}\n";
        Files.writeString(path, expanded);
        engine.reloadLanguage();
        var messages = engine.messages();
        var captured = messages.session("ko-KR");
        var before = captured.render(OrdelMessageType.INFO, "app.label", Context.empty());
        assertEquals(1, samples.get());
        assertEquals(messages.render(OrdelMessageType.ERROR, "app.label", "ko-KR"), before);
        assertNotEquals(messages.render("app.label", "ko-KR"), messages.render("app.label", "ko-KP"));
        assertNotEquals(messages.render("app.label", "ko-KP"), messages.render("app.label", "en-US"));
        assertEquals(messages.render("app.label", "ko-KR"), messages.render(OrdelMessageType.WARN, "app.label", "ko-KR"));
        Files.writeString(path, expanded.replace("Exact", "Updated").replace("<red>!</red>", "<red>NEW</red>"));
        engine.reloadLanguage();
        assertEquals(before, captured.render(OrdelMessageType.INFO, "app.label", Context.empty()));
        assertNotEquals(before, messages.render(OrdelMessageType.INFO, "app.label", "ko-KR"));
    }

    @Test
    void reloadRetainsSnapshotAndFile(@TempDir Path directory) throws Exception {
        var path = directory.resolve("plugins/OrdelTest/lang.yml");
        var engine = Ordel.builder(adapter).language(path).build();
        var messages = engine.messages();
        var raw = messages.render("errors.execution", "console");
        assertEquals(raw, messages.render(OrdelMessageType.RAW, "errors.execution", "console"));
        assertNotEquals(raw, messages.render(OrdelMessageType.ERROR, "errors.execution", "console"));
        var session = messages.session("console");
        var invalid = Files.readString(path).replace("header.error:", "removed:");
        Files.writeString(path, invalid);
        assertThrows(RuntimeException.class, engine::reloadLanguage);
        assertEquals(invalid, Files.readString(path));
        assertEquals(raw, messages.render("errors.execution", "console"));
        var click = Component.text("example").clickEvent(net.kyori.adventure.text.event.ClickEvent.suggestCommand("/example"));
        assertEquals(click, session.decorate(OrdelMessageType.INFO, click, Context.empty()).children().getLast());
    }
}
