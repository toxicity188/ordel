/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.paper;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.command.CommandSender;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Projects source types only. Preserve parsed values, shared children and the engine's disclosure checks. */
final class PaperCommandTree {
    private final Map<CommandNode<CommandSender>, CommandNode<CommandSourceStack>> children = new IdentityHashMap<>();

    LiteralCommandNode<CommandSourceStack> literal(LiteralCommandNode<CommandSender> node) {
        var result = new LiteralCommandNode<>(node.getName(), action(node),
            source -> node.canUse(source.getSender()), null, null, false) {
            @Override
            public CompletableFuture<Suggestions> listSuggestions(
                CommandContext<CommandSourceStack> context, SuggestionsBuilder builder
            ) {
                return node.listSuggestions(senderContext(context), builder);
            }
        };
        addChildren(node, result);
        return result;
    }

    private void addChildren(CommandNode<CommandSender> node, CommandNode<CommandSourceStack> target) {
        for (var child : node.getChildren()) {
            var converted = children.get(child);
            if (converted == null) {
                if (child instanceof ArgumentCommandNode<CommandSender, ?> argument) {
                    converted = new ArgumentCommandNode<>(child.getName(), argument.getType(), action(child),
                        source -> child.canUse(source.getSender()), null, null, false,
                        (context, builder) -> child.listSuggestions(senderContext(context), builder));
                    addChildren(child, converted);
                } else {
                    converted = literal((LiteralCommandNode<CommandSender>) child);
                }
                children.put(child, converted);
            }
            target.addChild(converted);
        }
    }

    private static Command<CommandSourceStack> action(CommandNode<CommandSender> node) {
        return context -> node.getCommand().run(senderContext(context));
    }

    @SuppressWarnings("unchecked")
    private static CommandContext<CommandSender> senderContext(CommandContext<CommandSourceStack> context) {
        return ((CommandContext<CommandSender>) (CommandContext<?>) context).copyFor(context.getSource().getSender());
    }
}
