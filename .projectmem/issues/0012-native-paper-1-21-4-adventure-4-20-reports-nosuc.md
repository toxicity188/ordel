# #0012 Native Paper 1.21.4 Adventure 4.20 reports NoSuchMethodError TextComponent.Builder.build() returning Component while rendering usage compiled with Adventure 5.

- 2026-12-30T05:50:10Z `issue`: Native Paper 1.21.4 Adventure 4.20 reports NoSuchMethodError TextComponent.Builder.build() returning Component while rendering usage compiled with Adventure 5.
- 2026-12-30T05:51:52Z `attempt`: Changed the Usage text builder to ComponentLike.asComponent(), with a matching JVM descriptor in Adventure 4 and 5. Added testAdventure4 on Java 21. (worked)
- 2026-12-30T05:51:55Z `fix`: Native Paper 1.21.4 now prints usage twice and handles console commands without linkage errors. Core testAdventure4 passes against Adventure 4.20.0.
