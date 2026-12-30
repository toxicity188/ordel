/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.engine;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * A named permission or a printable expression evaluated against the current sender.
 * {@snippet :
 * root.permission(OrdelPermission.any(
 *     OrdelPermission.named("tools.use"),
 *     OrdelPermission.named("tools.admin")
 * ));
 * }
 *
 * @param label printable expression
 * @param test evaluation against a named permission lookup
 * @since 2.0.0
 */
public record OrdelPermission(String label, Predicate<Predicate<String>> test) {
    /**
     * No permission required.
     *
     * @since 2.0.0
     */
    public static final OrdelPermission ANYONE = new OrdelPermission("", check -> true);

    /**
     * Creates a named or composite permission.
     *
     * @param label text to show authorized senders
     * @param test evaluates the expression using the platform lookup
     * @since 2.0.0
     */
    public OrdelPermission {
        Objects.requireNonNull(label);
        Objects.requireNonNull(test);
    }

    /**
     * Requires a single platform permission.
     *
     * @param name platform permission name
     * @return a single permission check
     * @since 2.0.0
     */
    public static OrdelPermission named(String name) {
        if (name.isBlank()) throw new IllegalArgumentException("Empty permission");
        return new OrdelPermission(name, check -> check.test(name));
    }

    /**
     * Requires every operand.
     *
     * @param values nonempty permission list
     * @return the conjunction
     * @since 2.0.0
     */
    public static OrdelPermission all(OrdelPermission... values) {
        return combine(true, List.of(values));
    }

    /**
     * Requires at least one operand.
     *
     * @param values nonempty permission list
     * @return the disjunction
     * @since 2.0.0
     */
    public static OrdelPermission any(OrdelPermission... values) {
        return combine(false, List.of(values));
    }

    /**
     * Tests this expression against one platform's permission lookup.
     *
     * @param lookup named permission lookup for the current sender
     * @return whether the expression passes
     * @since 2.0.0
     */
    public boolean allows(Predicate<String> lookup) {
        return test.test(lookup);
    }

    /**
     * {@return whether the expression passes without any named permissions}
     *
     * @since 2.0.0
     */
    public boolean isPublic() {
        return allows(ignored -> false);
    }

    private static OrdelPermission combine(boolean all, List<OrdelPermission> permissions) {
        if (permissions.isEmpty()) throw new IllegalArgumentException("Empty permission expression");
        var label = permissions.stream().map(p -> p.label.isEmpty() ? "*" : p.label)
            .collect(Collectors.joining(all ? " AND " : " OR ", "(", ")"));
        return new OrdelPermission(label, check -> all
            ? permissions.stream().allMatch(p -> p.allows(check))
            : permissions.stream().anyMatch(p -> p.allows(check)));
    }
}
