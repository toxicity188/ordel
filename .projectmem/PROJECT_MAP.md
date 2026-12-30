# Project Map - ordel

## Project purpose

Ordel compiles command declarations into Mojang Brigadier nodes. The engine handles permissions, arguments, registration, dispatch and suggestions. Core supplies localized help, usage and message delivery through Adventure, gaml and Lexel.

## Stack
- Tags: java, gradle, kotlin, brigadier

## Structure
- `engine/` contains OrdelCommand and OrdelEngine.
- `core/` contains Ordel, OrdelHelpRenderer, OrdelUsageRenderer and OrdelMessages.
- `bukkit/`, `paper/`, `fabric/` and `velocity/` install native Brigadier nodes.
- `docs/packaging.md` describes the six publications and isolated consumer checks.
- `test-plugin/` and `verification/` contain non-published fixtures.
