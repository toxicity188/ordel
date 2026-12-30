/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.engine;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.CommandContextBuilder;
import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.*;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Owns Brigadier nodes. Mutate registrations on the host lifecycle thread, before concurrent dispatch.
 * {@snippet :
 * engine.register("ping", root -> root.executes(context -> 1));
 * int result = engine.execute(source, "ping");
 * }
 *
 * @param <S> platform source type
 * @since 2.0.0
 */
public final class OrdelEngine<S> {
    /**
     * A null route means no owned literal matched. A null cause denotes invalid input.
     *
     * @param <S> platform source type
     * @param source current sender
     * @param route matched route or null for unknown input
     * @param cause execution failure or null for invalid input
     * @since 2.0.0
     */
    public record Failure<S>(S source, @Nullable OrdelCommand<S> route, @Nullable Throwable cause) {}

    // Never attached to a tree. Marks a failed parse in this invocation only.
    private final CommandNode<S> syntaxError = new RootCommandNode<>();
    private final BiPredicate<S, String> permissions;
    private final BiPredicate<S, OrdelCommand<S>> filter;
    private final Consumer<OrdelCommand<S>> help;
    private final Consumer<Failure<S>> errors;
    private final Map<String, OrdelCommand<S>> roots = new LinkedHashMap<>();
    private CommandDispatcher<S> dispatcher = new CommandDispatcher<>();

    /**
     * Supplies permission, discovery, help installation and error delivery policies.
     *
     * @param permissions platform permission lookup
     * @param filter additional discovery rule
     * @param help automatic help installer
     * @param errors failure delivery callback
     * @since 2.0.0
     */
    public OrdelEngine(BiPredicate<S, String> permissions, BiPredicate<S, OrdelCommand<S>> filter,
                  Consumer<OrdelCommand<S>> help, Consumer<Failure<S>> errors) {
        this.permissions = Objects.requireNonNull(permissions);
        this.filter = Objects.requireNonNull(filter);
        this.help = Objects.requireNonNull(help);
        this.errors = Objects.requireNonNull(errors);
    }

    /**
     * Validates and compiles the complete declaration before publishing any root.
     *
     * @param name canonical literal
     * @param configure declaration callback
     * @return frozen root declaration
     * @throws IllegalArgumentException if a name conflicts with an existing registration
     * @since 2.0.0
     */
    public OrdelCommand<S> register(String name, Consumer<OrdelCommand<S>> configure) {
        var root = new OrdelCommand<>(null, name, permissions);
        configure.accept(root);
        root.freeze(help);
        var names = root.names();
        if (names.size() != new HashSet<>(names).size() || names.stream().anyMatch(roots::containsKey)) {
            throw new IllegalArgumentException("Root conflict " + names);
        }
        var nodes = buildLiterals(root);
        for (var node : nodes) {
            roots.put(node.getName(), root);
            dispatcher.getRoot().addChild(node);
        }
        return root;
    }

    /**
     * Removes all root aliases. Detach the host registration before modifying its nodes.
     *
     * @param name canonical literal
     * @return whether the root existed
     * @since 2.0.0
     */
    public boolean unregister(String name) {
        var root = roots.get(name);
        if (root == null) return false;
        root.names().forEach(roots::remove);
        var next = new CommandDispatcher<S>();
        roots.keySet().forEach(key -> next.getRoot().addChild(dispatcher.getRoot().getChild(key)));
        dispatcher = next;
        return true;
    }

    /**
     * Returns the owned nodes for host installation. Never merge a conflicting host literal.
     *
     * @return immutable list of native roots
     * @since 2.0.0
     */
    public List<LiteralCommandNode<S>> rootNodes() {
        return roots.keySet().stream().map(key -> (LiteralCommandNode<S>) dispatcher.getRoot().getChild(key)).toList();
    }

    /**
     * Resolves a literal path, including aliases, without evaluating arguments.
     *
     * @param path canonical or alias path
     * @return declaration or null for an unknown path
     * @since 2.0.0
     */
    public @Nullable OrdelCommand<S> commandOrNull(String path) {
        if (path.isEmpty() || path.endsWith(" ")) return null;
        var parts = path.split(" ");
        if (parts.length == 0) return null;
        var route = roots.get(parts[0]);
        for (int i = 1; route != null && i < parts.length; i++) {
            var part = parts[i];
            route = route.children().stream().filter(c -> c.names().contains(part)).findFirst().orElse(null);
        }
        return route;
    }

    /**
     * Filters discovery by sender, permissions, hidden ancestors and application policy.
     *
     * @param source current sender
     * @param route command declaration
     * @return whether this route is visible
     * @since 2.0.0
     */
    public boolean isVisible(S source, OrdelCommand<S> route) {
        return route.isDiscoverable(source, filter) && (route.isExecutable() && route.canExecute(source)
            || route.children().stream().anyMatch(child -> isVisible(source, child)));
    }

    /**
     * Handles a denied literal before a host can echo its input. Stops at the first non-literal.
     * Does not parse arguments, suggest values or execute handlers. Ignore unrelated roots.
     *
     * @param source current sender
     * @param input command line with optional leading slash
     * @return true if the host must cancel this rejected input
     * @since 2.0.0
     */
    public boolean rejectDenied(S source, String input) {
        return reject(source, input, false);
    }

    /**
     * Checks direct input on hosts without a command syntax error callback. Only standard
     * Brigadier values can be validated before the host supplies its execution source.
     *
     * @param source sender
     * @param input command line
     * @return whether an error was sent and the host must cancel dispatch
     * @since 2.0.0
     */
    public boolean rejectInvalid(S source, String input) {
        return reject(source, input, true);
    }

    private boolean reject(S source, String input, boolean checkSyntax) {
        var line = stripSlash(input);
        CommandNode<S> node = dispatcher.getRoot();
        OrdelCommand<S> root = null;
        int start = 0;
        while (start < line.length()) {
            int end = line.indexOf(' ', start);
            var key = line.substring(start, end < 0 ? line.length() : end);
            node = node.getChild(key);
            if (!(node instanceof LiteralCommandNode<?>)) {
                if (!checkSyntax || root == null) return false;
                var route = commandOrNull(line.substring(0, start - 1));
                if (route == null || route.parameters().stream().anyMatch(p ->
                    !p.type().getClass().getPackageName().equals("com.mojang.brigadier.arguments"))) return false;
                var parsed = dispatcher.parse(line, source);
                if (parsed.getReader().canRead() || parsed.getContext().getNodes().getLast().getNode() == syntaxError) {
                    fail(source, route, null);
                    return true;
                }
                return false;
            }
            if (start == 0) root = roots.get(key);
            if (!node.canUse(source)) {
                fail(source, root, null);
                return true;
            }
            if (end < 0) break;
            start = end + 1;
        }
        return false;
    }

    /**
     * Parses and executes once. Failure delivery never includes the input string.
     *
     * @param source current sender
     * @param input command line with optional leading slash
     * @return handler result or zero on failure
     * @since 2.0.0
     */
    public int execute(S source, String input) {
        var parsed = dispatcher.parse(stripSlash(input), source);
        try {
            return dispatcher.execute(parsed);
        } catch (CommandSyntaxException failure) {
            var nodes = parsed.getContext().getNodes();
            OrdelCommand<S> route = null;
            for (var parsedNode : nodes) {
                if (!(parsedNode.getNode() instanceof LiteralCommandNode<?>)) break;
                var name = parsedNode.getNode().getName();
                if (name.startsWith("--")) break;
                route = route == null ? roots.get(name) : route.children().stream()
                    .filter(child -> child.names().contains(name)).findFirst().orElse(null);
            }
            return fail(source, route, null);
        }
    }

    /**
     * Returns native completions for an input with an optional leading slash.
     *
     * @param source current sender
     * @param input command line with optional leading slash
     * @return completion future
     * @since 2.0.0
     */
    public CompletableFuture<Suggestions> suggest(S source, String input) {
        return dispatcher.getCompletionSuggestions(dispatcher.parse(stripSlash(input), source));
    }

    private static String stripSlash(String input) {
        return input.startsWith("/") ? input.substring(1) : input;
    }

    private int fail(S source, @Nullable OrdelCommand<S> route, @Nullable Throwable cause) {
        errors.accept(new Failure<>(source, route, cause));
        return 0;
    }

    private Command<S> executionHandler(OrdelCommand<S> route, boolean complete) {
        return context -> {
            var source = context.getSource();
            if (!complete || context.getNodes().getLast().getNode() == syntaxError || route.action == null || !route.canExecute(source)
                || route.flags().keySet().stream().anyMatch(flag -> OrdelCommand.hasFlag(context, flag.substring(2))
                    && !route.canUseFlag(source, flag))) {
                return fail(source, route, null);
            }
            try {
                return route.action.run(context);
            } catch (CommandSyntaxException invalid) {
                return fail(source, route, null);
            } catch (RuntimeException failure) {
                return fail(source, route, failure);
            }
        };
    }

    private LiteralCommandNode<S> buildLiteral(String name, Command<S> action, Predicate<S> allowed, Predicate<S> discover) {
        // Brigadier 1.3.x asks every sibling for suggestions, even when canUse would reject it.
        return new LiteralCommandNode<>(name, action, allowed, null, null, false) {
            @Override
            public void parse(StringReader input, CommandContextBuilder<S> context) throws CommandSyntaxException {
                super.parse(input, context);
                checkSuffix(this, input, context);
            }

            @Override
            public CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
                return discover.test(context.getSource()) ? super.listSuggestions(context, builder) : Suggestions.empty();
            }
        };
    }

    // An unmatched suffix has no real parser. Keep it out of the grammar and client suggestions.
    private void checkSuffix(CommandNode<S> parent, StringReader input, CommandContextBuilder<S> context) {
        if (!input.canRead(2)) return;
        int end = input.getCursor();
        input.skip();
        if (parent.getRelevantNodes(input).isEmpty()) {
            markError(input, context, end + 1);
        } else {
            input.setCursor(end);
        }
    }

    private void markError(StringReader input, CommandContextBuilder<S> context, int start) {
        input.setCursor(input.getTotalLength());
        context.withNode(syntaxError, StringRange.between(start, input.getCursor()));
    }

    private <T> ArgumentCommandNode<S, T> argument(OrdelCommand<S> route, String name, ArgumentType<T> type,
                                                    Command<S> action, @Nullable SuggestionProvider<S> provider) {
        Predicate<S> visible = source -> route.canExecute(source) && isVisible(source, route);
        return new ArgumentCommandNode<>(name, type, action, route::canExecute, null, null, false,
            provider == null ? null : (context, builder) -> visible.test(context.getSource())
                ? provider.getSuggestions(context, builder) : Suggestions.empty()) {
            @Override
            public void parse(StringReader input, CommandContextBuilder<S> context) {
                int start = input.getCursor();
                try {
                    super.parse(input, context);
                    checkSuffix(this, input, context);
                } catch (CommandSyntaxException invalid) {
                    markError(input, context, start);
                }
            }

            @Override
            public CompletableFuture<Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder)
                throws CommandSyntaxException {
                if (provider == null && !visible.test(context.getSource())) return Suggestions.empty();
                return super.listSuggestions(context, builder);
            }
        };
    }

    private List<LiteralCommandNode<S>> buildLiterals(OrdelCommand<S> route) {
        var parameters = route.parameters();
        var complete = executionHandler(route, true);
        var invalid = executionHandler(route, false);
        var flags = new ArrayList<LiteralCommandNode<S>>();
        for (var name : route.flags().keySet()) {
            Predicate<S> allowed = source -> route.canUseFlag(source, name);
            var flag = buildLiteral(name, complete, allowed, s -> allowed.test(s) && isVisible(s, route));
            flags.forEach(previous -> previous.addChild(flag));
            flags.add(flag);
        }
        var children = new ArrayList<CommandNode<S>>();
        for (var child : route.children()) children.addAll(buildLiterals(child));
        var result = new ArrayList<LiteralCommandNode<S>>();
        var parents = new ArrayList<CommandNode<S>>();
        for (var name : route.names()) {
            var node = buildLiteral(name, parameters.isEmpty() || parameters.getFirst().optional() ? complete : invalid,
                route::canReach, s -> isVisible(s, route));
            children.forEach(node::addChild);
            result.add(node);
            parents.add(node);
        }
        for (int i = 0; i < parameters.size(); i++) {
            var p = parameters.get(i);
            var action = i + 1 == parameters.size() || parameters.get(i + 1).optional() ? complete : invalid;
            var argument = argument(route, p.name(), p.type(), action, p.suggestions());
            for (var parent : parents) {
                parent.addChild(argument);
                if (p.optional()) flags.forEach(parent::addChild);
            }
            parents.clear();
            parents.add(argument);
        }
        for (var parent : parents) {
            flags.forEach(parent::addChild);
        }
        return result;
    }
}
