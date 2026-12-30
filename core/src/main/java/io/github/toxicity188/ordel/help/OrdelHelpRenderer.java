/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.help;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.toxicity188.lexel.context.Context;
import io.github.toxicity188.ordel.engine.OrdelArgument;
import io.github.toxicity188.ordel.engine.OrdelCommand;
import io.github.toxicity188.ordel.engine.OrdelEngine;
import io.github.toxicity188.ordel.message.OrdelMessages;
import io.github.toxicity188.ordel.sender.OrdelSenderAdapter;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.Style;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;

/**
 * Request-time help. Each page uses one language snapshot and the current access policy.
 * {@snippet :
 * ordel.help().send(sender, "tools", 1);
 * }
 *
 * @param <S> platform source type
 * @since 2.0.0
 */
public final class OrdelHelpRenderer<S> {
    private final OrdelEngine<S> engine;
    private final OrdelMessages<S> messages;
    private final OrdelSenderAdapter<S> adapter;
    private final Settings settings;
    private final OrdelUsageRenderer<S> usage;

    /**
     * Immutable presentation options captured when the builder creates Ordel.
     *
     * @param pageSize maximum rows per page
     * @param pluginName application name
     * @param pluginVersion application version
     * @param styles usage token styles
     * @param showPermissions include access labels
     * @param canonicalSuggestions use canonical literals for click suggestions
     * @param header transformation of the localized header lines
     * @param delivery page delivery callback
     * @since 2.0.0
     */
    @ApiStatus.Internal
    public record Settings(
        int pageSize,
        String pluginName,
        String pluginVersion,
        Map<OrdelUsageToken, Style> styles,
        boolean showPermissions,
        boolean canonicalSuggestions,
        BiFunction<Integer, List<Component>, List<Component>> header,
        BiConsumer<Audience, List<Component>> delivery
    ) {
        /**
         * Copies the caller's styles.
         *
         * @since 2.0.0
         */
        public Settings {
            styles = Map.copyOf(styles);
        }
    }

    /**
     * Creates the renderer owned by an Ordel instance.
     *
     * @param engine command registry
     * @param messages live language service
     * @param adapter sender policy
     * @param settings help presentation
     * @since 2.0.0
     */
    @ApiStatus.Internal
    public OrdelHelpRenderer(
        OrdelEngine<S> engine,
        OrdelMessages<S> messages,
        OrdelSenderAdapter<S> adapter,
        Settings settings
    ) {
        this.engine = engine;
        this.messages = messages;
        this.adapter = adapter;
        this.settings = settings;
        usage = new OrdelUsageRenderer<>(engine, settings);
    }

    /**
     * Attaches help during declaration finalization.
     *
     * @param parent declaration requesting help
     * @since 2.0.0
     */
    @ApiStatus.Internal
    public void installHelp(OrdelCommand<S> parent) {
        var page = OrdelArgument.of("page", IntegerArgumentType.integer(1), Integer.class).optional(1);
        var query = OrdelArgument.of("query", StringArgumentType.string(), String.class);
        var route = parent.command("help").argument(page).executes(context -> {
            var source = context.getSource();
            send(source, parent.path(), page.get(context));
            return 1;
        });
        route.command("search").permission(route.permission()).argument(query).argument(page).executes(context -> {
            var source = context.getSource();
            deliver(source, search(source, parent.path(), query.get(context), page.get(context)));
            return 1;
        });
    }

    /**
     * A validated canonical or alias path. Returns empty for unavailable routes.
     *
     * @param source current sender
     * @param path canonical or alias path
     * @return usage for an accessible path
     * @since 2.0.0
     */
    public Optional<Component> usage(S source, String path) {
        var route = engine.commandOrNull(path);
        if (route == null || !engine.isVisible(source, route)) return Optional.empty();
        return Optional.of(usage.render(source, route, path, messages.session(source)));
    }

    /**
     * Resolves the single usage safe to disclose for a failed command.
     *
     * @param source sender
     * @param route matched command or null
     * @param session captured language
     * @return usage or null for ambiguous or inaccessible commands
     * @since 2.0.0
     */
    @ApiStatus.Internal
    public @Nullable Component errorUsage(S source, @Nullable OrdelCommand<S> route, OrdelMessages<S>.Session session) {
        if (route == null || !route.isExecutable() || !route.canExecute(source) || !engine.isVisible(source, route)) return null;
        if (route.children().stream().anyMatch(child -> engine.isVisible(source, child))) return null;
        return usage.render(source, route, route.displayPath(), session);
    }

    private boolean canNavigate(S source, String path) {
        var help = engine.commandOrNull(path + " help");
        return help != null && help.isGenerated() && help.canExecute(source) && engine.isVisible(source, help);
    }

    /**
     * Finds the nearest permitted help route.
     *
     * @param source sender
     * @param route matched command or null
     * @return a safe suggestion or an empty component
     * @since 2.0.0
     */
    @ApiStatus.Internal
    public Component helpLink(S source, @Nullable OrdelCommand<S> route) {
        if (route == null) return Component.empty();
        var path = route.path();
        while (!canNavigate(source, path)) {
            int split = path.lastIndexOf(' ');
            if (split < 0) return Component.empty();
            path = path.substring(0, split);
        }
        var command = "/" + path + " help";
        return Component.text(command).clickEvent(ClickEvent.suggestCommand(command));
    }

    /**
     * Renders direct children. Alias paths are preserved for display.
     *
     * @param source current sender
     * @param path canonical or alias path
     * @param page requested one-based page
     * @return immutable help page
     * @since 2.0.0
     */
    public OrdelHelpPage render(S source, String path, int page) {
        return renderPage(source, path, null, page);
    }

    /**
     * Searches visible canonical paths and aliases. Quoted arguments may include spaces.
     *
     * @param source current sender
     * @param path canonical or alias path
     * @param query literal search text
     * @param page requested one-based page
     * @return filtered search page
     * @since 2.0.0
     */
    public OrdelHelpPage search(S source, String path, String query, int page) {
        return renderPage(source, path, Objects.requireNonNull(query), page);
    }

    /**
     * Sends a page in line order.
     *
     * @param source current sender
     * @param path canonical or alias path
     * @param page requested one-based page
     * @since 2.0.0
     */
    public void send(S source, String path, int page) {
        deliver(source, render(source, path, page));
    }

    private void deliver(S source, OrdelHelpPage page) {
        settings.delivery().accept(adapter.audience(source), page.lines());
    }

    private void collectEntries(S source, OrdelCommand<S> parent, @Nullable String query, List<OrdelCommand<S>> results) {
        for (var route : parent.children()) {
            if (route.isGenerated() || !engine.isVisible(source, route)) continue;
            if (query == null || route.path().contains(query) || route.names().stream().anyMatch(n -> n.contains(query))
                || route == engine.commandOrNull(query)) results.add(route);
            if (query != null) collectEntries(source, route, query, results);
        }
    }

    /**
     * Counts the pages a sender can open without rendering messages or invoking delivery hooks.
     *
     * @param source current sender
     * @param parent command that owns the help pages
     * @return visible page count, or zero when help is unavailable
     * @since 2.0.0
     */
    @ApiStatus.Internal
    public int pageCount(S source, OrdelCommand<S> parent) {
        if (!parent.canExecute(source) || !canNavigate(source, parent.path())) return 0;
        var entries = new ArrayList<OrdelCommand<S>>();
        collectEntries(source, parent, null, entries);
        return pageCount(entries.size());
    }

    private int pageCount(int entries) {
        return Math.max(1, Math.ceilDiv(entries, settings.pageSize()));
    }

    private OrdelHelpPage renderPage(S source, String path, @Nullable String query, int requested) {
        var session = messages.session(source);
        var parent = engine.commandOrNull(path);
        var entries = new ArrayList<OrdelCommand<S>>();
        boolean accessible = parent != null && engine.isVisible(source, parent);
        int prefixLength = 0;
        if (accessible) {
            prefixLength = parent.displayPath().length();
            if (path.equals(parent.path())) path = parent.displayPath();
            collectEntries(source, parent, query == null ? null : query.strip().toLowerCase(Locale.ROOT), entries);
        }
        int size = settings.pageSize();
        int pages = pageCount(entries.size());
        int page = Math.clamp(requested, 1, pages);
        var header = session.render("help.header", Context.builder().put("name", accessible ? path : "")
            .put("plugin_name", settings.pluginName()).put("version", settings.pluginVersion())
            .put("page", page).put("max_page", pages).build());
        var headers = page == 1 && session.contains("help.first_page")
            ? List.of(header, session.render("help.first_page")) : List.of(header);
        var lines = new ArrayList<>(settings.header().apply(page, headers));
        if (entries.isEmpty()) {
            lines.add(session.contains("help.empty") ? session.render("help.empty") : Component.text("No results."));
        }
        int start = (page - 1) * size;
        for (var route : entries.subList(start, Math.min(entries.size(), start + size))) {
            var display = path + route.displayPath().substring(prefixLength);
            var syntax = usage.render(source, route, display, session);
            var context = Context.builder().put("syntax", syntax)
                .put("description", usage.description(session, route.description()))
                .put("permission", settings.showPermissions() && route.isExecutable() && route.canExecute(source)
                    ? route.permission().label() : "").build();
            var entry = session.render("help.entry", context).clickEvent(syntax.clickEvent());
            if (session.contains("help.entry_hover")) entry = entry.hoverEvent(session.render("help.entry_hover", context));
            lines.add(entry);
        }
        boolean navigate = accessible && canNavigate(source, path)
            && (query == null || query.chars().noneMatch(Character::isISOControl));
        var command = "/" + path + " help ";
        if (query != null) command += "search \"" + query.replace("\\", "\\\\").replace("\"", "\\\"") + "\" ";
        var footer = Context.builder().put("page", page).put("max_page", pages)
            .put("plugin_name", settings.pluginName()).put("version", settings.pluginVersion())
            .put("previous", navigate && page > 1 ? navigation("‹", command + (page - 1)) : Component.empty())
            .put("next", navigate && page < pages ? navigation("›", command + (page + 1)) : Component.empty());
        var footerContext = footer.build();
        if (navigate && session.contains("help.hint")) {
            lines.add(session.render("help.hint", footerContext));
            lines.add(Component.empty());
        }
        var key = query != null && session.contains("help.search_footer") ? "help.search_footer" : "help.footer";
        lines.add(session.render(key, footerContext));
        return new OrdelHelpPage(page, pages, lines);
    }

    private Component navigation(String text, String command) {
        return Component.text(text).clickEvent(ClickEvent.suggestCommand(command));
    }
}
