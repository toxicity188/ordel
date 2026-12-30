/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.help;

/** Token styles configurable through the Ordel builder. */
public enum OrdelUsageToken {
    /** Command path. */
    LITERAL,
    /** Mandatory positional argument. */
    REQUIRED,
    /** Omissible positional argument. */
    OPTIONAL,
    /** Optional switch. */
    FLAG
}
