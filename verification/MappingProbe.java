/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package probe;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import io.github.toxicity188.ordel.argument.BukkitArgumentBindings;
import io.github.toxicity188.ordel.argument.OrdelBukkitArguments;
import io.github.toxicity188.ordel.engine.OrdelArgument;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.EntityType;
import org.bukkit.plugin.java.JavaPlugin;

/** Exercises the Bukkit bindings in Paper's plugin class loader without registering Bukkit commands. */
public final class MappingProbe extends JavaPlugin {
    @Override
    public void onEnable() {
        getLogger().info("Probe jar " + getClass().getProtectionDomain().getCodeSource().getLocation());
        try {
            var server = Bukkit.getServer().getClass().getMethod("getServer").invoke(Bukkit.getServer());
            checkBindings(server.getClass().getMethod("createCommandSourceStack").invoke(server));
        } catch (ReflectiveOperationException | CommandSyntaxException failure) {
            throw new IllegalStateException("Cannot verify Bukkit mappings", failure);
        }
        getLogger().info("Mapping checks passed");
    }

    private void checkBindings(Object source) throws CommandSyntaxException {
        var vec = OrdelBukkitArguments.vec3("vec");
        var block = OrdelBukkitArguments.blockPos("block");
        var type = OrdelBukkitArguments.entityType("type");
        var biome = OrdelBukkitArguments.registry("biome", NamespacedKey.minecraft("worldgen/biome"), () -> Registry.BIOME);
        if (vec.get(parse(source, vec, "1 2 3")).getX() != 1.5) throw new AssertionError("vec");
        if (block.get(parse(source, block, "1 2 3")).getX() != 1) throw new AssertionError("block");
        if (type.get(parse(source, type, "minecraft:pig")) != EntityType.PIG) throw new AssertionError("type");
        if (biome.get(parse(source, biome, "minecraft:plains")) != Registry.BIOME.get(NamespacedKey.minecraft("plains"))) {
            throw new AssertionError("biome");
        }
        parse(source, OrdelBukkitArguments.entity("entity"), "@e[limit=1]");
        parse(source, OrdelBukkitArguments.entities("entities"), "@e[limit=1]");
        parse(source, OrdelBukkitArguments.player("player"), "Steve");
        parse(source, OrdelBukkitArguments.players("players"), "Steve");
    }

    private CommandContext<?> parse(Object source, OrdelArgument<?> argument, String input) {
        var bindings = new BukkitArgumentBindings();
        var type = bindings.bind(argument.name(), argument.type());
        var dispatcher = new CommandDispatcher<Object>();
        dispatcher.getRoot().addChild(new ArgumentCommandNode<>(argument.name(), type, context -> 1,
            sender -> true, null, null, false, null));
        var parsed = dispatcher.parse(input, source);
        if (parsed.getReader().canRead()) throw new AssertionError(argument.name() + " " + parsed.getExceptions());
        getLogger().info("Parsed " + argument.name() + " " + type.getClass().getSimpleName());
        return bindings.context(parsed.getContext().build(input), Bukkit.getConsoleSender());
    }
}
