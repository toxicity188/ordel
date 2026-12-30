/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.argument;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.toxicity188.ordel.argument.BukkitArgumentBindings.Binding;
import org.bukkit.*;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNullByDefault;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

/** CraftBukkit mappings for 1.21.x and Mojang names from 26.1. Resolve accessors only when binding. */
@NotNullByDefault
final class NativeArguments {
    private static final String CRAFT = Bukkit.getServer().getClass().getPackageName();
    private static final boolean LEGACY = Bukkit.getBukkitVersion().startsWith("1.21.");

    private NativeArguments() {}

    private static Class<?> minecraft(String name) throws ClassNotFoundException {
        return Class.forName("net.minecraft." + name);
    }

    private static Method accessor(Class<?> owner, Class<?> result) throws NoSuchMethodException {
        return Arrays.stream(owner.getMethods()).filter(method -> method.getParameterCount() == 0
            && !Modifier.isStatic(method.getModifiers()) && result.isAssignableFrom(method.getReturnType()))
            .findFirst().orElseThrow(() -> new NoSuchMethodException(owner + " returning " + result));
    }

    private static Object invoke(Method method, @Nullable Object target, Object... args) throws CommandSyntaxException {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException failure) {
            if (failure.getCause() instanceof CommandSyntaxException syntax) throw syntax;
            throw new IllegalStateException("Cannot resolve " + method, failure.getCause());
        } catch (IllegalAccessException failure) {
            throw new IllegalStateException("Cannot access " + method, failure);
        }
    }

    static Binding<Location> position(boolean block) throws ReflectiveOperationException {
        var type = minecraft("commands.arguments.coordinates." + (block
            ? LEGACY ? "ArgumentPosition" : "BlockPosArgument"
            : LEGACY ? "ArgumentVec3" : "Vec3Argument"));
        var factory = type.getMethod(LEGACY ? "a" : block ? "blockPos" : "vec3");
        var read = type.getMethod(block ? LEGACY ? "b" : "getBlockPos" : LEGACY ? "a" : "getVec3",
            CommandContext.class, String.class);
        var level = accessor(minecraft(LEGACY ? "commands.CommandListenerWrapper" : "commands.CommandSourceStack"),
            minecraft(LEGACY ? "server.level.WorldServer" : "server.level.ServerLevel"));
        var world = level.getReturnType().getMethod("getWorld");
        var parser = (ArgumentType<?>) factory.invoke(null);
        var value = read.getReturnType();
        if (!block) {
            var vector = Class.forName(CRAFT + ".util.CraftVector").getMethod("toBukkit", value);
            return new Binding<>(parser, (context, name) -> {
                var result = (Vector) invoke(vector, null, invoke(read, null, context, name));
                return result.toLocation((World) invoke(world, invoke(level, context.getSource())));
            });
        }
        var x = value.getMethod(LEGACY ? "u" : "getX");
        var y = value.getMethod(LEGACY ? "v" : "getY");
        var z = value.getMethod(LEGACY ? "w" : "getZ");
        return new Binding<>(parser, (context, name) -> {
            var pos = invoke(read, null, context, name);
            return new Location((World) invoke(world, invoke(level, context.getSource())),
                (int) invoke(x, pos), (int) invoke(y, pos), (int) invoke(z, pos));
        });
    }

    private static Class<?> selector() throws ClassNotFoundException {
        return minecraft("commands.arguments." + (LEGACY ? "ArgumentEntity" : "EntityArgument"));
    }

    static <T extends Entity> Binding<T> single(Class<T> type) throws ReflectiveOperationException {
        boolean player = type == Player.class;
        var factory = selector().getMethod(player ? LEGACY ? "c" : "player" : LEGACY ? "a" : "entity");
        var read = selector().getMethod(player ? LEGACY ? "e" : "getPlayer" : LEGACY ? "a" : "getEntity",
            CommandContext.class, String.class);
        var convert = minecraft("world.entity.Entity").getMethod("getBukkitEntity");
        return new Binding<>((ArgumentType<?>) factory.invoke(null), (context, name) ->
            type.cast(invoke(convert, invoke(read, null, context, name))));
    }

    static <T extends Entity> Binding<List<T>> multiple(Class<T> type) throws ReflectiveOperationException {
        boolean player = type == Player.class;
        var factory = selector().getMethod(player ? LEGACY ? "d" : "players" : LEGACY ? "b" : "entities");
        var read = selector().getMethod(player ? LEGACY ? "f" : "getPlayers" : LEGACY ? "b" : "getEntities",
            CommandContext.class, String.class);
        var convert = minecraft("world.entity.Entity").getMethod("getBukkitEntity");
        return new Binding<>((ArgumentType<?>) factory.invoke(null), (context, name) -> {
            var targets = (Collection<?>) invoke(read, null, context, name);
            var result = new ArrayList<T>(targets.size());
            for (var target : targets) result.add(type.cast(invoke(convert, target)));
            return List.copyOf(result);
        });
    }

    static <T extends Keyed> Binding<T> registry(NamespacedKey id, Registry<T> registry)
        throws ReflectiveOperationException {
        var names = Class.forName(CRAFT + ".util.CraftNamespacedKey");
        var toNative = names.getMethod("toMinecraft", NamespacedKey.class);
        var toBukkit = names.getMethod("fromMinecraft", toNative.getReturnType());
        var keyType = minecraft("resources.ResourceKey");
        var key = keyType.getMethod(LEGACY ? "a" : "createRegistryKey", toNative.getReturnType())
            .invoke(null, toNative.invoke(null, id));
        var resource = minecraft("commands.arguments.ResourceArgument");
        var parser = resourceParser(resource, keyType, key);
        var read = resource.getMethod(LEGACY ? "a" : "getResource", CommandContext.class, String.class, keyType);
        var holderKey = read.getReturnType().getMethod(LEGACY ? "h" : "key");
        var identifier = keyType.getMethod(LEGACY ? "a" : "identifier");
        return new Binding<T>(parser, (context, name) -> {
            var holder = invoke(read, null, context, name, key);
            var entry = (NamespacedKey) invoke(toBukkit, null, invoke(identifier, invoke(holderKey, holder)));
            @Nullable T result = registry.get(entry);
            if (result == null) throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument().create();
            return result;
        });
    }

    private static ArgumentType<?> resourceParser(Class<?> resource, Class<?> keyType, Object key)
        throws ReflectiveOperationException {
        // 26.4 reads the registry from the parse context.
        if (!LEGACY && Arrays.stream(resource.getMethods())
            .anyMatch(method -> method.getName().equals("resource") && method.getParameterCount() == 1)) {
            return (ArgumentType<?>) resource.getMethod("resource", keyType).invoke(null, key);
        }
        var server = Bukkit.getServer().getClass().getMethod("getServer").invoke(Bukkit.getServer());
        var data = accessor(server.getClass(), minecraft("world.level.storage." + (LEGACY ? "SaveData" : "WorldData")));
        var features = minecraft("world.flag.FeatureFlagSet");
        var flags = accessor(data.getReturnType(), features).invoke(data.invoke(server));
        var lookup = minecraft("core.HolderLookup$" + (LEGACY ? "a" : "Provider"));
        var registries = accessor(server.getClass(), lookup).invoke(server);
        var build = minecraft("commands.CommandBuildContext");
        var context = build.getMethod(LEGACY ? "a" : "simple", lookup, features).invoke(null, registries, flags);
        return (ArgumentType<?>) resource.getMethod(LEGACY ? "a" : "resource", build, keyType).invoke(null, context, key);
    }
}
