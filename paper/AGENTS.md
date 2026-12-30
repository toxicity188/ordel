# Paper

Compile against `26.4.1.build.+` with JDK 25. Keep Java 21 bytecode so the same artifact can run on older servers. Paper supplies Adventure, Brigadier and Netty. Keep Spigot, `ordel-bukkit`, BukkitAudiences and private Adventure copies out of the runtime graph.

## Lifecycle

Subscribe when the plugin starts. Install nodes through `LifecycleEvents.COMMANDS` whenever Paper rebuilds its dispatcher. Check collisions before registration and keep track of owned nodes. After close, callbacks must skip this registration. Never remove another plugin's replacement command.

Use `CommandSourceStack.getSender()` for the Bukkit source and Paper's native audience and player locale. Preserve parsed values, suggestion visibility and permissions when adapting nodes. Use the public Paper API without NMS reflection.

## Verification

Run `./gradlew :paper:test :core:testAdventure4 :paper-test-plugin:build`. Check the [Paper fixture](../verification/paper/AGENTS.md) on the [server matrix](../verification/AGENTS.md). Verify that aliases and namespaced commands survive `minecraft:reload` on the oldest and newest builds. Update the [Paper guide](../docs/platforms.md#paper) and README if setup changes.

The sender view in `bukkit/src/shared/java` compiles into each adapter independently. Bind `ArgumentTypes` on each commands event and resolve with the original Paper stack. Keep the Paper publication free of an ordel-bukkit dependency.
