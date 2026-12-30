# Ordel and localized help

`ordel-core` targets Java 21. Keep `Ordel` and its builder at the package root. Put presentation in `help`, language services in `message` and sender adaptation in `sender`. Keep concrete platform types outside core.

## Rendering and reload

- Capture one language snapshot and locale for each message or page. Use gaml for YAML and Lexel for templates. Compile and validate new definitions before saving them or replacing the active snapshot. If validation fails, keep the previous snapshot. Leave command registrations alone during reload.
- Filter by sender, permission and discovery before counting entries. Hide inaccessible flags. Preserve quoted search terms across pages. Rendering must never execute commands, suggestion providers or dynamic defaults.
- Use the same usage component in help and unambiguous syntax errors. Suggest only a verified literal prefix. Preserve nested styles and events. Build Adventure events in Java and pass untrusted text as literal values.
- Apply a typed header once at delivery. Keep raw messages and help unprefixed. Fall back safely on template failures. Never send exception details, hidden input or unresolved placeholders to the sender.

## Check a change

Run `./gradlew :core:test :core:testAdventure4`. The second task runs the compiled suite on Java 21 with Adventure 4.20.0. Check component events as well as text. Cover English and Korean, player and console, missing arguments and failed reloads.

Keep [help](../docs/help.md), [language](../docs/language.md), [bundled defaults](src/main/resources/io/github/toxicity188/ordel/lang.yml) and the [fixture language](../test-plugin/src/main/resources/lang.yml) consistent. Document schema changes in [migration](../docs/migration.md).
