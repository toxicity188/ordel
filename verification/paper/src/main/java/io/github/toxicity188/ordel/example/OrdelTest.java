/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.example;

import io.github.toxicity188.ordel.argument.OrdelBukkitArguments;
import io.github.toxicity188.ordel.paper.OrdelPaper;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Locale;

/** Paper fixture using the server's Adventure implementation. */
public final class OrdelTest extends JavaPlugin {
    private OrdelPaper registration;

    /** Constructed by the server's plugin loader. */
    public OrdelTest() {}

    @Override
    public void onEnable() {
        var settings = OrdelPaper.builder().helpIdentity(getName(), getPluginMeta().getVersion());
        var biome = OrdelBukkitArguments.registry("biome", RegistryKey.BIOME, Biome.class);
        var ordel = TestCommands.create(this, settings, biome, (context, builder) -> {
            for (var player : getServer().getOnlinePlayers()) {
                if (context.getSource() instanceof Player viewer && !viewer.canSee(player)) continue;
                if (player.getName().toLowerCase(Locale.ROOT).startsWith(builder.getRemainingLowerCase())) {
                    builder.suggest(player.getName());
                }
            }
            return builder.buildFuture();
        }, (context, builder) -> {
            for (var material : Material.values()) {
                var name = material.name().toLowerCase(Locale.ROOT);
                if (name.startsWith(builder.getRemainingLowerCase()) && !name.startsWith("legacy_")
                    && material.isItem() && !material.isAir()) builder.suggest(name);
            }
            return builder.buildFuture();
        });
        OrdelPaper.register(this, ordel).close();
        registration = OrdelPaper.register(this, ordel);
    }

    @Override
    public void onDisable() {
        if (registration != null) registration.close();
    }
}
