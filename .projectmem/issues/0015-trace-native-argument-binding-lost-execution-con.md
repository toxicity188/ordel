# #0015 Trace native argument binding, lost execution context, suggestion serialization and _invalid interference across Spigot, Paper and Fabric.

- 2026-12-30T08:37:49Z `issue`: Trace native argument binding, lost execution context, suggestion serialization and _invalid interference across Spigot, Paper and Fabric.
- 2026-12-30T08:43:02Z `attempt`: Removing the greedy sibling exposed wildcard capture when overriding ArgumentCommandNode.listSuggestions. Use a typed factory method. (failed)
- 2026-12-30T08:44:07Z `attempt`: Engine tests passed with a typed node factory. Core needs localized syntax handling on direct dispatcher calls. Move old shared Bukkit API into each platform to avoid duplicate classes. (partial)
- 2026-12-30T09:00:28Z `attempt`: The named deferred record keeps synthetic lambda names out of usage hovers. Corrected the leftover interface-only default modifier after compilation reported it. (partial)
- 2026-12-30T09:08:00Z `attempt`: Bound native factories per host, kept original execution contexts, removed _invalid and reparsing in completion. Added typed resolver, packet checks and async range/tooltip regression. Full Gradle build passed. (worked)
- 2026-12-30T09:08:04Z `fix`: 34 tests and 16 Adventure 4 reruns passed. All 18 Bukkit hosts matched vanilla marker coordinates. Spigot/Paper 26.4.1 and Fabric 26.4.1 decoded native packet suggestions. Reload retained biome and entity type resolution. No authenticated client tested.
