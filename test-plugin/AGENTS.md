# Spigot fixture and shared examples

This project is a test plugin. Exclude it from publication. The Spigot plugin owns its BukkitAudiences instance and relocates Adventure. The [Paper fixture](../verification/paper/AGENTS.md) builds the same commands and resources with a different entry point.

Put shared declarations in [TestCommands](src/shared/java/io/github/toxicity188/ordel/example/TestCommands.java). Keep the shared source compatible with both APIs and use public Ordel methods. Keep the command permissions in [plugin.yml](src/main/resources/plugin.yml) and translations in [lang.yml](src/main/resources/lang.yml) consistent with the handlers. Preserve the oldest supported descriptor version.

Run `./gradlew :test-plugin:build :paper-test-plugin:build` after editing shared files. Install the Spigot Shadow JAR on Spigot only. The `:test-plugin:runServer` shortcut launches the Paper fixture. Follow the [server checks](../verification/AGENTS.md) and update the [manual tests](../docs/test-plugin.md).
