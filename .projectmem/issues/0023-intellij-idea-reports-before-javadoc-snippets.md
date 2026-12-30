# #0023 IntelliJ IDEA reports 빈 줄은 무시됩니다 before Javadoc snippets.

- 2026-12-30T10:06:11Z `issue`: IntelliJ IDEA reports 빈 줄은 무시됩니다 before Javadoc snippets. [core/src/main/java/io/github/toxicity188/ordel/Ordel.java:27]
- 2026-12-30T10:07:12Z `attempt`: Removed 53 ignored blank lines directly before snippet tags in 20 files. (worked)
- 2026-12-30T10:07:15Z `fix`: IntelliJ IDEA reported zero diagnostics across 35 production Java files. Gradle offline javadoc and git diff --check passed.
