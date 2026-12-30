<div align="center">

# Ordel

*Brigadier commands for Minecraft plugins and server mods*

[![Build](https://img.shields.io/github/actions/workflow/status/toxicity188/ordel/build.yml?style=flat-square&label=build)](https://github.com/toxicity188/ordel/actions/workflows/build.yml)
[![Issues](https://img.shields.io/github/issues/toxicity188/ordel?style=flat-square&logo=github)](https://github.com/toxicity188/ordel/issues)
[![License](https://img.shields.io/badge/license-MIT-blue?style=flat-square)](LICENSE.md)

[Getting started](#your-first-command) · [Guides](docs/README.md) · [Examples](docs/test-plugin.md) · [Migrating to 2.0](docs/migration.md)

</div>

---

**Ordel** builds help pages and tab completions from the commands you write in Java or Kotlin. Mojang Brigadier parses the arguments and calls your handler. If a player leaves out a required argument, Ordel shows them what to type.

```text
/dice roll 20
You rolled 13.

/dice roll
[!] Usage: /dice roll <sides>
```

Players see commands they can use. They can click a help entry to start typing a command or hover over an argument to read its description. You can edit translations in [YAML](test-plugin/src/main/resources/lang.yml) and reload them while the server runs.

## Choose your platform

Choose the adapter for your server. It brings in `ordel-core` and `ordel-engine`.

| Server | Artifact | Entry point | Java |
| --- | --- | --- | --- |
| [Paper](docs/platforms.md#paper) 1.21.4–26.4.1 | `ordel-paper` | `OrdelPaper` | 21 for 1.21.x, 25 for 26.x |
| [Spigot](docs/platforms.md#bukkit-on-spigot) 1.21.4–26.4.1 | `ordel-bukkit` | `OrdelBukkit` | 21 for 1.21.x, 25 for 26.x |
| [Fabric](docs/fabric.md) 26.4–26.4.x | `ordel-fabric` | `OrdelFabric` | 25 |
| [Velocity](docs/platforms.md#velocity) 4.4.2-SNAPSHOT | `ordel-velocity` | `OrdelVelocity` | 25 |

Paper and Velocity supply Adventure. On Spigot, your plugin creates and closes its own `BukkitAudiences` instance. Fabric requires Fabric API. You can install Ordel alongside it or bundle Ordel with your mod. Choose one installation method to avoid loading two copies.

See the [tested server builds](docs/verification.md) for exact versions.

For a custom host, use `ordel-core` with an `OrdelSenderAdapter` for localized commands, or `ordel-engine` for Brigadier alone. Both target Java 21.

## Your first command

On Paper, players can roll a die with `/dice roll <sides>` or `/d roll <sides>`. Brigadier checks that the die has between 2 and 100 sides before calling your handler.

### 1. Add Ordel

Start with a Gradle project using JDK 25 and Paper 26.4.1. This example targets Ordel `2.0.0`.

If the version you need hasn't reached Maven Central yet, [stage the artifacts locally](docs/packaging.md). Add `verification/consumer/build/repository` from your Ordel checkout as a Maven repository in the plugin project.

`build.gradle.kts`

```kotlin
plugins {
    java
    id("com.gradleup.shadow") version "9.6.1"
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://repo.redlance.org/public")
    maven("https://libraries.minecraft.net/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.4.1.build.+")
    implementation("io.github.toxicity188.ordel:ordel-paper:2.0.0")
}
```

Shadow packages Ordel with your plugin. Paper supplies Brigadier, Adventure and Netty. Leave those libraries out of the plugin JAR.

### 2. Register the command

`src/main/java/example/DicePlugin.java`

```java
package example;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import io.github.toxicity188.ordel.OrdelRegistration;
import io.github.toxicity188.ordel.paper.OrdelPaper;
import net.kyori.adventure.text.Component;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.concurrent.ThreadLocalRandom;

public final class DicePlugin extends JavaPlugin {
    private OrdelRegistration registration;

    @Override
    public void onEnable() {
        try {
            var ordel = OrdelPaper.builder().build();
            ordel.register("dice", root -> {
                root.aliases("d").autoHelp();
                root.command("roll")
                    .required("sides", IntegerArgumentType.integer(2, 100))
                    .executes(context -> {
                        int sides = IntegerArgumentType.getInteger(context, "sides");
                        int roll = ThreadLocalRandom.current().nextInt(1, sides + 1);
                        context.getSource().sendMessage(Component.text("You rolled " + roll + "."));
                        return 1;
                    });
            });
            registration = OrdelPaper.register(this, ordel);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    @Override
    public void onDisable() {
        if (registration != null) registration.close();
    }
}
```

### 3. Grant access and try it

Ordel derives permission names from the full command path. Both `/dice roll` and `/d roll` check `dice.roll`. The generated help command checks `dice.help` separately. This plugin grants both permissions to everyone.

`src/main/resources/plugin.yml`

```yaml
name: Dice
version: '1.0.0'
main: example.DicePlugin
api-version: '26.4.1'
permissions:
  dice.roll:
    default: true
  dice.help:
    default: true
```

Run `./gradlew shadowJar`. Copy the file ending in `-all.jar` from `build/libs` to your server's `plugins` directory and start Paper.

Try `/d roll 20`, then omit the number to see the usage hint. Use `/dice help` to browse commands or `/dice help search roll` to find one.

## Where to go next

- [Declare commands](docs/registration.md) with nested groups, optional arguments, flags and player-only handlers.
- [Customize help](docs/help.md) with aliases, hover text, search and pagination.
- [Translate messages](docs/language.md) with Lexel and reload them with `reloadLanguage()`.
- Browse the [Spigot](test-plugin/), [Paper](verification/paper/), [Fabric](verification/fabric/) and [Velocity](verification/velocity/) examples.
- [Build Ordel from source](docs/packaging.md) with JDK 25 and JDK 21 installed. Run `./gradlew build javadoc` from the repository root.

Found a bug? [Open an issue](https://github.com/toxicity188/ordel/issues) with your server build, Java version, Ordel version and the smallest command that reproduces it.

[MIT license](LICENSE.md)
