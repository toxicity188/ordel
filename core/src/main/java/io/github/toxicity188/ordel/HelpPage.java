/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel;

import java.util.List;

import net.kyori.adventure.text.Component;

/**
 * Immutable page of rendered lines, including its header and footer.
 *
 * @param page  current one-based page
 * @param pages total pages
 * @param lines ordered output
 * @since 1.0.0
 */
public record HelpPage(int page, int pages, List<Component> lines) {
    /**
     * Copies the rendered lines.
     * {@snippet :
     * var page = new HelpPage(1, 1, List.of(Component.text("Ready")));
     * }
     * @param page  one-based page number
     * @param pages total number of pages
     * @param lines rendered output in delivery order
     * @since 1.0.0
     */
    public HelpPage {
        if (page < 1 || pages < page) throw new IllegalArgumentException("Invalid help page " + page + "/" + pages);
        lines = List.copyOf(lines);
    }
}
