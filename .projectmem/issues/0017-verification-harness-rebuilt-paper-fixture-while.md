# #0017 Verification harness rebuilt Paper fixture while two hosts read it, yielding class loading failures. Some Spigot runs also queued marker selectors before chunk load.

- 2026-12-30T08:55:25Z `issue`: Verification harness rebuilt Paper fixture while two hosts read it, yielding class loading failures. Some Spigot runs also queued marker selectors before chunk load.
- 2026-12-30T08:56:51Z `attempt`: Run from completed JARs and wait for forceload confirmation before summoning a tagged marker. (worked)
- 2026-12-30T08:56:54Z `fix`: All 18 native logs show two localized give usage messages, Vec3, Nether BlockPos, two single marker reads, Entities 1, pig and zombie, and shutdown.
