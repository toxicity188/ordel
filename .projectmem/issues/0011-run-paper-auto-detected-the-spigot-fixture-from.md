# #0011 run-paper auto-detected the Spigot fixture from its own project and also remapped the Paper artifact passed via pluginJars.

- 2026-12-30T05:49:06Z `issue`: run-paper auto-detected the Spigot fixture from its own project and also remapped the Paper artifact passed via pluginJars. [test-plugin/build.gradle.kts]
- 2026-12-30T05:50:13Z `attempt`: Moved run-paper to the Paper fixture. Retained the existing :test-plugin:runServer task as a dependency on the native run task. (worked)
- 2026-12-30T05:50:28Z `fix`: Both endpoint logs now load only the Paper plugin through :paper-test-plugin:runServer. No ambiguous plugin warning.
