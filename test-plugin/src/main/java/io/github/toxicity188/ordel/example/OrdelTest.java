/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.example;

import io.github.toxicity188.lexel.context.Context;
import io.github.toxicity188.ordel.*;
import io.github.toxicity188.ordel.bukkit.BukkitOrdel;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.incendo.cloud.execution.ExecutionCoordinator;

import java.io.IOException;
import java.util.Objects;

import static org.incendo.cloud.bukkit.parser.MaterialParser.materialParser;
import static org.incendo.cloud.bukkit.parser.PlayerParser.playerParser;
import static org.incendo.cloud.parser.standard.IntegerParser.integerParser;

/**
 * Paper integration fixture. Mutations run on the server thread.
 * @since 1.0.0
 */
public final class OrdelTest extends JavaPlugin {
    /**
     * {@inheritDoc}
     * @since 1.0.0
     */
    @Override
    public void onEnable() {
        try (var stream = Objects.requireNonNull(getResource("lang.yml"))) {
            Ordel<CommandSender> engine = BukkitOrdel.create(this, ExecutionCoordinator.simpleCoordinator(), true)
                .exceptionHandlers(error -> getLogger().log(java.util.logging.Level.SEVERE, "Command failed", error))
                .helpIdentity(getName(), getPluginMeta().getVersion())
                .language(getDataFolder().toPath().resolve("lang.yml")).defaults(stream).build();
            engine.command("ordeltest").aliases("ot").autoHelp().register(root -> {
                root.command("heal").description("commands.heal").build(b -> b.senderType(Player.class).handler(c -> {
                    var player = c.sender();
                    player.setHealth(Objects.requireNonNull(player.getAttribute(org.bukkit.attribute.Attribute.MAX_HEALTH), "Player requires MAX_HEALTH").getValue());
                    player.setFoodLevel(20);
                    engine.messages().info(player, "messages.healed");
                }));
                root.group("world").description("commands.world").autoHelp().configure(world -> world.command("time")
                    .description("commands.time").argumentDescription("ticks", "arguments.ticks").build(b -> b.senderType(Player.class)
                            .required("ticks", integerParser(0, 23999),
                                org.incendo.cloud.suggestion.SuggestionProvider.suggestingStrings("0", "6000", "12000", "18000")).handler(c -> {
                            c.sender().getWorld().setTime(c.<Integer>get("ticks"));
                            engine.messages().info(c.sender(), "messages.done");
                        })));
                root.command("give").description("commands.give").argumentDescription("amount", "arguments.amount")
                    .build(b -> b.required("player", playerParser()).required("item", materialParser())
                        .optional("amount", integerParser(1, 64)).handler(c -> {
                            Player target = c.get("player");
                            Material item = c.get("item");
                            if (!item.isItem() || item.isAir()) {
                                engine.messages().warn(c.sender(), "messages.invalid-item");
                                return;
                            }
                            int amount = c.getOrDefault("amount", 1);
                            var remaining = target.getInventory().addItem(new ItemStack(item, amount));
                            int delivered = amount - remaining.values().stream().mapToInt(ItemStack::getAmount).sum();
                            engine.messages().info(c.sender(), "messages.given", Context.builder().put("amount", delivered).build());
                        }));
                root.command("reload").aliases("rl").description("commands.reload").build(b -> b.handler(c -> {
                    try {
                        engine.reloadLanguage();
                    } catch (IOException e) {
                        throw new java.io.UncheckedIOException(e);
                    }
                    engine.messages().send(c.sender() instanceof Player ? io.github.toxicity188.ordel.message.MessageType.INFO
                        : io.github.toxicity188.ordel.message.MessageType.RAW, "messages.done", c.sender());
                }));
            });
        } catch (IOException e) {
            throw new IllegalStateException("Cannot initialize Ordel", e);
        }
    }
}
