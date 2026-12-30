/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.bukkit.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

/** The bridge resolves this wrapper relative to the test server's package. */
public final class VanillaCommandWrapper extends Command {
    public final CommandDispatcher<Object> dispatcher;

    public VanillaCommandWrapper(Commands commands, CommandNode<Object> node) {
        super(node.getName());
        dispatcher = commands.getDispatcher();
    }

    public static Source getListener(CommandSender sender) {
        return new Source(sender);
    }

    public record Source(CommandSender getBukkitSender) {}

    public static final class Commands {
        private final CommandDispatcher<Object> dispatcher = new CommandDispatcher<>();

        public CommandDispatcher<Object> getDispatcher() {
            return dispatcher;
        }
    }

    @Override
    public boolean execute(@NotNull CommandSender sender, @NotNull String label, @NotNull String[] args) {
        throw new UnsupportedOperationException();
    }
}
