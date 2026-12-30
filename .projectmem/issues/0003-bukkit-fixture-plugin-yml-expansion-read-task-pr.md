# #0003 Bukkit fixture plugin.yml expansion read Task.project during processResources with the Gradle configuration cache enabled.

- 2026-12-30T05:00:07Z `issue`: Bukkit fixture plugin.yml expansion read Task.project during processResources with the Gradle configuration cache enabled. [test-plugin/build.gradle.kts]
- 2026-12-30T05:00:30Z `attempt`: Captured the plugin version in task configuration. :test-plugin:shadowJar passed with the configuration cache. (worked)
- 2026-12-30T05:00:33Z `fix`: Capture project.version before resource expansion. Gradle stored the configuration cache and built the plugin.
