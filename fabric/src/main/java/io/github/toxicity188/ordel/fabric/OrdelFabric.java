/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.fabric;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.*;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.github.toxicity188.ordel.Ordel;
import io.github.toxicity188.ordel.OrdelBuilder;
import io.github.toxicity188.ordel.OrdelRegistration;
import io.github.toxicity188.ordel.engine.OrdelCommand;
import io.github.toxicity188.ordel.sender.OrdelSenderAdapter;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.platform.modcommon.MinecraftServerAudiences;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.*;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/** Fabric server integration for Minecraft 26.4.1. All named permissions require gamemaster access. */
public final class OrdelFabric {
    private OrdelFabric() {}

    /**
     * Uses native server audiences and the current client language.
     *
     * @return configured Fabric builder
     */
    public static OrdelBuilder<CommandSourceStack> builder() {
        return Ordel.builder(new OrdelSenderAdapter<>() {
            @Override
            public Audience audience(CommandSourceStack source) {
                return MinecraftServerAudiences.of(source.getServer()).audience(source);
            }

            @Override
            public @Nullable Locale locale(CommandSourceStack source) {
                return source.getEntity() instanceof ServerPlayer player
                    ? Locale.forLanguageTag(player.clientInformation().language().replace('_', '-')) : null;
            }

            @Override
            public boolean isPlayer(CommandSourceStack source) {
                return source.getEntity() instanceof ServerPlayer;
            }

            @Override
            public boolean hasPermission(CommandSourceStack source, String key) {
                return source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
            }
        });
    }

    /**
     * Subscribe once during mod initialization. Closing drops the reference for future command
     * rebuilds. Use a server data reload to replace the current immutable command boxes.
     *
     * @param ordel configured command engine
     * @return subscription to close before the next dispatcher rebuild
     * @throws IllegalArgumentException if a name conflicts with an existing registration
     */
    public static OrdelRegistration register(Ordel<CommandSourceStack> ordel) {
        var active = new AtomicReference<@Nullable Ordel<CommandSourceStack>>(ordel);
        CommandRegistrationCallback.EVENT.register((dispatcher, _, _) -> {
            var current = active.get();
            if (current != null) install(dispatcher, current);
        });
        return () -> active.set(null);
    }

    /**
     * Installs into a fresh callback dispatcher. Use this overload for registry-dependent declarations.
     *
     * @param dispatcher fresh dispatcher from the registration callback
     * @param ordel configured command engine
     */
    public static void install(CommandDispatcher<CommandSourceStack> dispatcher, Ordel<CommandSourceStack> ordel) {
        var nodes = ordel.engine().rootNodes();
        for (var node : nodes) {
            if (dispatcher.getRoot().getChild(node.getName()) != null) {
                throw new IllegalArgumentException("Fabric command conflict: " + node.getName());
            }
        }
        var converted = new IdentityHashMap<CommandNode<CommandSourceStack>, CommandNode<CommandSourceStack>>();
        var nativeNodes = nodes.stream().map(node -> {
            var route = Objects.requireNonNull(ordel.engine().commandOrNull(node.getName()));
            return toNativeNode(node, route, converted);
        }).toList();
        nativeNodes.forEach(dispatcher.getRoot()::addChild);
    }

    private static boolean publicRoute(OrdelCommand<CommandSourceStack> route) {
        return route.isExecutable() && route.permission().isPublic()
            || route.children().stream().anyMatch(OrdelFabric::publicRoute);
    }

    // ParseBox and SuggestionBox require serializable native arguments, permissions and suggestions.
    private static CommandNode<CommandSourceStack> toNativeNode(
        CommandNode<CommandSourceStack> node,
        OrdelCommand<CommandSourceStack> route,
        Map<CommandNode<CommandSourceStack>, CommandNode<CommandSourceStack>> converted
    ) {
        var shared = converted.get(node);
        if (shared != null) return shared;
        var name = node.getName();
        var flag = route.flags().get(name);
        boolean unrestricted = flag != null
            ? flag.isPublic() && route.permission().isPublic()
            : node instanceof LiteralCommandNode<?> ? publicRoute(route) : route.permission().isPublic();
        com.mojang.brigadier.builder.ArgumentBuilder<CommandSourceStack, ?> builder;
        if (node instanceof ArgumentCommandNode<CommandSourceStack, ?> original) {
            var argument = Commands.argument(name, serialized(original.getType()));
            for (var parameter : route.parameters()) {
                if (parameter.name().equals(name) && parameter.suggestions() != null) {
                    ServerOnlyCustomSuggestion suggestions = (_, context, target) -> {
                        if (!(context.getSource().entity() instanceof ServerPlayer player)) return Suggestions.empty();
                        var source = player.createCommandSourceStack();
                        return node.listSuggestions(withSource(context, source), target);
                    };
                    argument.suggests(suggestions.toBrigadier());
                }
            }
            builder = argument;
        } else {
            builder = Commands.literal(name);
        }
        if (!unrestricted) builder.requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)));
        var result = builder.executes(node.getCommand()).build();
        converted.put(node, result);
        for (var child : node.getChildren()) {
            var next = route;
            if (child instanceof LiteralCommandNode<?> && !child.getName().startsWith("--")) {
                next = route.children().stream().filter(c -> c.names().contains(child.getName())).findFirst().orElseThrow();
            }
            result.addChild(toNativeNode(child, next, converted));
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private static CommandContext<CommandSourceStack> withSource(CommandContext<?> context, CommandSourceStack source) {
        return ((CommandContext<CommandSourceStack>) context).copyFor(source);
    }

    private static ArgumentType<?> serialized(ArgumentType<?> type) {
        return switch (type) {
            case IntegerArgumentType i -> IntegerArgument.integer(i.getMinimum(), i.getMaximum());
            case LongArgumentType l -> LongArgument.longArg(l.getMinimum(), l.getMaximum());
            case FloatArgumentType f -> FloatArgument.floatArg(f.getMinimum(), f.getMaximum());
            case DoubleArgumentType d -> DoubleArgument.doubleArg(d.getMinimum(), d.getMaximum());
            case BoolArgumentType ignored -> BooleanArgument.bool();
            case StringArgumentType s -> switch (s.getType()) {
                case SINGLE_WORD -> StringArgument.word();
                case QUOTABLE_PHRASE -> StringArgument.string();
                case GREEDY_PHRASE -> StringArgument.greedyString();
            };
            default -> SerializableArgument.castOrThrow(type);
        };
    }
}
