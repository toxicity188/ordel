/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.sender;

import net.kyori.adventure.audience.Audience;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Maps a caller-owned sender on the thread chosen by the host.
 *
 * @param <S> sender type
 * @since 1.0.0
 */
public interface OrdelSenderAdapter<S> {
    /**
     * Tests a named permission. Unmapped permissions are denied by default.
     *
     * @param sender current sender
     * @param permission platform permission name
     * @return whether the permission is granted
     * @since 2.0.0
     */
    default boolean hasPermission(S sender, String permission) {
        return false;
    }

    /**
     * Selects the delivery audience.
     * {@snippet :
     * adapter.audience(sender).sendMessage(Component.text("Ready"));
     * }
     *
     * @param sender current sender
     * @return the audience receiving messages for this sender
     * @since 1.0.0
     */
    Audience audience(S sender);

    /**
     * Selects translations for one render operation.
     * {@snippet :
     * var locale = Optional.ofNullable(adapter.locale(sender));
     * }
     *
     * @param sender current sender
     * @return the preferred locale, or null to use default definitions
     * @since 1.0.0
     */
    @Nullable Locale locale(S sender);

    /**
     * Identifies player senders.
     * {@snippet :
     * boolean player = adapter.isPlayer(sender);
     * }
     *
     * @param sender current sender
     * @return whether the sender represents a player
     * @since 1.0.0
     */
    boolean isPlayer(S sender);
}
