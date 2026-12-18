/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.fabric;

import io.github.toxicity188.ordel.*;
import io.github.toxicity188.ordel.sender.SenderAdapter;

import java.util.Locale;

import net.kyori.adventure.audience.Audience;
import org.jetbrains.annotations.Nullable;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.fabric.FabricServerCommandManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

/**
 * Creates Ordel builders during the caller's platform registration lifecycle.
 * @since 1.0.0
 */
public final class FabricOrdel {
    private FabricOrdel() {
    }

    /**
     * Wraps the supplied native manager without registering commands.
     * {@snippet :
     * var engine = FabricOrdel.builder(manager).build();
     * }
     * @param manager caller-owned Cloud manager
     * @return new builder
     * @since 1.0.0
     */
    public static OrdelBuilder<CommandSourceStack> builder(CommandManager<CommandSourceStack> manager) {
        return Ordel.builder(manager).senderAdapter(new SenderAdapter<>() {
            @Override
            public Audience audience(CommandSourceStack sender) {
                return net.kyori.adventure.platform.modcommon.MinecraftServerAudiences.of(sender.getServer()).audience(sender);
            }

            @Override
            public @Nullable Locale locale(CommandSourceStack sender) {
                return sender.getEntity() instanceof ServerPlayer p ? Locale.forLanguageTag(p.clientInformation().language().replace('_', '-')) : null;
            }

            @Override
            public boolean isPlayer(CommandSourceStack sender) {
                return sender.getEntity() instanceof ServerPlayer;
            }
        });
    }

    /**
     * Creates one native Cloud manager using the supplied coordinator.
     * {@snippet :
     * var engine = FabricOrdel.create(ExecutionCoordinator.simpleCoordinator()).build();
     * }
     * @param coordinator Cloud execution coordinator
     * @return new builder
     * @since 1.0.0
     */
    public static OrdelBuilder<CommandSourceStack> create(ExecutionCoordinator<CommandSourceStack> coordinator) {
        FabricServerCommandManager<CommandSourceStack> manager = new FabricServerCommandManager<>(coordinator, org.incendo.cloud.SenderMapper.identity());
        return builder(manager);
    }
}
