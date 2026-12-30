# Working on Ordel

Start here, then read each `AGENTS.md` between the repository root and the files you plan to edit. The nearest guide takes precedence where repository instructions differ. If an API crosses module boundaries, check its callers too.

Write code, Javadoc and documentation in English. Report changes, checks and gaps to the user in Korean. Preserve unrelated work. Do not commit, push, sign, publish or upload anything without explicit authorization.

## Find the owner

| Area | Responsibility |
| --- | --- |
| [engine](engine/AGENTS.md) | Declarations, Brigadier nodes, execution and access checks |
| [core](core/AGENTS.md) | Public entry point, sender policy, help, usage and localization |
| [bukkit](bukkit/AGENTS.md) | Spigot command map, CraftBukkit argument bindings and BukkitAudiences |
| [paper](paper/AGENTS.md) | Paper command lifecycle, argument resolvers and native audiences |
| [fabric](fabric/AGENTS.md) | Fabric callbacks, native arguments and the distribution mod |
| [velocity](velocity/AGENTS.md) | Proxy commands and permissions |
| [buildSrc](buildSrc/AGENTS.md) | Shared Gradle conventions and publications |
| [test-plugin](test-plugin/AGENTS.md) | Spigot fixture and the examples shared with Paper |
| [verification](verification/AGENTS.md) | Server fixtures, isolated consumers and archive checks |
| [docs](docs/AGENTS.md) | User guides, examples and compatibility records |

The engine, core and four platform adapters are the only published libraries. Look up fixture names in [settings](settings.gradle.kts) and dependency versions in the [catalog](gradle/libs.versions.toml). For snapshots and dynamic versions, inspect the API Gradle actually resolved.

## Skills and tools

Use the project skills that match the work. Read their instructions before editing.

- [Code naming](.agents/skills/code-naming/SKILL.md) covers new names, renames and public contracts.
- [Code formatting](.agents/skills/code-formatting/SKILL.md) covers source and build script layout.
- [Java style](.agents/skills/java-code-style/SKILL.md) covers Java APIs, nullability, tests and Javadoc.
- [Kotlin style](.agents/skills/kotlin-code-style/SKILL.md) covers Kotlin, Gradle Kotlin DSL and Java interoperability.

When available, use `humanize-english` to review the finished English prose. Preserve commands, identifiers, links, versions and limitations. If a required skill is missing, name it and follow the host's fallback instructions.

When you add or revise a project skill, update its `SKILL.md` and the list above together. Explain when to use it and check its examples against the current tools. Keep module rules in the nearest `AGENTS.md` so a skill can serve more than one module.

Inspect the working tree before editing. Use CodeGraph to trace callers, context-mode for large logs and projectmem to record issues, attempts, verified fixes and decisions when those tools are available. Check stale results against the working tree. Never record credentials or private server data.

## Working with other agents

When delegation is authorized, give each agent one question or a distinct set of files. Start with read-only research if ownership is unclear. Agree on shared API changes before editing consumers. Assign one owner to shared files such as the catalog, settings, README and workflows.

Ask each agent to return the files it changed, evidence for its findings, commands it ran and unresolved risks. The coordinating agent reviews the combined diff, reconciles conflicting advice, runs cross-module checks and reports the result. Delegation never grants permission to release or contact third parties.

## API conventions

Design the public API for Java and check how it reads in Kotlin. Prefix public domain types with `Ordel` and put platform names last, as in `OrdelPaper`. Name internal classes for their role. Use `S` for the source and `T` for an argument value. Use `is` for state, `can` for access and `OrNull` for nullable lookups.

Brigadier owns parsing and execution. Keep host types in their adapters. Preserve the same sender and permission checks in execution, suggestions, help and error messages. Hiding a command controls discovery. It never grants or revokes permission. Each adapter returns an `OrdelRegistration` that callers can close more than once.

## Updating documentation

Update the affected guide, public Javadoc and runnable example with each behavior change. Follow the [documentation checklist](docs/AGENTS.md). Update this map and the nearest module guide when ownership, dependencies or verification steps change. Keep contributor instructions out of the user quick start.

When adding or moving a module, give it a local `AGENTS.md` and update the ownership map. Include the module's responsibilities, its build or test command and any host requirements. Link back to shared procedures instead of copying them.

## Verification and release

Run the smallest check that exercises the change, then check affected consumers. For documentation changes, verify paths, links and commands and compile changed examples. For a release candidate, use the wrapper with JDK 25 and JDK 21 installed.

```sh
./gradlew clean test check build javadoc generatePomFileForMavenPublication generateMetadataFileForMavenPublication
```

Run the [packaging checks](docs/packaging.md) and the [server matrix](verification/AGENTS.md). Inspect the actual archives and both Maven and Gradle metadata. Keep interactive servers out of normal builds.

Check that the release tag matches `project_version` in [gradle.properties](gradle.properties). Signing and remote repositories require `-Prelease=true`. Keep credentials in the workflow's secret store. A request to prepare a release does not authorize publishing it.

Report the tested versions, commands, failures, fallbacks and anything left unverified. Distinguish console checks from player interaction and local builds from published releases.
