/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.fixture;

import io.github.toxicity188.ordel.fabric.FabricOrdel;
import net.fabricmc.api.ModInitializer;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.permission.Permission;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Registers a single console-capable command through the separately installed library mod.
 * @since 1.0.0
 */
public final class SmokeMod implements ModInitializer {
    /**
     * {@inheritDoc}
     * @since 1.0.0
     */
    @Override
    public void onInitialize() {
        try {
            var engine = FabricOrdel.create(ExecutionCoordinator.simpleCoordinator()).build();
            engine.command("ordelsmoke").register(root -> root.permission(Permission.empty()).build(builder ->
                builder.handler(context -> engine.messages().send("help.header", context.sender(),
                    io.github.toxicity188.lexel.context.Context.builder().put("name", "Ordel smoke OK").build()))));
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }
}
