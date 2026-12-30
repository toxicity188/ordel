# Velocity

Target Velocity 4.4.2-SNAPSHOT on Java 25. Use the proxy's Brigadier, Adventure and command APIs. Keep the Mojang Brigadier artifact out of the proxy classpath.

## Registration and delivery

Register native `BrigadierCommand` instances with the owning plugin metadata. Check every root and alias before registration. On failure, roll back the commands already installed. During shutdown, remove only entries whose metadata still belongs to this binding.

Send messages directly to the command source. Read the player's current locale on each request and use the default language for the console. Respect proxy permissions on every execution and suggestion.

## Verification

Run `./gradlew :velocity:test :velocity-smoke:build`. Check the [proxy fixture](../verification/velocity/AGENTS.md) on a real proxy. Update the [Velocity guide](../docs/platforms.md#velocity) if registration, dependencies or sender behavior change.
