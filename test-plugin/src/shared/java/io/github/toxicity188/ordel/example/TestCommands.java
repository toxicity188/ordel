/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.example;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import io.github.toxicity188.lexel.context.Context;
import io.github.toxicity188.ordel.Ordel;
import io.github.toxicity188.ordel.OrdelBuilder;
import io.github.toxicity188.ordel.argument.OrdelBukkitArguments;
import io.github.toxicity188.ordel.engine.OrdelArgument;
import io.github.toxicity188.ordel.message.OrdelMessageType;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Biome;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;

final class TestCommands {
    private TestCommands() {}

    static Ordel<CommandSender> create(
        JavaPlugin plugin,
        OrdelBuilder<CommandSender> settings,
        OrdelArgument<Biome> biome,
        SuggestionProvider<CommandSender> players,
        SuggestionProvider<CommandSender> materials
    ) {
        try (var stream = Objects.requireNonNull(plugin.getResource("lang.yml"))) {
            var ordel = settings.showPermissions()
                .language(plugin.getDataFolder().toPath().resolve("lang.yml")).defaults(stream).build();
            var amount = OrdelArgument.of("amount", IntegerArgumentType.integer(1, 64), Integer.class).optional(1);
            ordel.register("ordeltest", root -> {
                root.aliases("ot").autoHelp();
                root.command("heal").description("commands.heal").executes(Player.class, (player, context) -> {
                    player.setHealth(Objects.requireNonNull(player.getAttribute(Attribute.MAX_HEALTH)).getValue());
                    player.setFoodLevel(20);
                    ordel.messages().info(player, "messages.healed");
                });
                root.command("world").description("commands.world").autoHelp().command("time")
                    .description("commands.time").argumentDescription("ticks", "arguments.ticks")
                    .required("ticks", IntegerArgumentType.integer(0, 23999)).suggests((context, builder) -> {
                        for (var tick : new String[]{"0", "6000", "12000", "18000"}) {
                            if (tick.startsWith(builder.getRemaining())) builder.suggest(tick);
                        }
                        return builder.buildFuture();
                    }).executes(Player.class, (player, context) -> {
                        player.getWorld().setTime(IntegerArgumentType.getInteger(context, "ticks"));
                        ordel.messages().info(player, "messages.done");
                    });
                root.command("give").description("commands.give").argumentDescription("amount", "arguments.amount")
                    .required("player", StringArgumentType.word()).suggests(players)
                    .required("item", StringArgumentType.word()).suggests(materials)
                    .argument(amount).executes(context -> {
                        var sender = context.getSource();
                        var target = plugin.getServer().getPlayerExact(StringArgumentType.getString(context, "player"));
                        var item = Material.matchMaterial(StringArgumentType.getString(context, "item"));
                        if (target == null || item == null || !item.isItem() || item.isAir()) {
                            ordel.messages().warn(sender, "messages.invalid-item");
                            return 0;
                        }
                        int count = amount.get(context);
                        var remaining = target.getInventory().addItem(new ItemStack(item, count));
                        int delivered = count - remaining.values().stream().mapToInt(ItemStack::getAmount).sum();
                        ordel.messages().info(sender, "messages.given", Context.builder().put("amount", delivered).build());
                        return 1;
                    });
                root.command("reload").aliases("rl").description("commands.reload").executes(context -> {
                    try {
                        ordel.reloadLanguage();
                    } catch (IOException error) {
                        throw new UncheckedIOException(error);
                    }
                    var sender = context.getSource();
                    ordel.messages().send(sender instanceof Player ? OrdelMessageType.INFO : OrdelMessageType.RAW, "messages.done", sender);
                    return 1;
                });
            });
            var position = OrdelBukkitArguments.vec3("position");
            var block = OrdelBukkitArguments.blockPos("block");
            var target = OrdelBukkitArguments.entity("target");
            var targets = OrdelBukkitArguments.entities("targets");
            var player = OrdelBukkitArguments.player("player");
            var playersArgument = OrdelBukkitArguments.players("players");
            var type = OrdelBukkitArguments.entityType("type");
            ordel.register("ordelprobe", root -> {
                root.aliases("oprobe");
                root.command("after").argument(position).optional("axis", StringArgumentType.word())
                    .suggests((context, builder) -> builder.suggest("x" + position.get(context).getBlockX()).buildFuture())
                    .executes(context -> 1);
                root.command("at").argument(position).argument(amount).executes(context -> {
                    var location = position.get(context);
                    plugin.getLogger().info("Vec3 " + location + " count=" + amount.get(context));
                    return 1;
                });
                root.command("block").argument(block).executes(context -> {
                    plugin.getLogger().info("BlockPos " + block.get(context));
                    return 1;
                });
                root.command("entity").argument(target).executes(context -> {
                    plugin.getLogger().info("Entity " + target.get(context).getType());
                    return 1;
                });
                root.command("entities").argument(targets).executes(context -> {
                    plugin.getLogger().info("Entities " + targets.get(context).size());
                    return 1;
                });
                root.command("player").argument(player).executes(context -> {
                    plugin.getLogger().info("Player " + player.get(context).getName());
                    return 1;
                });
                root.command("players").argument(playersArgument).executes(context -> {
                    plugin.getLogger().info("Players " + playersArgument.get(context).size());
                    return 1;
                });
                root.command("biome").argument(biome).executes(context -> {
                    plugin.getLogger().info("Biome " + biome.get(context));
                    return 1;
                });
                root.command("type").argument(type).executes(context -> {
                    plugin.getLogger().info("EntityType " + type.get(context));
                    return 1;
                });
            });
            return ordel;
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }
}
