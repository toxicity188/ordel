# Velocity fixture

Run `./gradlew :velocity-smoke:build` and install `verification/velocity/build/libs/velocity-smoke-all.jar` on the [target proxy](../../velocity/AGENTS.md). Keep the plugin descriptor in the JAR and leave Adventure, Brigadier and proxy classes on the host.

Check registration, removal and reinstallation. Run `ordelsmoke`, `ordelsmoke play` and `ordelsmoke play 5`. Expect one success, one usage hint and one success containing the parsed value. Shut the proxy down through its console.
