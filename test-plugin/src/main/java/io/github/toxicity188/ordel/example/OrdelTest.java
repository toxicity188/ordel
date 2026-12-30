/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.example;

import io.github.toxicity188.ordel.argument.OrdelBukkitArguments;
import io.github.toxicity188.ordel.bukkit.OrdelBukkit;
import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.plugin.java.JavaPlugin;

/** Spigot fixture with a plugin-owned Adventure platform. */
public final class OrdelTest extends JavaPlugin {
    private BukkitAudiences audiences;
    private OrdelBukkit registration;

    /** Constructed by the server's plugin loader. */
    public OrdelTest() {}

    @Override
    public void onEnable() {
        audiences = BukkitAudiences.create(this);
        var builder = OrdelBukkit.builder(audiences).helpIdentity(getName(), getDescription().getVersion());
        var biome = OrdelBukkitArguments.registry("biome", NamespacedKey.minecraft("worldgen/biome"), () -> Registry.BIOME);
        var ordel = TestCommands.create(this, builder, biome, OrdelBukkit.players(), OrdelBukkit.materials());
        OrdelBukkit.register(this, ordel).close();
        registration = OrdelBukkit.register(this, ordel);
    }

    @Override
    public void onDisable() {
        if (registration != null) registration.close();
        if (audiences != null) audiences.close();
    }
}
