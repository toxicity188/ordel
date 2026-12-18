/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel;

import org.jetbrains.annotations.Nullable;

import io.github.toxicity188.lexel.context.Context;
import io.github.toxicity188.ordel.sender.SenderAdapter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.incendo.cloud.Command;
import org.incendo.cloud.component.CommandComponent.ComponentType;

import java.util.*;

/**
 * Projects registered commands for a recipient. Use on the manager's execution thread.
 *
 * @param <C> command sender type
 * @since 1.0.0
 */
public final class HelpRenderer<C> {
    /**
     * Boolean Cloud metadata key for excluding individual commands from Ordel help.
     * @since 1.0.0
     */
    public static final org.incendo.cloud.key.CloudKey<Boolean> HIDDEN = org.incendo.cloud.key.CloudKey.of("ordel.hidden", Boolean.class);
    private final Ordel<C> engine;
    private final SenderAdapter<C> adapter;
    private final int size;
    private final String pluginName;
    private final String version;
    private final java.util.function.BiPredicate<C, Command<C>> visible;

    private record Labels(@Nullable String base, @Nullable String description, Map<String, String> arguments) {
    }

    private final Map<Command<?>, Labels> labels = new IdentityHashMap<>();
    private final Map<String, @Nullable String> groups = new HashMap<>();
    private final Map<String,String> routes = new HashMap<>();

    void route(String path, String permission) {
        routes.put(path, permission);
    }

    void group(String path, @Nullable String description) {
        groups.put(path, description);
    }

    HelpRenderer(Ordel<C> engine, SenderAdapter<C> adapter, int size, java.util.function.BiPredicate<C, Command<C>> visible, String pluginName, String version) {
        this.engine = engine;
        this.adapter = adapter;
        this.size = size;
        this.visible = visible;
        this.pluginName = pluginName;
        this.version = version;
    }

    void track(Command<?> command, String base, @Nullable String description, Map<String, String> arguments) {
        labels.put(command, new Labels(base, description, arguments));
    }

    /**
     * Opts an existing registered command into help.
     * {@snippet :
     * engine.help().include(existingCommand);
     * }
     * @param command existing Cloud command
     * @since 1.0.0
     */
    public void include(Command<C> command) {
        labels.putIfAbsent(command, new Labels(null, null, Map.of()));
    }

    /**
     * Renders a page after filtering by Cloud visibility, type and permission.
     * {@snippet :
     * var page = engine.help().render(sender, "tools", 2);
     * }
     * @param sender    current command sender
     * @param path      command group path
     * @param requested requested one-based page, clamped after filtering
     * @return immutable rendered page
     * @throws IllegalArgumentException if the message key is absent
     * @since 1.0.0
     */
    public HelpPage render(C sender, String path, int requested) {
        return search(sender, path, "", requested);
    }

    /**
     * Searches visible commands by literal name or alias. A blank query renders the grouped index.
     * {@snippet :
     * var results = engine.help().search(sender, "tools", "status", 1);
     * }
     * @param sender    current command sender
     * @param path      command group path
     * @param query     literal name or alias fragment
     * @param requested requested one-based page, clamped after filtering
     * @return immutable rendered page
     * @since 1.0.0
     */
    public HelpPage search(C sender, String path, String query, int requested) {
        var messages = engine.messages().session(sender);
        var tokens = path.split(" ");
        var entries = engine.manager().createHelpHandler(labels::containsKey).queryRootIndex(sender).entries().stream()
            .filter(e -> labels.containsKey(e.command()) && !e.command().commandMeta().getOrDefault(HIDDEN, false) && visible.test(sender, e.command()))
            .filter(e -> engine.manager().testPermission(sender, e.command().commandPermission()).allowed())
            .filter(e -> e.command().senderType().map(t -> io.leangen.geantyref.GenericTypeReflector.erase(t.getType()).isInstance(sender)).orElse(true))
            .filter(e -> query.isBlank() || e.command().components().stream().filter(part -> part.type() == ComponentType.LITERAL)
                .flatMap(part -> part.aliases().stream()).anyMatch(alias -> alias.contains(query.toLowerCase(Locale.ROOT))))
            .filter(e -> e.command().components().size() >= tokens.length && java.util.stream.IntStream.range(0, tokens.length)
                .allMatch(i -> e.command().components().get(i).type() == ComponentType.LITERAL && e.command().components().get(i).aliases().contains(tokens[i])))
            .sorted().toList();
        var visible = new ArrayList<org.incendo.cloud.help.result.CommandEntry<C>>();
        var grouped = new IdentityHashMap<Command<?>, String>();
        var seen = new HashSet<String>();
        for (var entry : entries) {
            var parts = entry.command().components();
            if (query.isBlank() && parts.size() > tokens.length) {
                var group = parts.subList(0, tokens.length + 1).stream().map(org.incendo.cloud.component.CommandComponent::name)
                    .collect(java.util.stream.Collectors.joining(" "));
                if (groups.containsKey(group)) {
                    if (!seen.add(group)) continue;
                    grouped.put(entry.command(), group);
                }
            }
            visible.add(entry);
        }
        int pages = Math.max(1, Math.ceilDiv(visible.size(), size));
        int page = Math.clamp(requested, 1, pages);
        var lines = new ArrayList<Component>();
        lines.add(messages.render("help.header", Context.builder().put("name", path).put("plugin_name", pluginName).put("version", version)
            .put("page", page).put("max_page", pages).build()));
        for (var entry : visible.subList((page - 1) * size, Math.min(visible.size(), page * size))) {
            var command = entry.command();
            var metadata = labels.get(command);
            String group = grouped.get(command);
            if (group != null) {
                String key = groups.get(group);
                var implicit = "commands." + group.replace(' ', '.') + ".description";
                if (key == null && messages.contains(implicit)) key = implicit;
                var label = key == null ? Component.empty() : messages.render(key);
                lines.add(messages.render("help.entry", Context.builder().put("syntax", Component.text(group))
                    .put("description", label).build()).clickEvent(ClickEvent.suggestCommand("/" + group + " ")));
                continue;
            }
            var syntax = Component.text();
            var prefix = new StringJoiner(" ", "/", "");
            boolean literalPrefix = true;
            for (var token : command.components()) {
                if (token.type() == ComponentType.FLAG) {
                    var parser = Objects.requireNonNull(command.flagParser(), "Cloud flag component requires a flag parser");
                    for (var flag : parser.flags()) {
                        if (engine.manager().testPermission(sender, flag.permission()).denied()) continue;
                        literalPrefix = false;
                        var argument = flag.commandComponent();
                        String text = "[--" + flag.name() + (argument == null ? "" : " <" + argument.name() + ">") + "]";
                        var key = metadata.arguments.get(flag.name());
                        var hover = messages.render("help.argument", Context.builder().put("name", text)
                            .put("aliases", String.join(", ", flag.aliases())).put("required", "optional").put("default", "")
                            .put("type", argument == null ? "flag" : argument.valueType().getType().getTypeName())
                            .put("description", key == null ? Component.text(flag.description().textDescription()) : messages.render(key)).build());
                        syntax.appendSpace().append(Component.text(text).hoverEvent(hover));
                    }
                    continue;
                }
                if (token.type() != ComponentType.LITERAL) literalPrefix = false;
                if (literalPrefix) prefix.add(token.name());
                String label = switch (token.type()) {
                    case REQUIRED_VARIABLE -> "<" + token.name() + ">";
                    case OPTIONAL_VARIABLE -> "[" + token.name() + "]";
                    default -> token.name();
                };
                var hint = metadata.arguments.get(token.name());
                var implicit = metadata.base + ".arguments." + token.name();
                if (hint == null && metadata.base != null && messages.contains(implicit)) hint = implicit;
                var hover = messages.render("help.argument", Context.builder().put("name", label)
                    .put("type", token.valueType().getType().getTypeName())
                    .put("aliases", String.join(", ", token.alternativeAliases()))
                    .put("required", token.required() ? "required" : "optional")
                    .put("default", token.defaultValue() instanceof org.incendo.cloud.component.DefaultValue.ParsedDefaultValue<?, ?> parsed ? parsed.value() : "")
                    .put("description", hint == null ? Component.text(token.description().textDescription()) : messages.render(hint)).build());
                if (token != command.rootComponent()) syntax.appendSpace();
                syntax.append(Component.text(label).hoverEvent(hover));
            }
            var key = metadata.description;
            if (key == null && metadata.base != null && messages.contains(metadata.base + ".description"))
                key = metadata.base + ".description";
            var description = key == null ? Component.text(command.commandDescription().description().textDescription()) : messages.render(key);
            lines.add(messages.render("help.entry", Context.builder().put("syntax", syntax.build())
                .put("description", description).build()).clickEvent(ClickEvent.suggestCommand(prefix + (literalPrefix ? "" : " "))));
        }
        var footer = Context.builder().put("page", page).put("max_page", pages).put("plugin_name", pluginName).put("version", version);
        String canonical = entries.isEmpty() ? path : entries.getFirst().command().components().stream()
            .limit(tokens.length).map(org.incendo.cloud.component.CommandComponent::name).collect(java.util.stream.Collectors.joining(" "));
        var command = "/" + canonical + " help ";
        boolean navigable = query.isBlank() && routes.containsKey(canonical) && engine.manager().hasPermission(sender, routes.get(canonical));
        footer.put("previous", navigable && page > 1 ? Component.text("‹").clickEvent(ClickEvent.suggestCommand(command + (page - 1))) : Component.empty());
        footer.put("next", navigable && page < pages ? Component.text("›").clickEvent(ClickEvent.suggestCommand(command + (page + 1))) : Component.empty());
        lines.add(messages.render("help.footer", footer.build()));
        return new HelpPage(page, pages, lines);
    }

    /**
     * Sends each rendered line to the mapped audience.
     * {@snippet :
     * engine.help().send(sender, "tools", 1);
     * }
     * @param sender current command sender
     * @param path   command group path
     * @param page   requested one-based page
     * @since 1.0.0
     */
    public void send(C sender, String path, int page) {
        render(sender, path, page).lines().forEach(adapter.audience(sender)::sendMessage);
    }

    void sendSearch(C sender, String path, String query, int page) {
        search(sender, path, query, page).lines().forEach(adapter.audience(sender)::sendMessage);
    }
}
