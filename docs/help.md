# Interactive help

Enable `autoHelp()` on each group that needs a help command. Use `engine.help().render(sender, "tools", 1)` to obtain immutable lines, or `send` to deliver them. Use `include(command)` to opt an existing Cloud command into the projection.

Use `tools help search <query> [page]` to search visible literal names and aliases. Search results use canonical suggestions. Configure extra runtime visibility rules with `helpFilter`. Use `helpIdentity(name, version)` to supply plugin_name and version to the header and footer.

An external Cloud builder can set `meta(HelpRenderer.HIDDEN, true)` to suppress its command. Without explicit description keys, a declared leaf tries commands.CANONICAL_PATH.description and commands.CANONICAL_PATH.arguments.NAME, then falls back to its Cloud descriptions.

The renderer queries Cloud for visible commands and groups their immediate children. Hidden declarations suppress their descendants. Filtering precedes pagination. The default page size is five. Configure 1–50 with the builder. Empty output has one page. Positive page requests clamp to the available range.

Rows suggest a slash-prefixed command through the first unresolved input. Argument components have separate hover events. Rendering never requests suggestions or evaluates default suppliers. Configure `help.header`, `help.entry`, `help.argument` and `help.footer` in the language document. The header receives name, the entry receives syntax and description, and the footer receives page, max_page, previous and next. The argument template receives name, type, description, aliases, required and default. The default field exposes parsed static input when available.

## Render without sending

```java
var page = engine.help().search(sender, "tools", "time", 1);
for (var line : page.lines()) {
    adapter.audience(sender).sendMessage(line);
}
```

The header and footer are already in the line list. Forward each component intact to keep argument hover events and suggested commands. With five visible entries per page, a sender who can see six entries gets two pages. A sender who can see only five gets one.
