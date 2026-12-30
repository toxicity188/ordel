# Command engine

`ordel-engine` targets Java 21. Keep this module independent of Adventure, localization and server APIs. The host supplies Brigadier. Use its argument types, contexts and suggestion providers directly.

## Declaration and access

- Keep declaration building and freezing package-private. Reject duplicate names, aliases and automatic help conflicts before publishing a root. A registered declaration is immutable.
- Use canonical paths for permission prefixes and translation keys. A string permission changes the descendant prefix. A compound permission applies to its handler. Inherit sender restrictions and explicit requirements.
- Put required arguments before optional ones. A greedy string must come last. Accept boolean flags in declaration order. Check the sender's permission before suggesting or accepting a flag.
- Preserve executable groups and aliases. Check discovery on every suggestion, even if Brigadier skips a sibling's requirement. Keep error handling scoped to roots owned by this engine.

## Check a change

Run `./gradlew :engine:test :core:test`. Exercise the native dispatcher with incomplete input, denied paths and a permission change. Check that a failed registration leaves the old roots usable. Update [registration](../docs/registration.md) and test the affected adapters when the node shape changes.
