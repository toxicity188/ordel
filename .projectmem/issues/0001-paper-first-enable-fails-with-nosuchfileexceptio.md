# #0001 Paper first enable fails with NoSuchFileException when gaml stages lang.yml under an absent plugin data directory.

- 2026-12-08T16:52:38Z `issue`: Paper first enable fails with NoSuchFileException when gaml stages lang.yml under an absent plugin data directory. [core/src/main/java/io/github/toxicity188/ordel/message/CommandMessages.java:125]
- 2026-12-08T16:53:51Z `attempt`: Create the language file's parent directories immediately before gaml saves a validated candidate. (worked)
- 2026-12-08T16:53:55Z `fix`: reloadRetainsSnapshotAndFile now starts with a missing nested directory. Core test passes; Paper enabled OrdelTest and produced help, reload and parser error output.
