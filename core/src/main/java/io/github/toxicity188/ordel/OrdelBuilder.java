/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel;

import org.jetbrains.annotations.Nullable;

import io.github.toxicity188.ordel.sender.SenderAdapter;
import io.github.toxicity188.ordel.message.*;
import io.github.toxicity188.lexel.LexelBuilder;
import org.incendo.cloud.Command;
import org.incendo.cloud.CommandManager;

import java.io.*;
import java.nio.file.Path;
import java.util.*;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

/**
 * Mutable single-threaded configuration for a caller-owned command manager.
 *
 * @param <C> command sender type
 * @since 1.0.0
 */
public final class OrdelBuilder<C> {
    private final CommandManager<C> manager;
    private final EnumMap<MessageType, String> headers = new EnumMap<>(Map.of(
        MessageType.INFO, "header.info", MessageType.WARN, "header.warn", MessageType.ERROR, "header.error"));
    private @Nullable SenderAdapter<C> adapter;
    private byte @Nullable [] defaults;
    private @Nullable Path path;
    private int pageSize = 5;
    private String pluginName = "";
    private String pluginVersion = "";

    /**
     * Supplies literal application identity values for help templates.
     * {@snippet :
     * builder.helpIdentity("Tools", "1.0");
     * }
     * @param name    canonical name
     * @param version application version
     * @return this builder
     * @since 1.0.0
     */
    public OrdelBuilder<C> helpIdentity(String name, String version) {
        pluginName = Objects.requireNonNull(name);
        pluginVersion = Objects.requireNonNull(version);
        return this;
    }

    private Consumer<LexelBuilder<CommandMessages.Recipient<C>>> customize = builder -> {
    };
    private @Nullable Consumer<Throwable> logger;
    private BiPredicate<C, Command<C>> visible = (sender, command) -> true;

    /**
     * Adds an application-specific visibility requirement to Cloud sender and permission checks.
     * {@snippet :
     * builder.helpFilter((sender, command) -> adapter.isPlayer(sender));
     * }
     * @param predicate extra recipient-specific visibility requirement
     * @return this builder
     * @since 1.0.0
     */
    public OrdelBuilder<C> helpFilter(BiPredicate<C, Command<C>> predicate) {
        visible = Objects.requireNonNull(predicate);
        return this;
    }

    /**
     * Configures each candidate Lexel engine before linking the language dictionary.
     * {@snippet :
     * builder.lexel(lexel -> lexel.dictionary(d -> d.put("app.name", "Tools")));
     * }
     * @param configure callback for each Lexel builder
     * @return this builder
     * @since 1.0.0
     */
    public OrdelBuilder<C> lexel(Consumer<LexelBuilder<CommandMessages.Recipient<C>>> configure) {
        customize = Objects.requireNonNull(configure);
        return this;
    }

    /**
     * Installs Ordel handlers for standard Cloud exceptions at build time. Later Cloud registrations take precedence.
     * {@snippet :
     * builder.exceptionHandlers(error -> logger.log(Level.SEVERE, "Command failed", error));
     * }
     * @param logger receiver for the original execution failure
     * @return this builder
     * @since 1.0.0
     */
    public OrdelBuilder<C> exceptionHandlers(Consumer<Throwable> logger) {
        this.logger = Objects.requireNonNull(logger);
        return this;
    }

    OrdelBuilder(CommandManager<C> manager) {
        this.manager = Objects.requireNonNull(manager);
    }

    /**
     * Configures delivery and recipient locale lookup.
     * {@snippet :
     * builder.senderAdapter(adapter);
     * }
     * @param value configured value
     * @return this builder
     * @since 1.0.0
     */
    public OrdelBuilder<C> senderAdapter(SenderAdapter<C> value) {
        adapter = Objects.requireNonNull(value);
        return this;
    }

    /**
     * Selects a live file for versioned reconciliation.
     * {@snippet :
     * builder.language(dataDirectory.resolve("lang.yml"));
     * }
     * @param value configured value
     * @return this builder
     * @since 1.0.0
     */
    public OrdelBuilder<C> language(Path value) {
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
     * @param stream caller-owned stream containing the complete default document
     * @return this builder
     * @throws IOException if reading or saving language data fails
     * @since 1.0.0
     */
    public OrdelBuilder<C> defaults(InputStream stream) throws IOException {
        defaults = stream.readAllBytes();
        return this;
    }

    /**
     * Selects a literal dictionary key for a typed message.
     * {@snippet :
     * builder.header(MessageType.INFO, "header.notice");
     * }
     * @param type message presentation type
     * @param key  message or dictionary key
     * @return this builder
     * @since 1.0.0
     */
    public OrdelBuilder<C> header(MessageType type, String key) {
        headers.put(type, Objects.requireNonNull(key));
        return this;
    }

    /**
     * Removes the automatic header for this type.
     * {@snippet :
     * builder.disableHeader(MessageType.WARN);
     * }
     * @param type message presentation type
     * @return this builder
     * @since 1.0.0
     */
    public OrdelBuilder<C> disableHeader(MessageType type) {
        headers.remove(type);
        return this;
    }

    /**
     * Sets the number of visible entries per help page, from one to fifty.
     * {@snippet :
     * builder.pageSize(8);
     * }
     * @param size number of visible entries per page, from 1 to 50
     * @return this builder
     * @throws IllegalArgumentException if size is outside 1?50
     * @since 1.0.0
     */
    public OrdelBuilder<C> pageSize(int size) {
        if (size < 1 || size > 50) throw new IllegalArgumentException("Expected page size 1..50");
        pageSize = size;
        return this;
    }

    /**
     * Loads language definitions and creates a new engine.
     * {@snippet :
     * var engine = builder.senderAdapter(adapter).build();
     * }
     * @return new command engine
     * @throws IOException if reading or saving language data fails
     * @since 1.0.0
     */
    public Ordel<C> build() throws IOException {
        var bytes = defaults;
        if (bytes == null) try (var stream = Objects.requireNonNull(Ordel.class.getResourceAsStream("lang.yml"))) {
            bytes = stream.readAllBytes();
        }
        var senderAdapter = Objects.requireNonNull(adapter, "senderAdapter");
        var messages = new CommandMessages<>(senderAdapter, path, bytes, headers, customize);
        if (logger != null) CloudErrors.install(manager, senderAdapter, messages, logger);
        return new Ordel<>(manager, senderAdapter, messages, pageSize, visible, pluginName, pluginVersion);
    }
}
