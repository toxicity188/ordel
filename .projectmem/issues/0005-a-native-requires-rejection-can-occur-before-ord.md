# #0005 A native requires rejection can occur before Ordel's syntax handler. Console input ot heal produced host feedback that echoed raw input.

- 2026-12-30T05:08:09Z `issue`: A native requires rejection can occur before Ordel's syntax handler. Console input ot heal produced host feedback that echoed raw input. [bukkit/src/main/java/io/github/toxicity188/ordel/bukkit/BukkitOrdel.java]
- 2026-12-30T05:10:28Z `attempt`: Preflight only owned literal nodes for Bukkit console and player events using Brigadier canUse. Spigot and Paper 1.21.4 now deliver a single localized denial. (worked)
- 2026-12-30T05:10:31Z `fix`: Console ot heal on Spigot and Paper 1.21.4 produced one [!] Invalid command message with a help link. No host echo.
