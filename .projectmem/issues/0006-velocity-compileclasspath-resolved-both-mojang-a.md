# #0006 Velocity compileClasspath resolved both Mojang and Velocity Brigadier via engine compileOnlyApi and velocity-api. Runtime JARs did not bundle either copy.

- 2026-12-30T05:19:50Z `issue`: Velocity compileClasspath resolved both Mojang and Velocity Brigadier via engine compileOnlyApi and velocity-api. Runtime JARs did not bundle either copy. [velocity/build.gradle.kts]
- 2026-12-30T05:20:29Z `attempt`: Excluded com.mojang:brigadier from the Velocity core edge. Both proxy compile graphs contain only velocity-brigadier, and the build passed. (worked)
- 2026-12-30T05:20:32Z `fix`: The proxy adapter and smoke plugin compile solely against Velocity Brigadier. The proxy supplies its runtime.
