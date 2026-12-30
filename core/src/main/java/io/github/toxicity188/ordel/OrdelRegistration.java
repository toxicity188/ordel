/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel;

/**
 * A platform command binding. Close on the same lifecycle thread used for registration.
 * Fabric applies removal when the server next rebuilds its command dispatcher.
 *
 * @since 2.0.0
 */
@FunctionalInterface
public interface OrdelRegistration extends AutoCloseable {
    /** Releases this registration. Repeated calls have no effect. */
    @Override
    void close();
}
