# #0016 Spigot 1.21.4 and 26.4.1 /execute run cannot find wrapper-only plugin commands. Direct Vec3 and registry parsing succeed.

- 2026-12-30T08:47:33Z `issue`: Spigot 1.21.4 and 26.4.1 /execute run cannot find wrapper-only plugin commands. Direct Vec3 and registry parsing succeed.
- 2026-12-30T08:49:37Z `attempt`: Attach identical nodes to the vanilla dispatcher and 26.4 ParseBox/SuggestionBox. Remove only owned nodes on close. (worked)
- 2026-12-30T08:49:42Z `fix`: Spigot 1.21.4, 26.3 and 26.4.1 now resolve execute positioned rotated run to (7.5,22,31.5) and execute in the_nether to the Nether block (10,20,31).
