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
import io.github.toxicity188.ordel.engine.OrdelPermission;
import io.github.toxicity188.ordel.fabric.OrdelFabric;
import net.fabricmc.api.ModInitializer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.commands.SuggestionBox;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import org.jspecify.annotations.NullMarked;

import java.io.IOException;
import java.io.UncheckedIOException;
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
            OrdelFabric.registerWithPermissions(ordel);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private static void checkSuggestions(CommandSourceStack source) {
        var server = source.getServer();
        var profile = new GameProfile(UUID.randomUUID(), "OrdelProbe");
        var player = new ServerPlayer(server, source.getLevel(), profile, ClientInformation.createDefault());
        var input = "ordelsmoke pick ";
        var box = server.getCommands().suggestionBox();
        var request = box.parse(input, new ServerPlayerSuggestionContext(player));
        var client = new ServerPlayerSuggestionContext(player) {
            int requests;

            @Override
            public PermissionSet permissions() {
                return SuggestionBox.ALLOW_RESTRICTED_COMMANDS;
            }

            @Override
            public CompletableFuture<Suggestions> customSuggestion(CommandContext<?> context) {
                requests++;
                return request.computeSuggestions();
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
    }
}
