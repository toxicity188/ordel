# Paper fixture

Use JDK 25. Build with `./gradlew :test-plugin:build`. The runnable artifact is `test-plugin/build/libs/test-plugin-1.0.0-all.jar`. Resource Factory generates paper-plugin.yml. Run `./gradlew :test-plugin:runServer` to launch Paper 26.3 on loopback in test-plugin/run. Review the Minecraft EULA and manually accept it in that directory if you agree. Stop the running server with the console stop command.

| Command | Sender and effect |
| --- | --- |
| /ot help [page] | List visible children |
| /ot heal | Restore the executing player's health and food |
| /ot world time 6000 | Set time in the executing player's world |
| /ot give PLAYER stone 4 | Deliver up to four stone to an online player's inventory |
| /ot reload | Reload the language document |

Reload uses RAW delivery for the console and INFO delivery for players.

Grant only the required permission, e.g. ordeltest.heal, ordeltest.world.time, ordeltest.give or ordeltest.reload. Help uses ordeltest.help or ordeltest.world.help. Test with both an operator and a player without permissions. Check that a hidden command disappears from help. Run reload from console and verify player-only commands are rejected there.

In a client, hover each argument, click a row, inspect the suggested prefix and confirm the game actions. Switch to Korean and repeat. Change header.info in plugins/OrdelTest/lang.yml and reload. Confirm result messages change and help stays raw. Break a template, try reload, and confirm the previous messages still work. Build and JVM tests alone do not exercise these client interactions.

## Console smoke test

```text
ordeltest help
ot help search reload
ot reload
ot give NobodyOnline stone 4
stop
```

With the bundled English defaults, the search result includes the reload command and the reload response reads `Done.`. If NobodyOnline is offline, give reports a parser error and delivers no items. To verify successful delivery, repeat with a connected player's name and check the inventory before and after.
