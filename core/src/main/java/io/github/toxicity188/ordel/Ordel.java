/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel;

import io.github.toxicity188.ordel.message.CommandMessages;
import io.github.toxicity188.ordel.sender.SenderAdapter;
import org.incendo.cloud.CommandManager;

import java.io.IOException;

/**
 * Command services bound to one caller-owned manager. Register on its lifecycle thread.
 *
 * @param <C> command sender type
 * @since 1.0.0
 */
public final class Ordel<C> {
    private final CommandManager<C> manager;
    private final CommandMessages<C> messages;
    private final HelpRenderer<C> help;

    Ordel(CommandManager<C> manager, SenderAdapter<C> adapter, CommandMessages<C> messages, int size,
          java.util.function.BiPredicate<C, org.incendo.cloud.Command<C>> visible, String pluginName, String version) {
        this.manager = manager;
        this.messages = messages;
        help = new HelpRenderer<>(this, adapter, size, visible, pluginName, version);
    }

    /**
     * Starts an engine configuration.
     * {@snippet :
     * var builder = Ordel.builder(manager);
     * }
     * @param <C>     command sender type
     * @param manager caller-owned Cloud manager
     * @return a new builder for this manager
     * @since 1.0.0
     */
    public static <C> OrdelBuilder<C> builder(CommandManager<C> manager) {
        return new OrdelBuilder<>(manager);
    }

    /**
     * Returns the authority for parsing, permissions and execution.
     * {@snippet :
     * var executor = engine.manager().commandExecutor();
     * }
     * @return the caller-owned Cloud manager
     * @since 1.0.0
     */
    public CommandManager<C> manager() {
        return manager;
    }

    /**
     * Starts a root declaration.
     * {@snippet :
     * var tools = engine.command("tools").aliases("t");
     * }
     * @param name canonical name
     * @return a new detached declaration
     * @since 1.0.0
     */
    public CommandGroup<C> command(String name) {
        return new CommandGroup<>(this, name);
    }

    /**
     * Accesses translations across language reloads.
     * {@snippet :
     * engine.messages().info(sender, "messages.ready");
     * }
     * @return the live message service
     * @since 1.0.0
     */
    public CommandMessages<C> messages() {
        return messages;
    }

    /**
     * Accesses recipient-specific help.
     * {@snippet :
     * var page = engine.help().render(sender, "tools", 1);
     * }
     * @return the help renderer
     * @since 1.0.0
     */
    public HelpRenderer<C> help() {
        return help;
    }

    /**
     * Reloads language definitions while preserving existing commands.
     * {@snippet :
     * engine.reloadLanguage();
     * }
     * @throws IOException if reading or saving language data fails
     * @since 1.0.0
     */
    public void reloadLanguage() throws IOException {
        messages.reload();
    }
}
