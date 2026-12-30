/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.message;

import io.github.toxicity188.gaml.GamlBuilder;
import io.github.toxicity188.gaml.config.YamlConfig;
import io.github.toxicity188.gaml.tree.YamlMapping;
import io.github.toxicity188.lexel.ComponentTemplate;
import io.github.toxicity188.lexel.Lexel;
import io.github.toxicity188.lexel.LexelBuilder;
import io.github.toxicity188.lexel.config.ComponentDefinition;
import io.github.toxicity188.lexel.context.Context;
import io.github.toxicity188.lexel.gaml.LexelGaml;
import io.github.toxicity188.ordel.sender.OrdelSenderAdapter;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Nullable;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Live message service. Each render captures one language snapshot and sender locale.
 *
 * @param <S> command sender type
 * @since 1.0.0
 */
public final class OrdelMessages<S> {
    private final OrdelSenderAdapter<S> adapter;
    private final @Nullable Path path;
    private final byte[] defaults;
    private final Map<OrdelMessageType, String> headers;
    private final java.util.function.Consumer<LexelBuilder<Recipient<S>>> customize;
    private volatile Snapshot<S> snapshot;

    /**
     * Render-scoped input for custom Lexel placeholders and queries.
     *
     * @param sender live sender for this operation
     * @param locale captured locale, or null for default sources
     * @param <S> sender type
     * @since 1.0.0
     */
    public record Recipient<S>(S sender, @Nullable Locale locale) {
    }

    private record Snapshot<S>(Map<String, ComponentTemplate<Recipient<S>>> bodies, Map<OrdelMessageType, ComponentTemplate<Recipient<S>>> headers) {
    }

    /**
     * Compiles caller defaults synchronously. A null path selects in-memory operation.
     * {@snippet :
     * var messages = new OrdelMessages<>(adapter, path, defaults, headers, lexel -> {});
     * }
     *
     * @param adapter platform audience and locale mapping
     * @param path language file location
     * @param defaults UTF-8 default language document, copied on entry
     * @param headers dictionary keys indexed by message type, copied on entry
     * @param customize callback applied to each candidate engine
     * @throws IOException if reading or saving language data fails
     * @since 1.0.0
     */
    public OrdelMessages(OrdelSenderAdapter<S> adapter, @Nullable Path path, byte[] defaults, Map<OrdelMessageType, String> headers,
                           java.util.function.Consumer<LexelBuilder<Recipient<S>>> customize) throws IOException {
        this.adapter = Objects.requireNonNull(adapter);
        this.path = path;
        this.defaults = defaults.clone();
        this.headers = Map.copyOf(headers);
        this.customize = Objects.requireNonNull(customize);
        reload();
    }

    /**
     * Validates all templates before saving reconciled YAML and activating the snapshot.
     * {@snippet :
     * messages.reload();
     * }
     *
     * @throws IOException if reading or saving language data fails
     * @since 1.0.0
     */
    public synchronized void reload() throws IOException {
        var binder = LexelGaml.registerDefinitions(new GamlBuilder()).create();
        YamlConfig config = null;
        YamlMapping root;
        boolean save = false;
        if (path == null) {
            if (!(binder.parse(new String(defaults, StandardCharsets.UTF_8)).root() instanceof YamlMapping mapping))
                throw new IllegalArgumentException("Expected language mapping");
            root = mapping;
        } else {
            config = YamlConfig.builder(path).gaml(binder).defaults(new ByteArrayInputStream(defaults))
                .versionPath("config-version").autoSave(false).autoUpdate(false).backup(true).build();
            save = config.update().changed() || Files.notExists(path);
            root = config.root();
        }
        if (!(root.entries().get("config-version") instanceof io.github.toxicity188.gaml.tree.YamlScalar scalar)
            || !(scalar.value() instanceof Number)) throw new IllegalArgumentException("Expected numeric config-version");
        for (var section : List.of("dictionary", "help", "commands", "messages", "errors"))
            if (!(root.entries().get(section) instanceof YamlMapping)) throw new IllegalArgumentException("Expected mapping at " + section);
        var dictionary = new LinkedHashMap<String, ComponentDefinition>();
        if (root.entries().get("dictionary") instanceof YamlMapping mapping)
            mapping.entries().forEach((key, node) -> dictionary.put(key, Objects.requireNonNull(binder.fromYamlTree(node, ComponentDefinition.class), key)));
        else throw new IllegalArgumentException("Expected dictionary mapping");
        var lexel = Lexel.<Recipient<S>>builder();
        customize.accept(lexel);
        var engine = lexel.localeProvider(Recipient::locale)
            .dictionary(builder -> builder.putAll(dictionary)).create();
        var compiledHeaders = new EnumMap<OrdelMessageType, ComponentTemplate<Recipient<S>>>(OrdelMessageType.class);
        headers.forEach((type, key) -> compiledHeaders.put(type, Objects.requireNonNull(engine.dictionary().get(key), key)));
        var bodies = new HashMap<String, ComponentTemplate<Recipient<S>>>();
        class Reader {
            void read(String prefix, YamlMapping mapping) {
                mapping.entries().forEach((key, node) -> {
                    if (prefix.isEmpty() && (key.equals("dictionary") || key.equals("config-version"))) return;
                    var id = prefix + key;
                    if (node instanceof YamlMapping nested && !nested.contains("value") && !nested.contains("lang")) read(id + ".", nested);
                    else {
                        try {
                            var template = engine.parse(Objects.requireNonNull(binder.fromYamlTree(node, ComponentDefinition.class)));
                            if (bodies.putIfAbsent(id, template) != null) throw new IllegalArgumentException("Duplicate key");
                        } catch (RuntimeException ex) {
                            throw new IllegalArgumentException("Invalid message " + id, ex);
                        }
                    }
                });
            }
        }
        new Reader().read("", root);
        for (var required : List.of("help.header", "help.entry", "help.argument", "help.footer"))
            if (!bodies.containsKey(required)) throw new IllegalArgumentException("Missing message " + required);
        var candidate = new Snapshot<>(Map.copyOf(bodies), Map.copyOf(compiledHeaders));
        if (save) {
            Files.createDirectories(path.toAbsolutePath().getParent());
            config.save();
        }
        snapshot = candidate;
    }

    /**
     * Renders a body with an optional header. Spacing belongs to the header.
     * {@snippet :
     * var result = messages.render(OrdelMessageType.INFO, "messages.ready", sender, context);
     * }
     *
     * @param type message presentation type
     * @param key message or dictionary key
     * @param sender current command sender
     * @param context literal and component template variables
     * @return rendered Adventure component
     * @throws IllegalArgumentException if the message key is absent
     * @since 1.0.0
     */
    public Component render(OrdelMessageType type, String key, S sender, Context context) {
        return session(sender).render(type, key, context);
    }

    /**
     * Captures translations and locale for one multi-part operation.
     * {@snippet :
     * var session = messages.session(sender);
     * }
     *
     * @param sender current command sender
     * @return render session with a captured locale and snapshot
     * @since 1.0.0
     */
    public Session session(S sender) {
        return new Session(snapshot, new Recipient<>(sender, adapter.locale(sender)));
    }

    /**
     * Looks up a raw optional message. A malformed template or failing resolver propagates its error.
     * {@snippet :
     * var result = messages.find("messages.ready", sender, context);
     * }
     *
     * @param key message or dictionary key
     * @param sender current command sender
     * @param context literal and component template variables
     * @return rendered component when the key exists
     * @since 1.0.0
     */
    public Optional<Component> find(String key, S sender, Context context) {
        var current = session(sender);
        return current.contains(key) ? Optional.of(current.render(key, context)) : Optional.empty();
    }

    /**
     * Immutable view for one recipient.
     *
     * @since 1.0.0
     */
    public final class Session {
        private final Snapshot<S> current;
        private final Recipient<S> recipient;

        private Session(Snapshot<S> current, Recipient<S> recipient) {
            this.current = current;
            this.recipient = recipient;
        }

        /**
         * Checks whether this snapshot defines a message key.
         * {@snippet :
         * boolean available = session.contains("messages.ready");
         * }
         *
         * @param key message or dictionary key
         * @return whether the key exists
         * @since 1.0.0
         */
        public boolean contains(String key) {
            return current.bodies.containsKey(key);
        }

        /**
         * Renders a body and optional header from this snapshot.
         * {@snippet :
         * var result = session.render(OrdelMessageType.INFO, "messages.ready", context);
         * }
         *
         * @param type message presentation type
         * @param key message or dictionary key
         * @param context literal and component template variables
         * @return rendered Adventure component
         * @throws IllegalArgumentException if the message key is absent
         * @since 1.0.0
         */
        public Component render(OrdelMessageType type, String key, Context context) {
            var template = current.bodies.get(key);
            if (template == null) throw new IllegalArgumentException("Missing message " + key);
            return decorate(type, template.build(recipient, context), context);
        }

        /**
         * Composes a header and an existing component as siblings.
         * {@snippet :
         * var styled = session.decorate(OrdelMessageType.INFO, Component.text("Ready"), context);
         * }
         *
         * @param type message presentation type
         * @param body body component whose styles and events are preserved
         * @param context literal and component template variables
         * @return rendered Adventure component
         * @since 1.0.0
         */
        public Component decorate(OrdelMessageType type, Component body, Context context) {
            var header = type == OrdelMessageType.RAW ? null : current.headers.get(type);
            return header == null ? body : Component.empty().append(header.build(recipient, context)).append(body);
        }

        /**
         * Renders raw content.
         * {@snippet :
         * var result = session.render("messages.ready", context);
         * }
         *
         * @param key message or dictionary key
         * @param context literal and component template variables
         * @return rendered Adventure component
         * @throws IllegalArgumentException if the message key is absent
         * @since 1.0.0
         */
        public Component render(String key, Context context) {
            return render(OrdelMessageType.RAW, key, context);
        }

        /**
         * Renders raw content with an empty context.
         * {@snippet :
         * var result = session.render("messages.ready");
         * }
         *
         * @param key message or dictionary key
         * @return rendered Adventure component
         * @throws IllegalArgumentException if the message key is absent
         * @since 1.0.0
         */
        public Component render(String key) {
            return render(key, Context.empty());
        }
    }

    /**
     * Sends a rendered message to the mapped audience.
     * {@snippet :
     * messages.send(OrdelMessageType.INFO, "messages.ready", sender, context);
     * }
     *
     * @param type message presentation type
     * @param key message or dictionary key
     * @param sender current command sender
     * @param context literal and component template variables
     * @throws IllegalArgumentException if the message key is absent
     * @since 1.0.0
     */
    public void send(OrdelMessageType type, String key, S sender, Context context) {
        adapter.audience(sender).sendMessage(render(type, key, sender, context));
    }

    /**
     * Uses an empty context.
     * {@snippet :
     * var result = messages.render(OrdelMessageType.INFO, "messages.ready", sender);
     * }
     *
     * @param type message presentation type
     * @param key message or dictionary key
     * @param sender current command sender
     * @return rendered Adventure component
     * @throws IllegalArgumentException if the message key is absent
     * @since 1.0.0
     */
    public Component render(OrdelMessageType type, String key, S sender) {
        return render(type, key, sender, Context.empty());
    }

    /**
     * Uses the body without a header.
     * {@snippet :
     * var result = messages.render("messages.ready", sender, context);
     * }
     *
     * @param key message or dictionary key
     * @param sender current command sender
     * @param context literal and component template variables
     * @return rendered Adventure component
     * @throws IllegalArgumentException if the message key is absent
     * @since 1.0.0
     */
    public Component render(String key, S sender, Context context) {
        return render(OrdelMessageType.RAW, key, sender, context);
    }

    /**
     * Uses the body without a header and an empty context.
     * {@snippet :
     * var result = messages.render("messages.ready", sender);
     * }
     *
     * @param key message or dictionary key
     * @param sender current command sender
     * @return rendered Adventure component
     * @throws IllegalArgumentException if the message key is absent
     * @since 1.0.0
     */
    public Component render(String key, S sender) {
        return render(key, sender, Context.empty());
    }

    /**
     * Uses an empty context.
     * {@snippet :
     * messages.send(OrdelMessageType.INFO, "messages.ready", sender);
     * }
     *
     * @param type message presentation type
     * @param key message or dictionary key
     * @param sender current command sender
     * @throws IllegalArgumentException if the message key is absent
     * @since 1.0.0
     */
    public void send(OrdelMessageType type, String key, S sender) {
        send(type, key, sender, Context.empty());
    }

    /**
     * Uses the body without a header.
     * {@snippet :
     * messages.send("messages.ready", sender, context);
     * }
     *
     * @param key message or dictionary key
     * @param sender current command sender
     * @param context literal and component template variables
     * @throws IllegalArgumentException if the message key is absent
     * @since 1.0.0
     */
    public void send(String key, S sender, Context context) {
        send(OrdelMessageType.RAW, key, sender, context);
    }

    /**
     * Uses the body without a header and an empty context.
     * {@snippet :
     * messages.send("messages.ready", sender);
     * }
     *
     * @param key message or dictionary key
     * @param sender current command sender
     * @throws IllegalArgumentException if the message key is absent
     * @since 1.0.0
     */
    public void send(String key, S sender) {
        send(key, sender, Context.empty());
    }

    /**
     * Sends an informational message.
     * {@snippet :
     * messages.info(sender, "messages.ready", context);
     * }
     *
     * @param sender current command sender
     * @param key message or dictionary key
     * @param context literal and component template variables
     * @since 1.0.0
     */
    public void info(S sender, String key, Context context) {
        send(OrdelMessageType.INFO, key, sender, context);
    }

    /**
     * Sends an informational message with an empty context.
     * {@snippet :
     * messages.info(sender, "messages.ready");
     * }
     *
     * @param sender current command sender
     * @param key message or dictionary key
     * @since 1.0.0
     */
    public void info(S sender, String key) {
        info(sender, key, Context.empty());
    }

    /**
     * Sends a warning message.
     * {@snippet :
     * messages.warn(sender, "messages.ready", context);
     * }
     *
     * @param sender current command sender
     * @param key message or dictionary key
     * @param context literal and component template variables
     * @since 1.0.0
     */
    public void warn(S sender, String key, Context context) {
        send(OrdelMessageType.WARN, key, sender, context);
    }

    /**
     * Sends a warning message with an empty context.
     * {@snippet :
     * messages.warn(sender, "messages.ready");
     * }
     *
     * @param sender current command sender
     * @param key message or dictionary key
     * @since 1.0.0
     */
    public void warn(S sender, String key) {
        warn(sender, key, Context.empty());
    }

    /**
     * Sends an error message.
     * {@snippet :
     * messages.error(sender, "messages.ready", context);
     * }
     *
     * @param sender current command sender
     * @param key message or dictionary key
     * @param context literal and component template variables
     * @since 1.0.0
     */
    public void error(S sender, String key, Context context) {
        send(OrdelMessageType.ERROR, key, sender, context);
    }

    /**
     * Sends an error message with an empty context.
     * {@snippet :
     * messages.error(sender, "messages.ready");
     * }
     *
     * @param sender current command sender
     * @param key message or dictionary key
     * @since 1.0.0
     */
    public void error(S sender, String key) {
        error(sender, key, Context.empty());
    }
}
