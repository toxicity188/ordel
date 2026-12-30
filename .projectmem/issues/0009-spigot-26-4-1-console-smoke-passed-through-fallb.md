# #0009 Spigot 26.4.1 console smoke passed through fallback because the renamed numeric NMS class suffix became IntegerOrdelArgument.

- 2026-12-30T05:40:11Z `issue`: Spigot 26.4.1 console smoke passed through fallback because the renamed numeric NMS class suffix became IntegerOrdelArgument. [bukkit/src/main/java/io/github/toxicity188/ordel/bukkit/BukkitBrigadierBridge.java]
- 2026-12-30T05:41:51Z `attempt`: Restored the Minecraft numeric wrapper suffix Argument. Added verify-bukkit-log.ps1 and reproduced the failure on the previous console log. (worked)
- 2026-12-30T05:41:54Z `fix`: Rebuilt the fixture and reran Spigot 26.4.1. All 18 Spigot and Paper logs pass verify-bukkit-log.ps1 including native registration and response counts.
