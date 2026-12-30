/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.fixture;

import io.github.toxicity188.ordel.engine.OrdelPermission;
import io.github.toxicity188.ordel.fabric.OrdelFabric;
import net.fabricmc.api.ModInitializer;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.io.UncheckedIOException;

/** Commands used by the isolated dedicated server check. */
public final class SmokeMod implements ModInitializer {
    @Override
    public void onInitialize() {
        try {
            var ordel = OrdelFabric.builderWithPermissions().build();
            ordel.register("ordelsmoke", root -> {
                root.permission(OrdelPermission.ANYONE).autoHelp().executes(context -> {
                    context.getSource().sendSuccess(() -> Component.literal("Ordel smoke OK"), false);
                    return 1;
                });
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
}
