# #0022 Ordel.handleFailure can discard localized syntax components and show English Usage.

- 2026-12-30T09:58:01Z `issue`: Ordel.handleFailure can discard localized syntax components and show English Usage. [core/src/main/java/io/github/toxicity188/ordel/Ordel.java]
- 2026-12-30T10:00:40Z `attempt`: Normalizing only the root style still failed localizedFailuresKeepInteractiveComponents on both Adventure versions. (failed)
- 2026-12-30T10:02:11Z `attempt`: Compare compacted hint with template style and require original click action. Both core suites passed. (worked)
- 2026-12-30T10:02:15Z `fix`: Ordel.handleFailure accepts inherited template styles after compacting. localizedFailuresKeepInteractiveComponents passed on Adventure 4 and 5.
