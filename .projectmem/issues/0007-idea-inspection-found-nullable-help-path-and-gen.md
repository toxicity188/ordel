# #0007 IDEA inspection found nullable help path and generated action, unchecked Fabric root lookup and subscription nullability, and warnings in Bukkit reflection, sender adapters and tests.

- 2026-12-30T05:29:24Z `issue`: IDEA inspection found nullable help path and generated action, unchecked Fabric root lookup and subscription nullability, and warnings in Bukkit reflection, sender adapters and tests. [core/src/main/java/io/github/toxicity188/ordel/HelpRenderer.java]
- 2026-12-30T05:39:42Z `attempt`: Validated Bukkit sender methods during installation, made nullable cases explicit, simplified test assertions and exercised Fabric registration through a real callback. (worked)
- 2026-12-30T05:39:49Z `fix`: IDEA reports zero Java errors and warnings for imported modules. All 20 tests pass, including duplicate registration, repeated close and reload in OrdelFabricTest.
