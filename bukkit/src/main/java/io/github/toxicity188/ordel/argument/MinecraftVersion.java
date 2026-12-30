/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.ordel.argument;

import org.jetbrains.annotations.NotNullByDefault;

import java.util.regex.Pattern;

/** Numeric Minecraft release, independent of the Bukkit revision or Paper build. */
@NotNullByDefault
record MinecraftVersion(int major, int minor, int patch) implements Comparable<MinecraftVersion> {
    static final MinecraftVersion V1_21_11 = new MinecraftVersion(1, 21, 11);
    private static final Pattern RELEASE = Pattern.compile("([0-9]+)[.]([0-9]+)(?:[.]([0-9]+))?(?:-.*|[.]build[.].*)?");

    static MinecraftVersion parse(String version) {
        var match = RELEASE.matcher(version);
        if (!match.matches()) throw new IllegalArgumentException("Invalid Minecraft version " + version);
        return new MinecraftVersion(
            Integer.parseInt(match.group(1)),
            Integer.parseInt(match.group(2)),
            match.group(3) == null ? 0 : Integer.parseInt(match.group(3))
        );
    }

    @Override
    public int compareTo(MinecraftVersion other) {
        int result = Integer.compare(major, other.major);
        if (result == 0) result = Integer.compare(minor, other.minor);
        return result == 0 ? Integer.compare(patch, other.patch) : result;
    }
}
