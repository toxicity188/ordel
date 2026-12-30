# #0010 Paper 26.4.1.build.94-beta declares JVM 25. Gradle rejected it on the Java 21 target compile classpath.

- 2026-12-30T05:47:50Z `issue`: Paper 26.4.1.build.94-beta declares JVM 25. Gradle rejected it on the Java 21 target compile classpath. [paper/build.gradle.kts]
- 2026-12-30T05:48:52Z `attempt`: Resolve the Paper API only on JVM 25 build and test configurations and keep --release 21 for the engine, Bukkit, Paper and both plugin fixtures. (worked)
- 2026-12-30T05:48:55Z `fix`: Compiled both platforms and built both test plugin Shadow JARs with the 26.4.1 APIs, using Java 25 tools and release 21.
