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
import net.fabricmc.fabric.api.permission.v1.PermissionContext;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.fabricmc.loader.api.FabricLoader;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.platform.modcommon.MinecraftServerAudiences;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.*;
import net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * Fabric server integration for Minecraft 26.4.x. By default named permissions require gamemaster access.
 * {@snippet :
 * var ordel = OrdelFabric.builder().build();
 * ordel.register("ping", root -> root.executes(context -> 1));
 * var registration = OrdelFabric.register(ordel);
 * }
 *
 * @since 2.0.0
 */
public final class OrdelFabric {
    private OrdelFabric() {}

    /**
     * Uses native server audiences and the current client language.
     *
     * @return configured Fabric builder
     * @since 2.0.0
     */
    public static OrdelBuilder<CommandSourceStack> builder() {
        return builder((source, _) -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER));
    }

    /**
     * Checks named permissions through Fabric Permissions API when installed.
     * Missing providers and unset nodes fall back to the server's operator level.
     * Pair this builder with {@link #registerWithPermissions(Ordel)}.
     *
     * @return configured Fabric builder
     * @since 2.0.0
     */
    public static OrdelBuilder<CommandSourceStack> builderWithPermissions() {
        boolean installed = FabricLoader.getInstance().isModLoaded("fabric-permissions-api-v0");
        return builder((source, key) -> {
            var level = source.getServer().operatorUserPermissions().level();
            return installed
                ? me.lucko.fabric.api.permissions.v0.Permissions.check(source, key, level)
                : source.permissions().hasPermission(new Permission.HasCommandLevel(level));
        });
    }

    /**
     * Uses a host permission service for named checks during execution, completion and help.
     *
     * @param permissions live permission lookup
     * @return configured builder
     * @since 2.0.0
     */
    public static OrdelBuilder<CommandSourceStack> builder(BiPredicate<CommandSourceStack, String> permissions) {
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
                return permissions.test(source, key);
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
     * @since 2.0.0
     */
    public static OrdelRegistration register(Ordel<CommandSourceStack> ordel) {
        return register(ordel, false);
    }

    /**
     * Applies live source checks to parsing and completion through Fabric Permission API v1.
     * Use this entry point with a custom named permission policy. The host must supply
     * fabric-permission-api-v1. Contexts without a command source or player fail closed.
     *
     * @param ordel configured command engine
     * @return subscription for future dispatcher rebuilds
     * @since 2.0.0
     */
    public static OrdelRegistration registerWithPermissions(Ordel<CommandSourceStack> ordel) {
        return register(ordel, true);
    }

    private static OrdelRegistration register(Ordel<CommandSourceStack> ordel, boolean livePermissions) {
        var active = new AtomicReference<@Nullable Ordel<CommandSourceStack>>(ordel);
        CommandRegistrationCallback.EVENT.register((dispatcher, _, _) -> {
            var current = active.get();
            if (current != null) install(dispatcher, current, livePermissions);
        });
        return () -> active.set(null);
    }

    /**
     * Installs into a fresh callback dispatcher. Use this overload for registry-dependent declarations.
     *
     * @param dispatcher fresh dispatcher from the registration callback
     * @param ordel configured command engine
     * @since 2.0.0
     */
    public static void install(CommandDispatcher<CommandSourceStack> dispatcher, Ordel<CommandSourceStack> ordel) {
        install(dispatcher, ordel, false);
    }

    private static void install(
        CommandDispatcher<CommandSourceStack> dispatcher,
        Ordel<CommandSourceStack> ordel,
        boolean livePermissions
    ) {
        var nodes = ordel.engine().rootNodes();
        for (var node : nodes) {
            if (dispatcher.getRoot().getChild(node.getName()) != null) {
                throw new IllegalArgumentException("Fabric command conflict: " + node.getName());
            }
        }
        var converted = new IdentityHashMap<CommandNode<CommandSourceStack>, CommandNode<CommandSourceStack>>();
        var nativeNodes = nodes.stream().map(node -> {
            var route = Objects.requireNonNull(ordel.engine().commandOrNull(node.getName()));
            return toNativeNode(node, route, converted, livePermissions);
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
        Map<CommandNode<CommandSourceStack>, CommandNode<CommandSourceStack>> converted,
        boolean livePermissions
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
            var provider = original.getCustomSuggestions();
            if (provider != null) {
                ServerOnlyCustomSuggestion suggestions = (_, context, target) -> {
                    var request = context.getSource();
                    if (!(request.entity() instanceof ServerPlayer player)) return Suggestions.empty();
                    var source = player.createCommandSourceStack().withPermission(request.permissions())
                        .withPosition(request.position());
                    return provider.getSuggestions(withSource(context, source), target);
                };
                argument.suggests(suggestions.toBrigadier());
            }
            builder = argument;
        } else {
            builder = Commands.literal(name);
        }
        if (livePermissions) {
            builder.requires(requirement(node));
        } else if (!unrestricted) {
            builder.requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)));
        }
        var result = builder.executes(node.getCommand()).build();
        converted.put(node, result);
        for (var child : node.getChildren()) {
            var next = route;
            if (child instanceof LiteralCommandNode<?> && !child.getName().startsWith("--")) {
                next = route.children().stream().filter(c -> c.names().contains(child.getName())).findFirst().orElseThrow();
            }
            result.addChild(toNativeNode(child, next, converted, livePermissions));
        }
        return result;
    }

    private static Predicate<CommandSourceStack> requirement(CommandNode<CommandSourceStack> node) {
        return PermissionPredicates.custom(context -> {
            var source = context.get(PermissionContext.COMMAND_SOURCE_STACK);
            if (source != null) return node.canUse(source);
            return context.get(PermissionContext.ENTITY) instanceof ServerPlayer player
                && node.canUse(player.createCommandSourceStack());
        }, false);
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
