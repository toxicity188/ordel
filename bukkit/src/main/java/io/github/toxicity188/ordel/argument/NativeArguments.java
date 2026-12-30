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
import io.github.toxicity188.ordel.engine.OrdelArgument;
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

/** Through 1.21.11 Paper can remap plugins. From 26.1 both Spigot and Paper use Mojang mappings. */
@NotNullByDefault
final class NativeArguments {
    private static final String CRAFT = Bukkit.getServer().getClass().getPackageName();
    private static final boolean SPIGOT_MAPPINGS = usesSpigotMappings();

    private NativeArguments() {}

    private static boolean usesSpigotMappings() {
        var version = MinecraftVersion.parse(Bukkit.getBukkitVersion());
        if (version.compareTo(MinecraftVersion.V1_21_11) > 0) return false;
        try {
            Class.forName("net.minecraft.commands.CommandSourceStack", false, NativeArguments.class.getClassLoader());
            return false;
        } catch (ClassNotFoundException ignored) {
            return true;
        }
    }

    private static Class<?> minecraft(String name) throws ClassNotFoundException {
        return Class.forName("net.minecraft." + name);
    }

    private static Class<?> minecraft(String mojang, String spigot) throws ClassNotFoundException {
        return minecraft(SPIGOT_MAPPINGS ? spigot : mojang);
    }

    private static Method method(Class<?> owner, String mojang, String spigot, Class<?>... parameters)
        throws NoSuchMethodException {
        var name = SPIGOT_MAPPINGS ? spigot : mojang;
        return Arrays.stream(owner.getMethods())
            .filter(method -> method.getName().equals(name) && Arrays.equals(method.getParameterTypes(), parameters))
            .findFirst().orElseThrow(() -> new NoSuchMethodException(owner.getName() + "." + name + Arrays.toString(parameters)));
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
        var coordinates = "commands.arguments.coordinates.";
        var type = block ? minecraft(coordinates + "BlockPosArgument", coordinates + "ArgumentPosition")
            : minecraft(coordinates + "Vec3Argument", coordinates + "ArgumentVec3");
        var factory = method(type, block ? "blockPos" : "vec3", "a");
        var read = method(type, block ? "getBlockPos" : "getVec3", block ? "b" : "a",
            CommandContext.class, String.class);
        var level = accessor(minecraft("commands.CommandSourceStack", "commands.CommandListenerWrapper"),
            minecraft("server.level.ServerLevel", "server.level.WorldServer"));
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
        var x = method(value, "getX", "u");
        var y = method(value, "getY", "v");
        var z = method(value, "getZ", "w");
        return new Binding<>(parser, (context, name) -> {
            var pos = invoke(read, null, context, name);
            return new Location((World) invoke(world, invoke(level, context.getSource())),
                (int) invoke(x, pos), (int) invoke(y, pos), (int) invoke(z, pos));
        });
    }

    private static Class<?> selector() throws ClassNotFoundException {
        return minecraft("commands.arguments.EntityArgument", "commands.arguments.ArgumentEntity");
    }

    static <T extends Entity> Binding<T> single(Class<T> type) throws ReflectiveOperationException {
        boolean player = type == Player.class;
        var selector = selector();
        var factory = method(selector, player ? "player" : "entity", player ? "c" : "a");
        var read = method(selector, player ? "getPlayer" : "getEntity", player ? "e" : "a",
            CommandContext.class, String.class);
        var convert = minecraft("world.entity.Entity").getMethod("getBukkitEntity");
        return new Binding<>((ArgumentType<?>) factory.invoke(null), (context, name) ->
            type.cast(invoke(convert, invoke(read, null, context, name))));
    }

    static <T extends Entity> Binding<List<T>> multiple(Class<T> type) throws ReflectiveOperationException {
        boolean player = type == Player.class;
        var selector = selector();
        var factory = method(selector, player ? "players" : "entities", player ? "d" : "b");
        var read = method(selector, player ? "getPlayers" : "getEntities", player ? "f" : "b",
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
        var key = method(keyType, "createRegistryKey", "a", toNative.getReturnType())
            .invoke(null, toNative.invoke(null, id));
        var resource = minecraft("commands.arguments.ResourceArgument");
        var parser = resourceParser(resource, keyType, key);
        var read = method(resource, "getResource", "a", CommandContext.class, String.class, keyType);
        var holderKey = method(read.getReturnType(), "key", "h");
        var identifier = method(keyType, toNative.getReturnType().getSimpleName().equals("ResourceLocation")
            ? "location" : "identifier", "a");
        OrdelArgument.Resolver<T> resolver = (context, name) -> {
            var holder = invoke(read, null, context, name, key);
            var entry = (NamespacedKey) invoke(toBukkit, null, invoke(identifier, invoke(holderKey, holder)));
            @Nullable T result = registry.get(entry);
            if (result == null) throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument().create();
            return result;
        };
        return new Binding<>(parser, resolver);
    }

    private static ArgumentType<?> resourceParser(Class<?> resource, Class<?> keyType, Object key)
        throws ReflectiveOperationException {
        // 26.4 reads the registry from the parse context.
        for (var factory : resource.getMethods()) {
            if (Modifier.isStatic(factory.getModifiers()) && ArgumentType.class.isAssignableFrom(factory.getReturnType())
                && factory.getParameterCount() == 1 && factory.getParameterTypes()[0] == keyType) {
                return (ArgumentType<?>) factory.invoke(null, key);
            }
        }
        var server = Bukkit.getServer().getClass().getMethod("getServer").invoke(Bukkit.getServer());
        // Paper's reflection rewriter can translate the Mojang name WorldData to LevelData.
        var data = SPIGOT_MAPPINGS ? accessor(server.getClass(), minecraft("world.level.storage.SaveData"))
            : server.getClass().getMethod("getWorldData");
        var features = minecraft("world.flag.FeatureFlagSet");
        var flags = accessor(data.getReturnType(), features).invoke(data.invoke(server));
        var lookup = minecraft("core.HolderLookup$Provider", "core.HolderLookup$a");
        var registries = accessor(server.getClass(), lookup).invoke(server);
        var build = minecraft("commands.CommandBuildContext");
        var context = method(build, "simple", "a", lookup, features).invoke(null, registries, flags);
        return (ArgumentType<?>) method(resource, "resource", "a", build, keyType).invoke(null, context, key);
    }
}
