/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.fabric;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import io.github.toxicity188.ordel.engine.OrdelArgument;
import io.github.toxicity188.ordel.engine.OrdelPermission;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.world.flag.FeatureFlagSet;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class OrdelFabricTest {
    @Test
    void preservesVanillaParsersAndSuggestions() throws IOException {
        var arguments = List.of(
            OrdelFabricArguments.vec3("position"),
            OrdelFabricArguments.blockPos("block"),
            OrdelFabricArguments.player("player"),
            OrdelFabricArguments.players("players"),
            OrdelFabricArguments.entity("entity"),
            OrdelFabricArguments.entities("entities")
        );
        var ordel = OrdelFabric.builder((_, _) -> true).build();
        ordel.register("native", root -> arguments.forEach(argument ->
            root.command(argument.name()).argument(argument).executes(_ -> 1)));
        try (var _ = OrdelFabric.registerWithPermissions(ordel)) {
            var root = rebuild().getRoot().getChild("native");
            for (var argument : arguments) {
                var command = root.getChild(argument.name());
                var node = (ArgumentCommandNode<?, ?>) command.getChild(argument.name());
                assertSame(argument.type(), node.getType());
                assertNull(node.getCustomSuggestions());
            }
        }
    }

    @Test
    void onlyExplicitSuggestionsRequestTheServerAfterEachRebuild() throws IOException {
        var ordel = OrdelFabric.builder((_, _) -> true).build();
        ordel.register("tools", root -> {
            root.aliases("t").pagedHelp("h");
            root.command("use").required("item", StringArgumentType.string())
                .suggests(OrdelArgument.strings(_ -> List.of("stone"))).executes(_ -> 1);
        });
        try (var _ = OrdelFabric.registerWithPermissions(ordel)) {
            for (var dispatcher : List.of(rebuild(), rebuild())) {
                for (var name : List.of("tools", "t")) {
                    var root = dispatcher.getRoot().getChild(name);
                    assertEquals(List.of(), serverArguments(root));
                    assertEquals(List.of("item"), serverArguments(root.getChild("use")));
                }
            }
        }
    }

    private static List<String> serverArguments(CommandNode<?> parent) {
        return parent.getChildren().stream()
            .filter(node -> node instanceof ArgumentCommandNode<?, ?> arg && arg.getCustomSuggestions() != null)
            .map(CommandNode::getName).toList();
    }

    @Test
    void namedPermissionsRegisterWithoutOptionalProvider() throws IOException {
        var ordel = OrdelFabric.builderWithPermissions().build();
        ordel.register("named", root -> root.executes(_ -> 1));
        try (var _ = OrdelFabric.registerWithPermissions(ordel)) {
            assertNotNull(rebuild().getRoot().getChild("named"));
        }
        assertNull(rebuild().getRoot().getChild("named"));
    }

    @Test
    void customPermissionsInstallAndCloseWithoutVanillaBootstrap() throws IOException {
        var ordel = OrdelFabric.builder((_, permission) -> permission.equals("tools.view")).build();
        ordel.register("tools", root -> root.command("view").executes(_ -> 1));
        try (var _ = OrdelFabric.registerWithPermissions(ordel)) {
            assertNotNull(rebuild().getRoot().getChild("tools").getChild("view"));
        }
        assertNull(rebuild().getRoot().getChild("tools"));
    }

    @Test
    void closedSubscriptionDoesNotInstallOnReload() throws IOException {
        var ordel = OrdelFabric.builder().build();
        ordel.register("example", root -> root.permission(OrdelPermission.ANYONE).executes(_ -> 1));
        var subscription = OrdelFabric.register(ordel);
        try (subscription) {
            var dispatcher = rebuild();
            assertNotNull(dispatcher.getRoot().getChild("example"));
            assertThrows(IllegalArgumentException.class, () -> OrdelFabric.install(dispatcher, ordel));
        }
        subscription.close();
        assertNull(rebuild().getRoot().getChild("example"));
    }

    private static CommandDispatcher<CommandSourceStack> rebuild() {
        var dispatcher = new CommandDispatcher<CommandSourceStack>();
        var context = CommandBuildContext.simple(FeatureFlagSet.of());
        CommandRegistrationCallback.EVENT.invoker().register(dispatcher, context, Commands.CommandSelection.DEDICATED);
        return dispatcher;
    }
}
