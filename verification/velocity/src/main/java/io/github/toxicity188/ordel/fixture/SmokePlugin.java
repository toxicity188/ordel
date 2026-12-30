/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.fixture;

import com.google.inject.Inject;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.proxy.ProxyServer;
import io.github.toxicity188.ordel.engine.OrdelPermission;
import io.github.toxicity188.ordel.velocity.OrdelVelocity;
import net.kyori.adventure.text.Component;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** A deployable proxy smoke test, excluded from publication. */
public final class SmokePlugin {
    private final ProxyServer proxy;
    private OrdelVelocity registration;

    /**
     * Receives the server through Velocity injection.
     * @param proxy running proxy
     */
    @Inject
    public SmokePlugin(ProxyServer proxy) {
        this.proxy = proxy;
    }

    /**
     * Installs the fixture twice with a removal between installations.
     * @param event proxy initialization
     * @throws IOException if loading the language document fails
     */
    @Subscribe
    public void initialize(ProxyInitializeEvent event) throws IOException {
        var ordel = OrdelVelocity.builder().build();
        ordel.register("ordelsmoke", root -> {
            root.permission(OrdelPermission.ANYONE).executes(context -> {
                context.getSource().sendMessage(Component.text("Ordel smoke OK"));
                return 1;
            });
            root.command("play").permission(OrdelPermission.ANYONE).required("amount", IntegerArgumentType.integer(1))
                .suggests((_, builder) -> builder.suggest(5).buildFuture())
                .executes(context -> {
                    context.getSource().sendMessage(Component.text("Ordel smoke OK " + IntegerArgumentType.getInteger(context, "amount")));
                    return 1;
                });
        });
        var manager = proxy.getCommandManager();
        OrdelVelocity.register(this, manager, ordel).close();
        registration = OrdelVelocity.register(this, manager, ordel);
        var suggestions = manager.offerSuggestions(proxy.getConsoleCommandSource(), "ordelsmoke play ")
            .orTimeout(5, TimeUnit.SECONDS).join();
        if (!suggestions.equals(List.of("5"))) throw new IllegalStateException("Unexpected suggestions: " + suggestions);
    }

    /**
     * Removes the proxy commands.
     * @param event proxy shutdown
     */
    @Subscribe
    public void shutdown(ProxyShutdownEvent event) {
        if (registration != null) registration.close();
    }
}
