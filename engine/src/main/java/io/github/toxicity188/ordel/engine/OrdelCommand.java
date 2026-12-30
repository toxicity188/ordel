/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.engine;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * A declaration becomes immutable on registration. Configure it on one thread.
 * {@snippet :
 * root.aliases("t").autoHelp();
 * root.command("reload")
 *     .permission("tools.reload")
 *     .executes(context -> 1);
 * }
 *
 * @param <S> platform source type
 * @since 2.0.0
 */
public final class OrdelCommand<S> {
    /**
     * A positional argument and its presentation metadata.
     *
     * @param <S> platform source type
     * @param name argument name
     * @param type native argument parser
     * @param optional whether the argument may be omitted
     * @param defaultLabel displayable default or an empty string
     * @param suggestions completion provider or null for native suggestions
     * @since 2.0.0
     */
    public record Parameter<S>(
        String name,
        ArgumentType<?> type,
        boolean optional,
        String defaultLabel,
        @Nullable SuggestionProvider<S> suggestions
    ) {}

    private final @Nullable OrdelCommand<S> parent;
    private final String name;
    private String display;
    private final String path;
    private final List<String> names = new ArrayList<>();
    private final List<OrdelCommand<S>> children = new ArrayList<>();
    private final List<Parameter<S>> parameters = new ArrayList<>();
    private final Map<String, OrdelPermission> flags = new LinkedHashMap<>();
    private final Map<String, String> descriptions = new HashMap<>();
    private final BiPredicate<S, String> check;
    private Predicate<S> sender = ignored -> true;
    private @Nullable OrdelPermission permission;
    private @Nullable String prefix;
    private String description;
    private boolean frozen;
    private boolean hidden;
    private boolean help;
    private boolean bare;
    private List<String> pageAliases = List.of();
    private boolean paged;
    private boolean generated;
    @Nullable Command<S> action;

    OrdelCommand(@Nullable OrdelCommand<S> parent, String name, BiPredicate<S, String> check) {
        this.parent = parent;
        this.name = validateName(name);
        display = name;
        this.check = check;
        path = parent == null ? name : parent.path + " " + name;
        names.add(name);
        description = "commands." + path.replace(' ', '.') + ".description";
    }

    static String validateName(String name) {
        if (!name.matches("[a-z0-9][a-z0-9_-]*")) throw new IllegalArgumentException("Invalid token " + name);
        return name;
    }

    private void checkMutable() {
        if (frozen) throw new IllegalStateException("Already registered: " + path);
    }

    /**
     * {@return primary literal}
     *
     * @since 2.0.0
     */
    public String name() {
        return name;
    }

    /**
     * {@return canonical path}
     *
     * @since 2.0.0
     */
    public String path() {
        return path;
    }

    /**
     * {@return selected display path}
     *
     * @since 2.0.0
     */
    public String displayPath() {
        return parent == null ? display : parent.displayPath() + " " + display;
    }

    /**
     * Selects a primary literal or declared alias for help and usage.
     *
     * @param literal declared literal
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> displayAs(String literal) {
        checkMutable();
        display = validateName(literal);
        return this;
    }

    /**
     * {@return immutable names}
     *
     * @since 2.0.0
     */
    public List<String> names() {
        return List.copyOf(names);
    }

    /**
     * Children in declaration order, including generated routes.
     *
     * @return immutable list of child declarations
     * @since 2.0.0
     */
    public List<OrdelCommand<S>> children() {
        return List.copyOf(children);
    }

    /**
     * {@return ordered immutable parameters}
     *
     * @since 2.0.0
     */
    public List<Parameter<S>> parameters() {
        return List.copyOf(parameters);
    }

    /**
     * Flag literals and their additional access requirements in parse order.
     *
     * @return read-only switch rules
     * @since 2.0.0
     */
    public Map<String, OrdelPermission> flags() {
        return Collections.unmodifiableMap(flags);
    }

    /**
     * {@return command translation key}
     *
     * @since 2.0.0
     */
    public String description() {
        return description;
    }

    /**
     * Translation key for a positional argument or flag.
     *
     * @param key argument name or switch literal
     * @return argument translation key
     * @since 2.0.0
     */
    public String argumentDescription(String key) {
        return descriptions.getOrDefault(key, "commands." + path.replace(' ', '.') + ".arguments." + key);
    }

    /**
     * {@return whether a handler is present}
     *
     * @since 2.0.0
     */
    public boolean isExecutable() {
        return action != null;
    }

    /**
     * {@return whether help is enabled}
     *
     * @since 2.0.0
     */
    public boolean hasHelp() {
        return help;
    }

    /**
     * {@return whether the group accepts a help page directly after its literal}
     *
     * @since 2.0.0
     */
    public boolean hasPagedHelp() {
        return paged;
    }

    /**
     * {@return whether this is a generated route}
     *
     * @since 2.0.0
     */
    public boolean isGenerated() {
        return generated;
    }

    /**
     * Suppresses this subtree in discovery without revoking execution.
     *
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> hidden() {
        checkMutable();
        hidden = true;
        return this;
    }

    /**
     * Checks all ancestral discovery rules.
     *
     * @param source current sender
     * @param filter additional discovery rule
     * @return whether discovery rules allow this declaration
     * @since 2.0.0
     */
    public boolean isDiscoverable(S source, BiPredicate<S, OrdelCommand<S>> filter) {
        return !hidden && filter.test(source, this) && (parent == null || parent.isDiscoverable(source, filter));
    }

    /**
     * Adds alternate literal names.
     *
     * @param aliases alternate literals
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> aliases(String... aliases) {
        checkMutable();
        for (var alias : aliases) names.add(validateName(alias));
        return this;
    }

    /**
     * Overrides the canonical translation key.
     *
     * @param key translation key
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> description(String key) {
        checkMutable();
        description = Objects.requireNonNull(key);
        return this;
    }

    /**
     * Overrides a parameter or flag translation key.
     *
     * @param name argument name or switch literal
     * @param key translation key
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> argumentDescription(String name, String key) {
        checkMutable();
        descriptions.put(name, Objects.requireNonNull(key));
        return this;
    }

    /**
     * A string also becomes the permission prefix for descendants.
     *
     * @param value named permission and descendant prefix
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> permission(String value) {
        permission(OrdelPermission.named(value));
        prefix = value;
        return this;
    }

    /**
     * Overrides this handler's permission only.
     *
     * @param value handler permission
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> permission(OrdelPermission value) {
        checkMutable();
        permission = Objects.requireNonNull(value);
        prefix = null;
        return this;
    }

    private String prefix() {
        return prefix != null ? prefix : parent == null ? name : parent.prefix() + "." + name;
    }

    /**
     * {@return effective permission}
     *
     * @since 2.0.0
     */
    public OrdelPermission permission() {
        return permission != null ? permission : OrdelPermission.named(prefix());
    }

    /**
     * Adds a sender restriction to this entire subtree.
     *
     * @param requirement additional sender restriction
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> requires(Predicate<S> requirement) {
        checkMutable();
        sender = sender.and(requirement);
        return this;
    }

    /**
     * Adds a runtime sender type restriction.
     *
     * @param type accepted source class
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> senderType(Class<? extends S> type) {
        return requires(type::isInstance);
    }

    private boolean accepts(S source) {
        return sender.test(source) && (parent == null || parent.accepts(source));
    }

    /**
     * Tests the effective sender restriction and actual permission at request time.
     *
     * @param source current sender
     * @return whether this handler is accessible
     * @since 2.0.0
     */
    public boolean canExecute(S source) {
        return accepts(source) && permission().allows(key -> check.test(source, key));
    }

    /**
     * Tests an additional flag permission.
     *
     * @param source current sender
     * @param literal declared literal
     * @return whether this switch is allowed
     * @since 2.0.0
     */
    public boolean canUseFlag(S source, String literal) {
        var rule = flags.get(literal);
        return rule != null && canExecute(source) && rule.allows(key -> check.test(source, key));
    }

    /**
     * Allows traversal to an accessible descendant even if this handler is restricted.
     *
     * @param source current sender
     * @return whether any handler in the subtree is accessible
     * @since 2.0.0
     */
    public boolean canReach(S source) {
        return isExecutable() && canExecute(source) || children.stream().anyMatch(child -> child.canReach(source));
    }

    /**
     * Declares a nested literal, with or without its own handler.
     *
     * @param name canonical literal
     * @return new child declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> command(String name) {
        checkMutable();
        var child = new OrdelCommand<>(this, name, check);
        children.add(child);
        return child;
    }

    /**
     * Configures nested literals and returns this declaration.
     *
     * @param name canonical literal
     * @param configure declaration callback
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> group(String name, Consumer<OrdelCommand<S>> configure) {
        configure.accept(command(name));
        return this;
    }

    /**
     * Appends a native required argument.
     *
     * @param name argument name
     * @param type native argument parser
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> required(String name, ArgumentType<?> type) {
        return parameter(validateName(name), type, false, "");
    }

    /**
     * Appends an optional argument without a default.
     *
     * @param name argument name
     * @param type native argument parser
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> optional(String name, ArgumentType<?> type) {
        return parameter(validateName(name), type, true, "");
    }

    /**
     * Appends a typed key with its required or optional policy.
     *
     * @param argument typed argument key
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> argument(OrdelArgument<?> argument) {
        return parameter(argument.name(), argument.type(), argument.optional(), argument.defaultLabel());
    }

    private OrdelCommand<S> parameter(String name, ArgumentType<?> type, boolean optional, String label) {
        checkMutable();
        parameters.add(new Parameter<>(name, Objects.requireNonNull(type), optional, label, null));
        return this;
    }

    /**
     * Sets the native completion provider for the preceding argument.
     *
     * @param suggestions completion provider
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> suggests(SuggestionProvider<S> suggestions) {
        checkMutable();
        var p = parameters.getLast();
        parameters.set(parameters.size() - 1, new Parameter<>(p.name, p.type, p.optional, p.defaultLabel,
            Objects.requireNonNull(suggestions)));
        return this;
    }

    /**
     * Adds a boolean switch. Supply the name without leading dashes.
     *
     * @param name switch name without leading dashes
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> flag(String name) {
        return flag(name, OrdelPermission.ANYONE);
    }

    /**
     * Adds a restricted switch. Switches follow positional values in declaration order.
     *
     * @param name switch name without leading dashes
     * @param permission additional permission
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> flag(String name, OrdelPermission permission) {
        checkMutable();
        if (flags.putIfAbsent("--" + validateName(name), Objects.requireNonNull(permission)) != null) {
            throw new IllegalArgumentException("Duplicate flag " + name);
        }
        return this;
    }

    /**
     * Tests a parsed switch without scanning raw user input.
     *
     * @param context current Brigadier invocation
     * @param name switch name without leading dashes
     * @return whether the invocation includes this switch
     * @since 2.0.0
     */
    public static boolean hasFlag(CommandContext<?> context, String name) {
        return context.getNodes().stream().anyMatch(n -> n.getNode().getName().equals("--" + name));
    }

    /**
     * Sets the native handler.
     *
     * @param command execution callback
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> executes(Command<S> command) {
        checkMutable();
        if (action != null) throw new IllegalArgumentException("Duplicate handler " + path);
        action = Objects.requireNonNull(command);
        return this;
    }

    /**
     * Restricts the sender and supplies its checked type to the handler.
     *
     * @param <P> accepted sender subtype
     * @param type accepted source class
     * @param handler typed execution callback
     * @return this declaration
     * @since 2.0.0
     */
    public <P extends S> OrdelCommand<S> executes(Class<P> type, MappedHandler<S, P> handler) {
        return senderType(type).executes(context -> {
            handler.accept(type.cast(context.getSource()), context);
            return Command.SINGLE_SUCCESS;
        });
    }

    /**
     * Handler that may reject native arguments during resolution.
     *
     * @param <S> native source type
     * @param <T> mapped sender type
     * @since 2.0.0
     */
    @FunctionalInterface
    public interface MappedHandler<S, T> {
        /**
         * Executes an authorized invocation.
         *
         * @param sender mapped sender
         * @param context native invocation
         * @throws CommandSyntaxException when an argument cannot be resolved
         * @since 2.0.0
         */
        void accept(T sender, CommandContext<S> context) throws CommandSyntaxException;
    }

    /**
     * Maps the accepted source for the handler while retaining the native argument context.
     * Access checks and suggestion providers still receive the original source.
     *
     * @param <T> mapped sender type
     * @param mapper source conversion
     * @param handler command action
     * @return this declaration
     * @since 2.0.0
     */
    public <T> OrdelCommand<S> executesMapped(Function<S, T> mapper, MappedHandler<S, T> handler) {
        return executes(context -> {
            handler.accept(mapper.apply(context.getSource()), context);
            return Command.SINGLE_SUCCESS;
        });
    }

    /**
     * Accepts a page number directly after the group and adds aliases to its generated help command.
     * The group must have no other handler or arguments.
     *
     * @param aliases extra literals for help
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> pagedHelp(String... aliases) {
        bareHelp();
        paged = true;
        pageAliases = List.of(aliases);
        return this;
    }

    /**
     * Enables the host's help and search routes.
     *
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> autoHelp() {
        checkMutable();
        help = true;
        return this;
    }

    /**
     * Also runs help with no arguments. A separate handler then conflicts.
     *
     * @return this declaration
     * @since 2.0.0
     */
    public OrdelCommand<S> bareHelp() {
        autoHelp();
        bare = true;
        return this;
    }

    void freeze(Consumer<OrdelCommand<S>> installHelp) {
        checkMutable();
        if (!names.contains(display)) throw new IllegalArgumentException("Unknown display alias " + display);
        if (hasHelp()) {
            int first = children.size();
            installHelp.accept(this);
            if (children.size() == first) throw new IllegalStateException("Missing help installer");
            var route = children.get(first);
            route.generated = true;
            if (paged) {
                if (!parameters.isEmpty() || !flags.isEmpty()) {
                    throw new IllegalArgumentException("Page conflicts with arguments on " + path);
                }
                route.aliases(pageAliases.toArray(String[]::new));
                parameters.addAll(route.parameters);
            }
            if (bare) {
                executes(Objects.requireNonNull(route.action, "Help route must be executable"));
                permission = route.permission();
            }
        }
        var used = new HashSet<String>();
        for (var child : children) {
            for (var alias : child.names) {
                if (!used.add(alias)) throw new IllegalArgumentException("Duplicate literal " + alias);
            }
            child.generated |= generated;
            child.freeze(installHelp);
        }
        if (action == null && (children.isEmpty() || !parameters.isEmpty() || !flags.isEmpty())) {
            throw new IllegalArgumentException("Missing handler " + path);
        }
        boolean optional = false;
        boolean greedy = false;
        var keys = new HashSet<>(flags.keySet());
        for (var p : parameters) {
            if (greedy || optional && !p.optional || !used.add(p.name) || !keys.add(p.name)) {
                throw new IllegalArgumentException("Invalid argument " + path + " " + p.name);
            }
            optional = p.optional;
            greedy = p.type instanceof StringArgumentType string
                && string.getType() == StringArgumentType.StringType.GREEDY_PHRASE;
        }
        if (greedy && !flags.isEmpty() || !keys.containsAll(descriptions.keySet())) {
            throw new IllegalArgumentException("Inconsistent argument metadata " + path);
        }
        if (permission == null) permission = OrdelPermission.named(prefix());
        frozen = true;
    }
}
