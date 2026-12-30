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
import io.github.toxicity188.ordel.Ordel;
import io.github.toxicity188.ordel.argument.BukkitArgumentBindings;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.command.CommandSender;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/** Projects source types only. Preserve parsed values, shared children and the engine's disclosure checks. */
final class PaperCommandTree {
    private final BukkitArgumentBindings bindings = new BukkitArgumentBindings();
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
                    // The client cancels its pending request if a sibling also asks the server.
                    var provider = argument.getCustomSuggestions();
                    converted = new ArgumentCommandNode<>(child.getName(),
                        bindings.bind(child.getName(), argument.getType()), action(child),
                        source -> child.canUse(source.getSender()), null, null, false,
                        provider == null ? null : (context, builder) -> provider.getSuggestions(senderContext(context), builder));
                    addChildren(child, converted);
                } else {
                    converted = literal((LiteralCommandNode<CommandSender>) child);
                }
                children.put(child, converted);
            }
            target.addChild(converted);
        }
    }

    // Only visit the per-player copy. Keep integer pages on the server.
    static void prepareClient(CommandNode<?> node, String path, Ordel<CommandSender> ordel, CommandSender sender) {
        prepareClient(node, path, ordel, sender, Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    private static <S> void prepareClient(CommandNode<S> node, String path, Ordel<CommandSender> ordel,
                                          CommandSender sender, Set<CommandNode<?>> seen) {
        if (!seen.add(node)) return;
        node.getChildren().removeIf(child -> {
            if (!(child instanceof LiteralCommandNode<?>)) return false;
            var declaration = ordel.engine().commandOrNull(path + " " + child.getName());
            return declaration != null && !ordel.engine().isVisible(sender, declaration);
        });
        for (var child : node.getChildren()) {
            prepareClient(child, path + " " + child.getName(), ordel, sender, seen);
        }
        var page = node.getChild("page");
        if (!(page instanceof ArgumentCommandNode<?, ?>)) return;
        var route = ordel.engine().commandOrNull(path);
        if (route == null || !route.hasPagedHelp()) return;
        node.getChildren().removeIf(child -> child == page);
        int pages = ordel.help().pageCount(sender, route);
        for (int number = 1; number <= pages; number++) {
            var name = Integer.toString(number);
            if (ordel.engine().commandOrNull(path + " " + name) != null) continue;
            node.addChild(new LiteralCommandNode<>(name, page.getCommand(), page.getRequirement(), null, null, false));
        }
    }

    private Command<CommandSourceStack> action(CommandNode<CommandSender> node) {
        return context -> node.getCommand().run(senderContext(context));
    }

    private CommandContext<CommandSender> senderContext(CommandContext<CommandSourceStack> context) {
        return bindings.context(context, context.getSource().getSender());
    }
}
