---
name: code-naming
description: Choose, review, and refactor names for code symbols across languages. Use when naming types, functions, methods, fields, variables, or constants, or when checking whether a rename preserves external contracts.
---

# Code naming

Follow the project's language idioms, casing, and domain vocabulary. Read the declaration and representative call sites. Identify what the symbol represents, what it owns, and when it is used. Keep an existing name if it already communicates those facts.

## Types and roles

Start with a domain noun. Add a role when it distinguishes related responsibilities. For example, a route definition describes one route, a route compiler prepares rules, and a route registry resolves registered routes.

| Role | Responsibility | Example |
| --- | --- | --- |
| Data | Carries values across a boundary | `ImportData` |
| Reader | Reads input from a source | `ArchiveReader` |
| Parser | Interprets a format or grammar | `QueryParser` |
| Compiler | Transforms input into an executable or reusable representation | `RuleCompiler` |
| Definition | Describes a declared entity or rule | `RouteDefinition` |
| Registry | Associates identifiers with entries for lookup | `RouteRegistry` |
| Builder | Accumulates inputs to construct a result | `RequestBuilder` |
| Preset | Supplies a predefined combination of settings | `ExportPreset` |
| Layout | Describes how parts are positioned or indexed | `RecordLayout` |

Use these roles as examples. Prefer a precise noun such as `Invoice` when a suffix adds no information. For vague names such as `Manager`, `Helper`, or `Utils`, inspect the work before choosing a replacement.

Judge nested and local names in context. `Cache.Entry` can be clear when qualified. Prefer `CacheEntry` if callers usually see the type on its own. Preserve the existing structure during a naming pass.

## Functions and values

- Read the whole expression. Keep `registry.lookup(key)` concise. Use specific verbs for side effects, such as `appendRow`, `replaceRow`, and `validateRow`.
- Make conversion direction clear with pairs such as `encodePayload` and `decodePayload`. Follow local conventions for accessors and factories.
- Name booleans so conditions read naturally. Distinguish state (`isReady`), capability (`canRetry`), and policy (`retryEnabled`).
- Distinguish a position (`pageIndex`), a displacement from a base (`byteOffset`), and a quantity (`pageCount`). Include units such as `timeoutMillis` when the type leaves them ambiguous.
- Keep short local names when the surrounding expression supplies the meaning. Add context when two values could be confused, such as `sourcePath` and `outputPath`.

## Constants

When extracting a constant, name the rule or quantity it represents. Keep it near the code that owns that rule. Share a constant when its uses must change together. A buffer size and a retry limit can both equal 3 and still vary independently.

Explain non-obvious units, constraints, or derivations in the project's documentation style. Preserve numeric types and rounding. Keep literal data tables readable when individual entries have no independent meaning.

## Safe renames

Check exports, released signatures, and actual consumers. Look for names used indirectly by serialization, reflection, configuration, generated code, or persistent storage. Keep external identifiers stable unless the task explicitly includes changing them.

Rename the intended symbol and its references. Check imports, tests, examples, and documentation links. Run the affected checks. When compatibility matters, compare public signatures, exercise an existing consumer, or compare serialized output for identical inputs.
