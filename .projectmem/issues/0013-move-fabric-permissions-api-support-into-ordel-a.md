# #0013 Move Fabric Permissions API support into Ordel and keep host APIs off adapter consumer classpaths.

- 2026-12-30T07:04:48Z `issue`: Move Fabric Permissions API support into Ordel and keep host APIs off adapter consumer classpaths.
- 2026-12-30T07:25:20Z `attempt`: Moved optional Fabric Permissions API v0 into Ordel, shared the Paper classpath and compiled Fabric against 26.4. Separate POM and module consumers passed. (worked)
- 2026-12-30T07:25:43Z `attempt`: A runtime-only transitive Fabric permission v1 module broke Kotlin compilation. Loom injects PermissionContextOwner into Entity, so consumers also need its compile classpath. (failed)
- 2026-12-30T07:28:16Z `attempt`: Export Fabric API v1 permission types through Ordel Gradle apiElements for Loom consumers. BetterModel test and Fabric build passed with no direct permissions dependency. (worked)
- 2026-12-30T07:28:37Z `fix`: Ordel 2.0.0 published locally after test check build javadoc. Verified POM and module consumers, 26.4.1 fixture and 26.4 Fabric metadata. Paper, Bukkit and Velocity host APIs no longer propagate. Live grants were not exercised.
