# #0018 Spigot 26.4.1 custom provider after Vec3 received ServerPlayerSuggestionContext. Vec3Argument.getVec3 requires CommandSourceStack. Reproduced via restored command packet.

- 2026-12-30T08:55:56Z `issue`: Spigot 26.4.1 custom provider after Vec3 received ServerPlayerSuggestionContext. Vec3Argument.getVec3 requires CommandSourceStack. Reproduced via restored command packet.
- 2026-12-30T08:57:47Z `attempt`: Use the stored stack for CraftBukkit GenericSuggestionContext and the native player stack with request permissions for player suggestions. Leave execution contexts untouched. (worked)
- 2026-12-30T08:57:50Z `fix`: Decoded Spigot 26.4.1 packet now completes 'oprobe after ~ ~ ~ ' with x0 at offset 19, matching Paper.
