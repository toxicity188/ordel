# #0014 OrdelBukkitTest fails JUnit discovery with missing Brigadier ArgumentType and CommandContext. The Bukkit build references libs.spigot instead of the shared Paper classpath.

- 2026-12-30T07:37:24Z `issue`: OrdelBukkitTest fails JUnit discovery with missing Brigadier ArgumentType and CommandContext. The Bukkit build references libs.spigot instead of the shared Paper classpath.
- 2026-12-30T07:38:27Z `attempt`: Confirmed testRuntimeOnly(libs.brigadier) fixes JUnit discovery on the Spigot classpath. OrdelBukkitTest passed with the original permission, locale and audience assertions. (worked)
- 2026-12-30T07:39:40Z `fix`: Spigot and Paper use their own compileOnly APIs and fixtures per corrected instructions. With testRuntimeOnly Brigadier 1.3.10, all 3 Bukkit and 2 Paper tests passed. Verified both classpaths and six distributions.
