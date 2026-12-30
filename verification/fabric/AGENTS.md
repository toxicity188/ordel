# Fabric consumer

[Stage the library artifacts](../consumer/AGENTS.md) before running `./gradlew -p verification/fabric build`. Keep this build independent of the root classpath.

Install the consumer, the production Ordel mod and Fabric API on the dedicated server described in the [Fabric guide](../../docs/fabric.md). Run `ordelsmoke`, `ordelsmoke play` and `ordelsmoke play 5` to check the root command, a missing argument and a valid argument. Reload server data, then check `ordelsmoke play 9` and `ordelsmoke help`. Verify a single response per invocation and inspect the log for duplicate mod IDs or missing classes.
