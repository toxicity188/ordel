/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.fixture;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import io.github.toxicity188.ordel.engine.OrdelPermission;
import io.github.toxicity188.ordel.fabric.OrdelFabric;
import io.github.toxicity188.ordel.fabric.OrdelFabricArguments;
import net.fabricmc.api.ModInitializer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import org.jspecify.annotations.NullMarked;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Commands used by the isolated dedicated server check. */
@NullMarked
public final class SmokeMod implements ModInitializer {
    @Override
    @SuppressWarnings("resource") // Keep the subscription for the dedicated server process, including reloads.
    public void onInitialize() {
        try {
            var ordel = OrdelFabric.builderWithPermissions().build();
            ordel.register("ordelsmoke", root -> {
                root.permission(OrdelPermission.ANYONE).autoHelp().executes(context -> {
                    if (context.getSource().getEntity() == null) checkSuggestions(context.getSource());
                    context.getSource().sendSuccess(() -> Component.literal("Ordel smoke OK"), false);
                    return 1;
                });
                root.command("pick").permission(OrdelPermission.ANYONE)
                    .required("value", IntegerArgument.integer(1))
                    .suggests((_, builder) -> builder.suggest(5).buildFuture())
                    .executes(context -> IntegerArgument.getInteger(context, "value"));
                root.command("play").required("amount", IntegerArgument.integer(1)).executes(context -> {
                    int amount = IntegerArgument.getInteger(context, "amount");
                    context.getSource().sendSuccess(() -> Component.literal("Ordel smoke OK " + amount), false);
                    return 1;
                });
            });
            ordel.register("ordelprobe", root -> {
                root.aliases("oprobe");
                var position = OrdelFabricArguments.vec3("position");
                var block = OrdelFabricArguments.blockPos("block");
                var entity = OrdelFabricArguments.entity("target");
                var entities = OrdelFabricArguments.entities("targets");
                var player = OrdelFabricArguments.player("target");
                var players = OrdelFabricArguments.players("targets");
                var type = OrdelFabricArguments.entityType("type");
                var biome = OrdelFabricArguments.registry("biome", Registries.BIOME);
                root.command("biome").permission(OrdelPermission.ANYONE).argument(biome)
                    .executes(context -> report(context, "Biome " + biome.get(context)));
                root.command("at").permission(OrdelPermission.ANYONE).argument(position)
                    .optional("count", IntegerArgument.integer(1))
                    .suggests((context, builder) -> builder.suggest(Math.max(1, (int) position.get(context).x)).buildFuture())
                    .executes(context -> report(context, "Vec3 " + position.get(context)));
                root.command("block").permission(OrdelPermission.ANYONE).argument(block)
                    .executes(context -> report(context,
                        "BlockPos " + context.getSource().getLevel().dimension() + " " + block.get(context)));
                root.command("entity").permission(OrdelPermission.ANYONE).argument(entity)
                    .executes(context -> report(context, "Entity " + entity.get(context)));
                root.command("entities").permission(OrdelPermission.ANYONE).argument(entities)
                    .executes(context -> report(context, "Entities " + entities.get(context).size()));
                root.command("player").permission(OrdelPermission.ANYONE).argument(player)
                    .executes(context -> report(context, "Player " + player.get(context)));
                root.command("players").permission(OrdelPermission.ANYONE).argument(players)
                    .executes(context -> report(context, "Players " + players.get(context).size()));
                root.command("type").permission(OrdelPermission.ANYONE).argument(type)
                    .executes(context -> report(context, "EntityType " + type.get(context)));
            });
            OrdelFabric.registerWithPermissions(ordel);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private static int report(CommandContext<CommandSourceStack> context, String message) {
        context.getSource().sendSuccess(() -> Component.literal(message), false);
        return 1;
    }

    private static void checkSuggestions(CommandSourceStack source) {
        var server = source.getServer();
        var id = UUID.randomUUID();
        var profile = new GameProfile(id, "OrdelProbe");
        var player = new ServerPlayer(server, source.getLevel(), profile, ClientInformation.createDefault());
        var input = "ordelsmoke pick ";
        var box = server.getCommands().suggestionBox();
        var request = new ServerPlayerSuggestionContext(player);
        var client = new ServerPlayerSuggestionContext(player) {
            int requests;

            @Override
            public PermissionSet permissions() {
                return SuggestionBox.ALLOW_RESTRICTED_COMMANDS;
            }

            @Override
            public CompletableFuture<Suggestions> customSuggestion(CommandContext<?> context) {
                requests++;
                return box.parse(context.getInput(), request).computeSuggestions();
            }
        };
        var packet = SuggestionBox.fromPacket(box.toPacket(player));
        var literals = packet.parse("ordelsmoke ", client).computeSuggestions().orTimeout(5, TimeUnit.SECONDS).join();
        if (client.requests != 0 || literals.getList().size() != 1 || !literals.getList().getFirst().getText().equals("pick")) {
            throw new IllegalStateException("Expected only the public command, got " + literals);
        }
        var suggestions = packet.parse(input, client).computeSuggestions().orTimeout(5, TimeUnit.SECONDS).join();
        var values = suggestions.getList();
        if (client.requests != 1 || values.size() != 1 || !values.getFirst().getText().equals("5")
            || suggestions.getRange().getStart() != input.length()) {
            throw new IllegalStateException(client.requests + " server requests, got " + suggestions);
        }
        var probe = new ServerPlayerSuggestionContext(player) {
            @Override
            public List<String> onlinePlayerNames() {
                return List.of("OrdelProbe");
            }

            @Override
            public PermissionSet permissions() {
                return PermissionSet.ALL_PERMISSIONS;
            }

            @Override
            public CompletableFuture<Suggestions> customSuggestion(CommandContext<?> context) {
                throw new IllegalStateException("Unexpected server provider for " + context.getInput());
            }
        };
        for (var label : List.of("ordelprobe", "oprobe")) {
            var root = packet.parse(label + " ", probe).parseResults().getContext().getRootNode().getChild(label);
            if (root.getChildren().size() != 8) throw new IllegalStateException("Incomplete packet for " + label);
            for (var route : root.getChildren()) {
                var arg = (ArgumentCommandNode<?, ?>) route.getChildren().iterator().next();
                var nativeType = SerializableArgument.unwrapOrThrow(arg.getType());
                var expected = switch (route.getName()) {
                    case "at" -> Vec3Argument.class;
                    case "block" -> BlockPosArgument.class;
                    case "type", "biome" -> ResourceArgument.class;
                    default -> EntityArgument.class;
                };
                if (!expected.isInstance(nativeType) || arg.getCustomSuggestions() != null) {
                    throw new IllegalStateException("Incorrect packet argument " + route.getName() + " " + nativeType);
                }
            }
            for (var suffix : List.of("player OrdelProbe", "entity " + id, "entities @e[limit=2]", "players @a")) {
                var parsed = packet.parse(label + " " + suffix, probe).parseResults();
                if (parsed.getReader().canRead()) throw new IllegalStateException("Rejected " + suffix);
            }
            for (var suffix : List.of("player @a", "entity @e")) {
                var parsed = packet.parse(label + " " + suffix, probe).parseResults();
                if (!parsed.getReader().canRead()) throw new IllegalStateException("Accepted " + suffix);
            }
            var cases = List.of("type mine", "type minecraft:pi", "biome minecraft:pla", "entity @", "entities @e[ty",
                "at ~ ", "player Ord");
            for (var suffix : cases) {
                var line = label + " " + suffix;
                var result = packet.parse(line, probe).computeSuggestions().orTimeout(5, TimeUnit.SECONDS).join();
                var expected = switch (suffix) {
                    case "player Ord" -> "OrdelProbe";
                    case "entity @" -> "@s";
                    case "entities @e[ty" -> "type=";
                    case "at ~ " -> "~ ~ ~";
                    case "biome minecraft:pla" -> "minecraft:plains";
                    default -> "minecraft:pig";
                };
                int offset = line.indexOf(suffix) + (suffix.endsWith("[ty") ? suffix.indexOf('[') + 1 : suffix.indexOf(' ') + 1);
                if (result.getRange().getStart() != offset
                    || result.getList().stream().noneMatch(value -> value.getText().equals(expected))) {
                    throw new IllegalStateException("Unexpected suggestions for " + line + " " + result);
                }
            }
            var next = label + " at 7 8 9 ";
            int before = client.requests;
            var counts = packet.parse(next, client).computeSuggestions().orTimeout(5, TimeUnit.SECONDS).join();
            if (client.requests != before + 1 || counts.getRange().getStart() != next.length()
                || counts.getList().size() != 1 || !counts.getList().getFirst().getText().equals("7")) {
                throw new IllegalStateException("Expected one count suggestion after the position, got " + counts);
            }
        }
        source.sendSuccess(() -> Component.literal("Native packet OK"), false);
    }
}
