/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.engine;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;

/**
 * Typed key for a Brigadier value. Only an omitted optional value invokes its default.
 * {@snippet :
 * var count = OrdelArgument.of("count", IntegerArgumentType.integer(1), Integer.class).optional(1);
 * root.argument(count).executes(context -> count.get(context));
 * }
 *
 * @param <T> resolved value type
 * @since 2.0.0
 */
public final class OrdelArgument<T> {
    private final String name;
    private final ArgumentType<?> type;
    private final Resolver<T> result;
    private final @Nullable Function<CommandContext<?>, T> fallback;
    private final String label;

    private OrdelArgument(String name, ArgumentType<?> type, Resolver<T> result,
                     @Nullable Function<CommandContext<?>, T> fallback, String label) {
        this.name = OrdelCommand.validateName(name);
        this.type = Objects.requireNonNull(type);
        this.result = Objects.requireNonNull(result);
        this.fallback = fallback;
        this.label = label;
    }

    /**
     * Declares a required argument. Use the boxed type for primitives.
     *
     * @param <T> parsed value type
     * @param name argument name
     * @param type native argument parser
     * @param result runtime class of the parsed value
     * @return required argument
     * @since 2.0.0
     */
    public static <T> OrdelArgument<T> of(String name, ArgumentType<T> type, Class<T> result) {
        Objects.requireNonNull(result);
        return resolved(name, type, (context, key) -> context.getArgument(key, result));
    }

    /**
     * Converts a parsed value using the current invocation.
     *
     * @param <T> resolved value type
     * @since 2.0.0
     */
    @FunctionalInterface
    public interface Resolver<T> {
        /**
         * Reads this argument from the invocation.
         *
         * @param context invocation containing the parsed value
         * @param name argument name
         * @return resolved value
         * @throws CommandSyntaxException if the value cannot be resolved
         * @since 2.0.0
         */
        T resolve(CommandContext<?> context, String name) throws CommandSyntaxException;
    }

    /**
     * Declares a parser whose result needs further resolution, such as an entity selector.
     *
     * @param <T> resolved value type
     * @param name argument name
     * @param type Brigadier parser or platform declaration
     * @param resolver reads the parsed value when the handler requests it
     * @return required argument
     * @since 2.0.0
     */
    public static <T> OrdelArgument<T> resolved(String name, ArgumentType<?> type, Resolver<T> resolver) {
        return new OrdelArgument<>(name, type, resolver, null, "");
    }

    /**
     * Returns an optional key whose default is safe to display.
     *
     * @param value static default
     * @return optional argument with the given default
     * @since 2.0.0
     */
    public OrdelArgument<T> optional(T value) {
        return new OrdelArgument<>(name, type, result, ignored -> value, Objects.requireNonNull(value).toString());
    }

    /**
     * Returns an optional key with a lazy, undisclosed default.
     *
     * @param supplier default for omitted input
     * @return optional argument with a lazy default
     * @since 2.0.0
     */
    public OrdelArgument<T> dynamic(Function<CommandContext<?>, T> supplier) {
        return new OrdelArgument<>(name, type, result, Objects.requireNonNull(supplier), "");
    }

    /**
     * Checks for a parsed argument, ignoring literals with the same name.
     *
     * @param context current invocation
     * @param name argument name
     * @return whether the argument was supplied
     * @since 2.0.0
     */
    public static boolean present(CommandContext<?> context, String name) {
        return context.getNodes().stream().anyMatch(n ->
            n.getNode() instanceof ArgumentCommandNode<?, ?> && n.getNode().getName().equals(name));
    }

    /**
     * Reads a native argument without applying defaults. A type mismatch still fails.
     *
     * @param <T> boxed result type
     * @param context current invocation
     * @param name argument name
     * @param type native result class
     * @return parsed value or null for omission
     * @since 2.0.0
     */
    public static <T> @Nullable T getOrNull(CommandContext<?> context, String name, Class<T> type) {
        return present(context, name) ? context.getArgument(name, type) : null;
    }

    /**
     * Resolves a string argument by enum name, ignoring case.
     *
     * @param <T> enum type
     * @param context current invocation
     * @param name argument name
     * @param type enum class
     * @return matching constant
     * @throws CommandSyntaxException if the input names no constant
     * @since 2.0.0
     */
    public static <T extends Enum<T>> T enumValue(CommandContext<?> context, String name, Class<T> type)
        throws CommandSyntaxException {
        var text = context.getArgument(name, String.class);
        for (var value : type.getEnumConstants()) {
            if (value.name().equalsIgnoreCase(text)) return value;
        }
        throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument().create();
    }

    /**
     * Filters dynamic string suggestions by prefix and quotes values that need escaping.
     *
     * @param <S> source type
     * @param values candidates for the current invocation
     * @return suggestion provider for a quotable string
     * @since 2.0.0
     */
    public static <S> SuggestionProvider<S> strings(Function<CommandContext<S>, Iterable<String>> values) {
        return (context, builder) -> {
            var prefix = builder.getRemainingLowerCase();
            for (var value : values.apply(context)) {
                var escaped = StringArgumentType.escapeIfRequired(value);
                if (value.toLowerCase(Locale.ROOT).startsWith(prefix) || escaped.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    builder.suggest(escaped);
                }
            }
            return builder.buildFuture();
        };
    }

    /**
     * Reads an invocation. A dynamic default is evaluated once per read of an omitted argument.
     *
     * @param context current Brigadier invocation
     * @return parsed value or configured default
     * @throws CommandSyntaxException if the parsed value cannot be resolved
     * @since 2.0.0
     */
    public T get(CommandContext<?> context) throws CommandSyntaxException {
        if (fallback != null && !present(context, name)) {
            return Objects.requireNonNull(fallback.apply(context));
        }
        return result.resolve(context, name);
    }

    /**
     * {@return argument name}
     *
     * @since 2.0.0
     */
    public String name() {
        return name;
    }

    /**
     * {@return Brigadier parser or platform declaration}
     *
     * @since 2.0.0
     */
    public ArgumentType<?> type() {
        return type;
    }

    /**
     * {@return whether omission is allowed}
     *
     * @since 2.0.0
     */
    public boolean optional() {
        return fallback != null;
    }

    /**
     * Empty for required or dynamically defaulted arguments.
     *
     * @return safe default text
     * @since 2.0.0
     */
    public String defaultLabel() {
        return label;
    }
}
