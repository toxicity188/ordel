/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.help;

/**
 * Token styles configurable through the Ordel builder.
 * {@snippet :
 * builder.usageStyle(OrdelUsageToken.REQUIRED, Style.style(NamedTextColor.YELLOW));
 * }
 *
 * @since 2.0.0
 */
public enum OrdelUsageToken {
    /**
     * Command path.
     *
     * @since 2.0.0
     */
    LITERAL,
    /**
     * Mandatory positional argument.
     *
     * @since 2.0.0
     */
    REQUIRED,
    /**
     * Omissible positional argument.
     *
     * @since 2.0.0
     */
    OPTIONAL,
    /**
     * Optional switch.
     *
     * @since 2.0.0
     */
    FLAG
}
