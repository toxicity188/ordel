/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel;

import io.github.toxicity188.lexel.context.Context;
import io.github.toxicity188.ordel.engine.OrdelCommand;
import io.github.toxicity188.ordel.engine.OrdelEngine;
import io.github.toxicity188.ordel.help.OrdelHelpRenderer;
import io.github.toxicity188.ordel.message.OrdelMessageType;
import io.github.toxicity188.ordel.message.OrdelMessages;
import io.github.toxicity188.ordel.sender.OrdelSenderAdapter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import java.io.IOException;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

/**
 * A command engine and its live language service. Register before attaching to a host.
 * {@snippet :
 * var ordel = Ordel.builder(adapter).pageSize(8).build();
 * ordel.register("ping", root -> root.executes(context -> 1));
 * }
 *
 * @param <S> platform source type
 * @since 2.0.0
 */
public final class Ordel<S> {
    private final OrdelSenderAdapter<S> adapter;
    private final OrdelMessages<S> messages;
    private final OrdelEngine<S> engine;
    private final OrdelHelpRenderer<S> help;
    private final Consumer<Throwable> logger;

    Ordel(
        OrdelSenderAdapter<S> adapter,
        OrdelMessages<S> messages,
        BiPredicate<S, OrdelCommand<S>> filter,
        Consumer<Throwable> logger,
        OrdelHelpRenderer.Settings settings
    ) {
        this.adapter = adapter;
        this.messages = messages;
        this.logger = logger;
        engine = new OrdelEngine<>(adapter::hasPermission, filter, this::installHelp, this::handleFailure);
        help = new OrdelHelpRenderer<>(engine, messages, adapter, settings);
    }

    /**
     * Starts a single-threaded builder with a sender policy.
     *
     * @param <S> platform source type
     * @param adapter sender access and delivery policy
     * @return new builder
     * @since 2.0.0
     */
    public static <S> OrdelBuilder<S> builder(OrdelSenderAdapter<S> adapter) {
        return new OrdelBuilder<>(adapter);
    }

    /**
     * Registers an owned root and its aliases atomically.
     *
     * @param name canonical literal
     * @param configure declaration callback
     * @return registered root
     * @throws IllegalArgumentException if a name conflicts with an existing registration
     * @since 2.0.0
     */
    public OrdelCommand<S> register(String name, Consumer<OrdelCommand<S>> configure) {
        return engine.register(name, configure);
    }

    /**
     * Returns the Brigadier execution and registration API.
     *
     * @return owned command engine
     * @since 2.0.0
     */
    public OrdelEngine<S> engine() {
        return engine;
    }

    /**
     * {@return live message service}
     *
     * @since 2.0.0
     */
    public OrdelMessages<S> messages() {
        return messages;
    }

    /**
     * {@return help renderer}
     *
     * @since 2.0.0
     */
    public OrdelHelpRenderer<S> help() {
        return help;
    }

    /**
     * Reloads language data without changing registered commands.
     * Translations may style {@code [context:syntax]} and {@code [context:help]}.
     * Error messages fall back to English if a translation omits a required hint.
     *
     * @throws IOException if language data cannot be read or saved
     * @since 2.0.0
     */
    public void reloadLanguage() throws IOException {
        messages.reload();
    }

    private void installHelp(OrdelCommand<S> parent) {
        help.installHelp(parent);
    }

    private void report(Throwable cause) {
        try {
            logger.accept(cause);
        } catch (RuntimeException loggingFailure) {
            System.getLogger("Ordel").log(System.Logger.Level.ERROR, "Command logger failed", loggingFailure);
        }
    }

    private static boolean matchesHint(Component rendered, Component hint) {
        // Compaction removes child styles inherited from the surrounding template.
        return Objects.equals(rendered.clickEvent(), hint.clickEvent())
            && hint.style(rendered.style()).compact().equals(rendered.compact());
    }

    private void handleFailure(OrdelEngine.Failure<S> failure) {
        var source = failure.source();
        if (failure.cause() != null) report(failure.cause());
        Component result;
        try {
            var session = messages.session(source);
            Component body;
            Context context = Context.empty();
            try {
                String key;
                Component required = Component.empty();
                if (failure.cause() != null) {
                    key = "errors.execution";
                    body = Component.text("Command failed.");
                } else {
                    var route = failure.route();
                    var usage = help.errorUsage(source, route, session);
                    key = usage == null ? "errors.invalid" : "errors.syntax";
                    var link = usage == null ? help.helpLink(source, route) : Component.empty();
                    required = usage == null ? link : usage;
                    context = Context.builder().put("syntax", usage == null ? Component.empty() : usage).put("help", link).build();
                    body = usage == null ? Component.text("Invalid command. ").append(link) : Component.text("Usage: ").append(usage);
                }
                if (session.contains(key)) {
                    try {
                        var translated = session.render(key, context);
                        if (!translated.equals(Component.empty())
                            && (required.equals(Component.empty()) || translated.contains(required, Ordel::matchesHint))) {
                            body = translated;
                        }
                    } catch (RuntimeException brokenTranslation) {
                        report(brokenTranslation);
                    }
                }
            } catch (RuntimeException brokenTemplate) {
                report(brokenTemplate);
                body = Component.text(failure.cause() == null ? "Invalid command." : "Command failed.");
            }
            result = session.decorate(OrdelMessageType.ERROR, body, context);
        } catch (RuntimeException brokenHeader) {
            report(brokenHeader);
            result = Component.text(failure.cause() == null ? "Invalid command." : "Command failed.", NamedTextColor.RED);
        }
        try {
            adapter.audience(source).sendMessage(result);
        } catch (RuntimeException deliveryFailure) {
            report(deliveryFailure);
        }
    }
}
