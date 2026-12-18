/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel;

import io.github.toxicity188.lexel.context.Context;
import io.github.toxicity188.ordel.message.CommandMessages;
import io.github.toxicity188.ordel.message.MessageType;
import io.github.toxicity188.ordel.sender.SenderAdapter;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.caption.StandardCaptionKeys;
import org.incendo.cloud.exception.*;
import org.incendo.cloud.minecraft.extras.MinecraftExceptionHandler;
import org.incendo.cloud.minecraft.extras.caption.ComponentCaptionFormatter;
import org.incendo.cloud.minecraft.extras.caption.RichVariable;
import net.kyori.adventure.text.Component;

import java.util.function.Consumer;

final class CloudErrors {
    private CloudErrors() {
    }

    static <C> void install(CommandManager<C> manager, SenderAdapter<C> adapter, CommandMessages<C> messages, Consumer<Throwable> logger) {
        var handler = MinecraftExceptionHandler.create(adapter::audience);
        localized(handler, messages, InvalidCommandSenderException.class, MinecraftExceptionHandler.createDefaultInvalidSenderHandler());
        localized(handler, messages, ArgumentParseException.class, MinecraftExceptionHandler.createDefaultArgumentParsingHandler());
        localized(handler, messages, NoPermissionException.class, (formatter, ctx) -> ctx.context().formatCaption(formatter,
            StandardCaptionKeys.EXCEPTION_NO_PERMISSION, org.incendo.cloud.caption.CaptionVariable.of("permission", "")));
        localized(handler, messages, InvalidSyntaxException.class, (formatter, ctx) -> ctx.context().formatCaption(formatter,
            StandardCaptionKeys.EXCEPTION_INVALID_SYNTAX, org.incendo.cloud.caption.CaptionVariable.of("correctSyntax", "")));
        handler.handler(CommandExecutionException.class, (formatter, ctx) -> {
            logger.accept(ctx.exception().getCause());
            return messages.render(MessageType.ERROR, "errors.execution", ctx.context().sender());
        });
        handler.registerTo(manager);
    }

    private static <C, T extends Throwable> void localized(MinecraftExceptionHandler<C> handler, CommandMessages<C> messages,
                                                           Class<T> type, MinecraftExceptionHandler.MessageFactory<C, T> factory) {
        handler.handler(type, (fallback, ctx) -> {
            var session = messages.session(ctx.context().sender());
            ComponentCaptionFormatter<C> formatter = (caption, sender, pattern, variables) -> {
                var key = "captions." + caption.key();
                if (!session.contains(key)) return fallback.formatCaption(caption, sender, pattern, variables);
                var values = Context.builder();
                for (var variable : variables)
                    values.put(variable.key(), variable instanceof RichVariable rich
                        ? rich.component() : Component.text(variable.value()));
                return session.render(key, values.build());
            };
            var body = factory.message(formatter, ctx);
            return body == null ? null : session.decorate(MessageType.ERROR, body.asComponent(), Context.empty());
        });
    }
}
