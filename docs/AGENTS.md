# Documentation updates

Write for plugin and mod developers. Keep the [README](../README.md) focused on choosing an adapter and running a first command. Use the [guide index](README.md) for longer topics. Keep agent instructions in the relevant `AGENTS.md`.

## What to update

| When a change affects | Update in the same change |
| --- | --- |
| Public names, signatures or defaults | Javadoc, [registration](registration.md), affected examples and [migration](migration.md) for breaking changes |
| Permissions, visibility, syntax or suggestions | [Registration](registration.md), [help](help.md) and examples showing allowed and denied input |
| Translations, headers, schema or reloads | [Language](language.md), bundled defaults and [example translations](../test-plugin/src/main/resources/lang.yml) |
| Adapter setup, runtime ownership or supported versions | README compatibility table, [platforms](platforms.md) or [Fabric](fabric.md), and [test plugin](test-plugin.md) where relevant |
| Artifacts, dependency scopes, CI or release steps | [Packaging](packaging.md), affected build commands and the appropriate module guide |
| Completed server checks | [Verification](verification.md) with exact versions, observed results and untested cases |

Add new guides to the index. Fix inbound links when moving or retiring a page. Explain each procedure in one guide and link to it from other pages.

## Before handing off

Read the changed pages in full. Check relative links, heading anchors, filenames and case. Compile edited examples against the public artifacts. If you give an expected result, run the example on the target platform when available. Distinguish a version selected by the build from versions tested on a server.

Review the English for clarity after technical checks. Preserve code, paths, version strings and qualifications. If an example changes during review, check it again. Report any missing verification explicitly.
