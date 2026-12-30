# Paper fixture

Start with `./gradlew :paper-test-plugin:runServer -PpaperVersion=1.21.4`. Change the version for each remaining [matrix entry](../AGENTS.md). Each run uses `test-plugin/run/<version>`. Load only the Paper Shadow JAR. Both examples use the same plugin ID, so loading both makes the result ambiguous.

Keep Paper's entry point here and game actions in [the shared fixture](../../test-plugin/AGENTS.md). Check that closing the first subscription prevents duplicate registration. On the oldest and newest servers, run `minecraft:reload`, wait for completion, then check `ot help`, `ot give` and `ordeltest:ot give`.
