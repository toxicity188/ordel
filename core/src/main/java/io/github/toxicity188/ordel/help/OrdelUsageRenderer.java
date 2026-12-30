/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.help;

import io.github.toxicity188.lexel.context.Context;
import io.github.toxicity188.ordel.engine.OrdelCommand;
import io.github.toxicity188.ordel.message.OrdelMessages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.Style;

import java.util.Map;

/**
 * Shared composition of literal prefixes and independently styled, hoverable arguments.
 *
 * @param <S> platform source type
 * @since 2.0.0
 */
final class OrdelUsageRenderer<S> {
    private final Map<OrdelUsageToken, Style> styles;
    private final boolean permissions;

    OrdelUsageRenderer(Map<OrdelUsageToken, Style> styles, boolean permissions) {
        this.styles = styles;
        this.permissions = permissions;
    }

    Component description(OrdelMessages<S>.Session session, String key) {
        return session.contains(key) ? session.render(key) : Component.empty();
    }

    private Component renderToken(OrdelMessages<S>.Session session, OrdelUsageToken kind, String text, String type,
                            String aliases, String value, Component description, String permission) {
        var color = switch (kind) {
            case LITERAL -> NamedTextColor.GOLD;
            case REQUIRED -> NamedTextColor.YELLOW;
            case OPTIONAL -> NamedTextColor.GRAY;
            case FLAG -> NamedTextColor.AQUA;
        };
        var key = "help." + kind.name().toLowerCase(java.util.Locale.ROOT);
        var context = Context.builder().put("name", text).put("type", type).put("aliases", aliases)
            .put("default", value).put("description", description)
            .put("required", kind == OrdelUsageToken.REQUIRED ? "required" : "optional")
            .put("permission", permissions ? permission : "").build();
        var hover = session.render(session.contains(key) ? key : "help.argument", context);
        if (permissions && !permission.isBlank()) hover = hover.appendNewline().append(Component.text(permission));
        return Component.text(text).style(styles.getOrDefault(kind, Style.style(color))).hoverEvent(hover);
    }

    Component render(S source, OrdelCommand<S> route, String path, OrdelMessages<S>.Session session) {
        var syntax = Component.text();
        boolean executable = route.isExecutable() && route.canExecute(source);
        var label = executable ? route.permission().label() : "";
        var aliases = route.names();
        syntax.append(renderToken(session, OrdelUsageToken.LITERAL, "/" + path, "literal",
            String.join(", ", aliases.subList(1, aliases.size())), "", description(session, route.description()), label));
        boolean more = !route.children().isEmpty();
        if (executable) {
            for (var argument : route.parameters()) {
                var name = argument.name();
                syntax.appendSpace().append(renderToken(session, argument.optional() ? OrdelUsageToken.OPTIONAL : OrdelUsageToken.REQUIRED,
                    argument.optional() ? "[" + name + "]" : "<" + name + ">", argument.type().getClass().getSimpleName(),
                    "", argument.defaultLabel(), description(session, route.argumentDescription(name)), ""));
                more = true;
            }
            for (var entry : route.flags().entrySet()) {
                var flag = entry.getKey();
                if (!route.canUseFlag(source, flag)) continue;
                syntax.appendSpace().append(renderToken(session, OrdelUsageToken.FLAG, "[" + flag + "]", "flag", "", "",
                    description(session, route.argumentDescription(flag)), entry.getValue().label()));
                more = true;
            }
        }
        // ComponentLike has the same JVM descriptor on Adventure 4 and 5.
        return syntax.clickEvent(ClickEvent.suggestCommand("/" + path + (more ? " " : ""))).asComponent();
    }
}
