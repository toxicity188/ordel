# #0004 Paper 1.21.4 has no zero-argument Commands constructor. Paper 1.21.5 enabled but did not deliver the console test commands.

- 2026-12-30T05:02:37Z `issue`: Paper 1.21.4 has no zero-argument Commands constructor. Paper 1.21.5 enabled but did not deliver the console test commands. [bukkit/src/main/java/io/github/toxicity188/ordel/bukkit/NativeCommands.java]
- 2026-12-30T05:05:29Z `attempt`: Use Paper's forwarding command map dispatcher directly to avoid wrapping a vanilla wrapper in a Bukkit command. Paper 1.21.4 and 1.21.5 both executed ot help, ot rl and invalid give. (worked)
- 2026-12-30T05:05:33Z `fix`: Paper 1.21.4 and 1.21.5 console sessions produced two Usage messages and a successful reload with native dispatcher installation.
