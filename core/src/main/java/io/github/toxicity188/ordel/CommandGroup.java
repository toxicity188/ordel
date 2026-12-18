/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel;

import org.jetbrains.annotations.Nullable;

import org.incendo.cloud.Command;
import org.incendo.cloud.permission.Permission;

import java.util.*;
import java.util.function.*;

import static org.incendo.cloud.parser.standard.IntegerParser.integerParser;

/**
 * Mutable declaration. Finish configuration before registering on the manager thread.
 *
 * @param <C> command sender type
 * @since 1.0.0
 */
public final class CommandGroup<C> {
    private final Ordel<C> engine;
    private final String name;
    private String[] aliases = {};
    private @Nullable String description;
    private final Map<String, String> arguments = new HashMap<>();
    private @Nullable Permission permission;
    private @Nullable String permissionPrefix;
    private boolean help;
    private boolean helpAlias;
    private boolean bareHelp;

    /**
     * Enables help with the additional literal alias h.
     * {@snippet :
     * root.helpAlias(); // Register help and h.
     * }
     * @return this declaration
     * @since 1.0.0
     */
    public CommandGroup<C> helpAlias() {
        help = true;
        helpAlias = true;
        return this;
    }

    /**
     * Enables help when the group itself is entered. An executable group conflicts with this option.
     * {@snippet :
     * root.bareHelp(); // Enter the group itself to display help.
     * }
     * @return this declaration
     * @since 1.0.0
     */
    public CommandGroup<C> bareHelp() {
        help = true;
        bareHelp = true;
        return this;
    }

    private boolean hidden;

    /**
     * Omits this declaration and its descendants from Ordel help.
     * {@snippet :
     * root.command("debug").hidden();
     * }
     * @return this declaration
     * @since 1.0.0
     */
    public CommandGroup<C> hidden() {
        hidden = true;
        return this;
    }

    private final List<CommandGroup<C>> children = new ArrayList<>();
    private @Nullable Function<Command.Builder<C>, Command.Builder<? extends C>> handler;

    CommandGroup(Ordel<C> engine, String name) {
        this.engine = engine;
        this.name = token(name);
    }

    private static String token(String value) {
        if (!value.matches("[a-z0-9_-]+")) throw new IllegalArgumentException("Invalid literal " + value);
        return value;
    }

    /**
     * Sets alternate literal names.
     * {@snippet :
     * root.aliases("t", "tool");
     * }
     * @param values alternate literal names, copied on entry
     * @return this declaration
     * @since 1.0.0
     */
    public CommandGroup<C> aliases(String... values) {
        aliases = Arrays.stream(values).map(CommandGroup::token).toArray(String[]::new);
        return this;
    }

    /**
     * Selects the description translation.
     * {@snippet :
     * root.description("commands.tools.description");
     * }
     * @param key message or dictionary key
     * @return this declaration
     * @since 1.0.0
     */
    public CommandGroup<C> description(String key) {
        description = Objects.requireNonNull(key);
        return this;
    }

    /**
     * Selects an argument translation.
     * {@snippet :
     * leaf.argumentDescription("amount", "arguments.amount");
     * }
     * @param name canonical name
     * @param key  message or dictionary key
     * @return this declaration
     * @since 1.0.0
     */
    public CommandGroup<C> argumentDescription(String name, String key) {
        arguments.put(name, key);
        return this;
    }

    /**
     * Overrides the generated permission.
     * {@snippet :
     * root.permission("admin.tools");
     * }
     * @param value configured value
     * @return this declaration
     * @since 1.0.0
     */
    public CommandGroup<C> permission(String value) {
        permission = Permission.of(value);
        permissionPrefix = value;
        return this;
    }

    /**
     * Preserves a compound Cloud permission.
     * {@snippet :
     * leaf.permission(Permission.allOf(Permission.of("tools.use"), Permission.of("tools.write")));
     * }
     * @param value configured value
     * @return this declaration
     * @since 1.0.0
     */
    public CommandGroup<C> permission(Permission value) {
        permission = Objects.requireNonNull(value);
        permissionPrefix = null;
        return this;
    }

    /**
     * Enables the help child.
     * {@snippet :
     * root.autoHelp();
     * }
     * @return this declaration
     * @since 1.0.0
     */
    public CommandGroup<C> autoHelp() {
        help = true;
        return this;
    }

    /**
     * Declares a child.
     * {@snippet :
     * var status = root.command("status");
     * }
     * @param name canonical name
     * @return new child declaration
     * @since 1.0.0
     */
    public CommandGroup<C> command(String name) {
        var node = new CommandGroup<>(engine, name);
        children.add(node);
        return node;
    }

    /**
     * Declares a nested group.
     * {@snippet :
     * var world = root.group("world").autoHelp();
     * }
     * @param name canonical name
     * @return new child declaration
     * @since 1.0.0
     */
    public CommandGroup<C> group(String name) {
        return command(name);
    }

    /**
     * Configures this node synchronously.
     * {@snippet :
     * world.configure(group -> group.command("time").build(b -> b.handler(this::showTime)));
     * }
     * @param callback declaration callback
     * @since 1.0.0
     */
    public void configure(Consumer<CommandGroup<C>> callback) {
        callback.accept(this);
    }

    /**
     * Configures a Cloud command, including typed sender narrowing.
     * {@snippet :
     * status.build(b -> b.handler(this::showStatus));
     * }
     * @param callback declaration callback
     * @since 1.0.0
     */
    public void build(Function<Command.Builder<C>, Command.Builder<? extends C>> callback) {
        if (handler != null) throw new IllegalStateException("Duplicate handler " + name);
        handler = Objects.requireNonNull(callback);
    }

    /**
     * Validates declarations before registration. Cloud may reject a later command after earlier commands register.
     * {@snippet :
     * engine.command("tools").register(root ->
     *     root.command("status").build(b -> b.handler(this::showStatus)));
     * }
     * @param callback declaration callback
     * @since 1.0.0
     */
    public void register(Consumer<CommandGroup<C>> callback) {
        configure(callback);
        var occupied = new HashSet<String>();
        for (var command : engine.manager().commands()) occupied.addAll(command.rootComponent().aliases());
        reserve(occupied);
        validate();
        install(engine.manager().commandBuilder(name, aliases), name, name);
    }

    private void reserve(Set<String> used) {
        for (var value : java.util.stream.Stream.concat(java.util.stream.Stream.of(name), Arrays.stream(aliases)).toList())
            if (!used.add(value)) throw new IllegalArgumentException("Duplicate literal " + value);
    }

    private void validate() {
        var used = new HashSet<String>();
        if (help) used.add("help");
        if (helpAlias) used.add("h");
        if (bareHelp && handler != null) throw new IllegalArgumentException("Bare help conflicts with handler " + name);
        for (var child : children) {
            child.reserve(used);
            child.validate();
        }
    }

    private void install(Command.Builder<C> base, String path, String inheritedPrefix) {
        var prefix = permissionPrefix == null ? inheritedPrefix : permissionPrefix;
        if (handler != null) {
            var command = handler.apply(base.permission(permission == null ? Permission.of(prefix) : permission)).build();
            engine.manager().command(command);
            if (!hidden) engine.help().track(command, "commands." + path.replace(' ', '.'), description, Map.copyOf(arguments));
        }
        if (!hidden && !children.isEmpty()) engine.help().group(path, description);
        if (help) {
            var helpBuilder = base.literal("help", helpAlias ? new String[]{"h"} : new String[0]).permission(prefix + ".help");
            engine.manager().command(helpBuilder.optional("page", integerParser(1))
                .handler(context -> engine.help().send(context.sender(), path, context.getOrDefault("page", 1))));
            engine.manager().command(helpBuilder.literal("search")
                .required("query", org.incendo.cloud.parser.standard.StringParser.stringParser())
                .optional("page", integerParser(1)).handler(context -> engine.help().sendSearch(context.sender(), path,
                    context.get("query"), context.getOrDefault("page", 1))));
            if (!hidden) engine.help().route(path, prefix + ".help");
            if (bareHelp) engine.manager().command(base.permission(prefix + ".help").handler(context -> engine.help().send(context.sender(), path, 1)));
        }
        for (var child : children) {
            child.hidden |= hidden;
            child.install(base.literal(child.name, child.aliases), path + " " + child.name, prefix + "." + child.name);
        }
    }
}
