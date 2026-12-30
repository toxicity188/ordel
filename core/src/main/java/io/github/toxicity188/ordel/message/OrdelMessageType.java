/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.message;

/**
 * Selects a dictionary header for an outgoing message.
 * {@snippet :
 * messages.send(OrdelMessageType.INFO, "messages.ready", sender);
 * }
 *
 * @since 1.0.0
 */
public enum OrdelMessageType {
    /**
     * Informational output.
     *
     * @since 1.0.0
     */
    INFO,
    /**
     * Warning output.
     *
     * @since 1.0.0
     */
    WARN,
    /**
     * Error output.
     *
     * @since 1.0.0
     */
    ERROR,
    /**
     * Body only.
     *
     * @since 1.0.0
     */
    RAW
}
