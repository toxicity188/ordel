/*
 * This source file is part of Ordel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md for the full license text.
 */

import io.github.toxicity188.ordel.Ordel;
import io.github.toxicity188.ordel.sender.OrdelSenderAdapter;
import net.kyori.adventure.audience.Audience;

import java.util.Locale;

class Consumer {
    public static void main(String[] args) throws Exception {
        var ordel = Ordel.builder(new OrdelSenderAdapter<String>() {
            public Audience audience(String sender) { return Audience.empty(); }
            public Locale locale(String sender) { return Locale.KOREA; }
            public boolean isPlayer(String sender) { return false; }
            public boolean hasPermission(String sender, String permission) { return true; }
        }).build();
        ordel.register("sample", root -> root.autoHelp().command("status").executes(context -> 42));
        if (ordel.engine().execute("console", "sample status") != 42) throw new AssertionError();
        if (ordel.help().render("console", "sample", 1).lines().size() != 3) throw new AssertionError();
    }
}
