/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel;

import io.github.toxicity188.lexel.LexelBuilder;
import io.github.toxicity188.ordel.engine.OrdelCommand;
import io.github.toxicity188.ordel.help.OrdelHelpRenderer;
import io.github.toxicity188.ordel.help.OrdelUsageToken;
import io.github.toxicity188.ordel.message.*;
import io.github.toxicity188.ordel.sender.OrdelSenderAdapter;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.Style;
import org.jetbrains.annotations.Nullable;

import java.io.*;
import java.nio.file.Path;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

/**
 * Mutable single-threaded configuration for one command engine.
 *
 * @param <S> command sender type
 * @since 1.0.0
 */
public final class OrdelBuilder<S> {
    private final Map<OrdelUsageToken, Style> styles = new EnumMap<>(OrdelUsageToken.class);
    private boolean showPermissions;
    private boolean canonicalSuggestions;
    private BiFunction<Integer, List<Component>, List<Component>> helpHeader = (page, lines) -> lines;
    private BiConsumer<Audience, List<Component>> delivery = (audience, lines) -> lines.forEach(audience::sendMessage);
    private final EnumMap<OrdelMessageType, String> headers = new EnumMap<>(Map.of(
        OrdelMessageType.INFO, "header.info", OrdelMessageType.WARN, "header.warn", OrdelMessageType.ERROR, "header.error"));
    private final OrdelSenderAdapter<S> adapter;
    private byte @Nullable [] defaults;
    private @Nullable Path path;
    private int pageSize = 5;
    private String pluginName = "";
    private String pluginVersion = "";

    /**
     * Transforms the localized header and optional first-page components before delivery.
     *
     * @param header receives the resolved one-based page and immutable header lines
     * @return this builder
     * @since 2.0.0
     */
    public OrdelBuilder<S> helpHeader(BiFunction<Integer, List<Component>, List<Component>> header) {
        helpHeader = Objects.requireNonNull(header);
        return this;
    }

    /**
     * Delivers a complete rendered page in one callback, including search results.
     *
     * @param consumer receives the audience and immutable lines
     * @return this builder
     * @since 2.0.0
     */
    public OrdelBuilder<S> helpDelivery(BiConsumer<Audience, List<Component>> consumer) {
        delivery = Objects.requireNonNull(consumer);
        return this;
    }

    /**
     * Suggests the canonical literal path without trailing whitespace, even when displaying aliases.
     *
     * @return this builder
     * @since 2.0.0
     */
    public OrdelBuilder<S> canonicalSuggestions() {
        canonicalSuggestions = true;
        return this;
    }

    /**
     * Supplies literal application identity values for help templates.
     * {@snippet :
     * builder.helpIdentity("Tools", "1.0");
     * }
     *
     * @param name canonical name
     * @param version application version
     * @return this builder
     * @since 1.0.0
     */
    public OrdelBuilder<S> helpIdentity(String name, String version) {
        pluginName = Objects.requireNonNull(name);
        pluginVersion = Objects.requireNonNull(version);
        return this;
    }

    private Consumer<LexelBuilder<OrdelMessages.Recipient<S>>> customize = builder -> {
    };
    private Consumer<Throwable> logger = error -> System.getLogger("Ordel").log(System.Logger.Level.ERROR, "Command failed", error);
    private BiPredicate<S, OrdelCommand<S>> visible = (sender, command) -> true;

    /**
     * Adds a discovery filter after the sender and permission checks.
     * {@snippet :
     * builder.helpFilter((sender, command) -> adapter.isPlayer(sender));
     * }
     *
     * @param predicate extra recipient-specific visibility requirement
     * @return this builder
     * @since 1.0.0
     */
    public OrdelBuilder<S> helpFilter(BiPredicate<S, OrdelCommand<S>> predicate) {
        visible = Objects.requireNonNull(predicate);
        return this;
    }

    /**
     * Configures each candidate Lexel engine before linking the language dictionary.
     * {@snippet :
     * builder.lexel(lexel -> lexel.dictionary(d -> d.put("app.name", "Tools")));
     * }
     *
     * @param configure callback for each Lexel builder
     * @return this builder
     * @since 1.0.0
     */
    public OrdelBuilder<S> lexel(Consumer<LexelBuilder<OrdelMessages.Recipient<S>>> configure) {
        customize = Objects.requireNonNull(configure);
        return this;
    }

    /**
     * Reports execution and rendering failures without exposing their details to senders.
     * {@snippet :
     * builder.errorLogger(error -> logger.log(Level.SEVERE, "Command failed", error));
     * }
     *
     * @param logger receiver for the original execution failure
     * @return this builder
     * @since 1.0.0
     */
    public OrdelBuilder<S> errorLogger(Consumer<Throwable> logger) {
        this.logger = Objects.requireNonNull(logger);
        return this;
    }

    OrdelBuilder(OrdelSenderAdapter<S> adapter) {
        this.adapter = Objects.requireNonNull(adapter);
    }

    /**
     * Overrides the token style shared by help and invalid usage.
     *
     * @param kind usage token kind
     * @param style Adventure style for the token
     * @return this builder
     * @since 2.0.0
     */
    public OrdelBuilder<S> usageStyle(OrdelUsageToken kind, Style style) {
        styles.put(kind, Objects.requireNonNull(style));
        return this;
    }

    /**
     * Includes permitted handler and switch permission labels in hover text.
     *
     * @return this builder
     * @since 2.0.0
     */
    public OrdelBuilder<S> showPermissions() {
        showPermissions = true;
        return this;
    }

    /**
     * Selects a live file for versioned reconciliation.
     * {@snippet :
     * builder.language(dataDirectory.resolve("lang.yml"));
     * }
     *
     * @param value configured value
     * @return this builder
     * @since 1.0.0
     */
    public OrdelBuilder<S> language(Path value) {
        path = Objects.requireNonNull(value);
        return this;
    }

    /**
     * Reads the full default language document without closing the stream.
     * {@snippet :
     * try (var stream = Files.newInputStream(defaultFile)) {
     *     builder.defaults(stream);
     * }
     * }
     *
     * @param stream caller-owned stream containing the complete default document
     * @return this builder
     * @throws IOException if reading or saving language data fails
     * @since 1.0.0
     */
    public OrdelBuilder<S> defaults(InputStream stream) throws IOException {
        defaults = stream.readAllBytes();
        return this;
    }

    /**
     * Selects a literal dictionary key for a typed message.
     * {@snippet :
     * builder.header(OrdelMessageType.INFO, "header.notice");
     * }
     *
     * @param type message presentation type
     * @param key message or dictionary key
     * @return this builder
     * @since 1.0.0
     */
    public OrdelBuilder<S> header(OrdelMessageType type, String key) {
        headers.put(type, Objects.requireNonNull(key));
        return this;
    }

    /**
     * Removes the automatic header for this type.
     * {@snippet :
     * builder.disableHeader(OrdelMessageType.WARN);
     * }
     *
     * @param type message presentation type
     * @return this builder
     * @since 1.0.0
     */
    public OrdelBuilder<S> disableHeader(OrdelMessageType type) {
        headers.remove(type);
        return this;
    }

    /**
     * Sets the number of visible entries per help page, from one to fifty.
     * {@snippet :
     * builder.pageSize(8);
     * }
     *
     * @param size number of visible entries per page, from 1 to 50
     * @return this builder
     * @throws IllegalArgumentException if size is outside 1?50
     * @since 1.0.0
     */
    public OrdelBuilder<S> pageSize(int size) {
        if (size < 1 || size > 50) throw new IllegalArgumentException("Expected page size 1..50");
        pageSize = size;
        return this;
    }

    /**
     * Loads language definitions and creates a new engine.
     * {@snippet :
     * var engine = builder.build();
     * }
     *
     * @return new command engine
     * @throws IOException if reading or saving language data fails
     * @since 1.0.0
     */
    public Ordel<S> build() throws IOException {
        var bytes = defaults;
        if (bytes == null) try (var stream = Objects.requireNonNull(Ordel.class.getResourceAsStream("lang.yml"))) {
            bytes = stream.readAllBytes();
        }
        var messages = new OrdelMessages<>(adapter, path, bytes, headers, customize);
        var help = new OrdelHelpRenderer.Settings(
            pageSize, pluginName, pluginVersion, styles, showPermissions, canonicalSuggestions, helpHeader, delivery
        );
        return new Ordel<>(adapter, messages, visible, logger, help);
    }
}
