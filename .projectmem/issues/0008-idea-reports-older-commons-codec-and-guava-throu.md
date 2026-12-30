# #0008 IDEA reports older commons-codec and Guava through the license plugin and Spigot test classpath. Check resolved versions separately from host dependencies.

- 2026-12-30T05:35:00Z `issue`: IDEA reports older commons-codec and Guava through the license plugin and Spigot test classpath. Check resolved versions separately from host dependencies.
- 2026-12-30T05:36:20Z `attempt`: Constrained the build plugin runtime to commons-codec 1.23.0 and Bukkit tests to Guava 33.8.0-jre. (worked)
- 2026-12-30T05:36:22Z `fix`: Gradle dependencyInsight confirms both selected versions on buildSrc runtimeClasspath and bukkit testRuntimeClasspath. Host libraries remain host-owned.
