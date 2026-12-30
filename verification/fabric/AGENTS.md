# Fabric consumer

[Stage the library artifacts](../consumer/AGENTS.md) before running `./gradlew -p verification/fabric build`. Keep this build independent of the root classpath.

Install the consumer, the production Ordel mod, Fabric API and the external runtime libraries on the dedicated server described in the [Fabric guide](../../docs/fabric.md). Run `ordelsmoke`, `ordelsmoke play` and `ordelsmoke play 5` to check the root command, a missing argument and a valid argument. Reload server data, then check `ordelsmoke play 9` and `ordelsmoke help`. Check for `Native packet OK` from `ordelsmoke` before and after reload. Verify one result per command and inspect the log for duplicate mod IDs or missing classes.
