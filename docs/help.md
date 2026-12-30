# Help and usage

`autoHelp()` adds `help [page]` and `help search <query> [page]`. The default page size is five. Choose 1 through 50 on the builder. Positive pages clamp after filtering. An empty page displays `help.empty` on page 1 of 1. Search matches visible names, aliases, canonical paths and exact alias paths. Use `/tools help search "world time" 2`. Navigation quotes the original query and escapes quotes and backslashes.

```java
var page = ordel.help().render(sender, "t world", 1);
var matches = ordel.help().search(sender, "tools", "world time", 1);
var usage = ordel.help().usage(sender, "t w time");
ordel.help().send(sender, "tools", 1);
```

The first three calls only render. Usage accepts verified literal paths. Select a default alias per declaration with `displayAs("t")`. Canonical names determine translations and permissions. Set `usageStyle(OrdelUsageToken.REQUIRED, Style.style(NamedTextColor.YELLOW))` on the builder. The kinds are LITERAL, REQUIRED, OPTIONAL and FLAG. Override `help.literal`, `help.required`, `help.optional` or `help.flag` for specific hovers. All fall back to `help.argument`. Hover context provides name, type, aliases, required, default, description and permission. `showPermissions()` adds the actual access expression to the hover. Dynamic defaults and completion providers never run during help.

Rows insert `[context:syntax]` and `[context:description]`. Each suggestion stops at the literal prefix. Controls only suggest text. Header and footer receive page, max_page, plugin_name and version. Header also receives name. Footer also receives previous and next. Hover and click events are constructed in Java.

## Failure delivery

Ordel handles missing arguments and resolution failures without adding an error argument to the command tree. A visible unambiguous route uses the same usage component as help. Ambiguous, hidden, denied and filtered routes receive a generic message and an accessible help link when available. Ordel omits raw input, parser diagnostics and application exceptions from its messages. Minecraft can still report its own syntax errors, including the input cursor, when a native parser rejects a value before dispatch. One outer ERROR header decorates the response. A missing or failed translation uses a literal fallback. If header rendering also fails, delivery falls back to plain red text.

`hidden()` suppresses discovery while preserving authorized execution. `helpFilter` can further limit discovery. Never use visibility alone for security. Native hosts may reject a command before a plugin sees it. Bukkit additionally checks owned literal denials in the console and player command events. The host controls messages for unregistered commands.

## Custom pages

Use `root.aliases("t").displayAs("t").pagedHelp("h")` to support `/t`, `/t 2`, `/t help` and `/t h 2`. All four check the generated help permission. Reserve the group handler and its positional arguments for help. A duplicate help alias fails registration.

The server parses page numbers as integers. On Paper, the client tree lists only the direct pages that the player can open. For example, `/t ` suggests `1` and `2` for a player with two pages. The client may mark `/t 3` as invalid even though the server still clamps the page number. Explicit forms such as `/t h 2` keep their integer argument.

On the builder, `helpHeader((page, lines) -> ...)` transforms the localized header for the resolved page. The immutable list includes `help.first_page` only on page one when that template exists. `helpDelivery((audience, lines) -> ...)` receives the immutable page for a single delivery. `canonicalSuggestions()` suggests the canonical literal path without trailing whitespace. Navigation still quotes search terms.

The [page test](../core/src/test/java/io/github/toxicity188/ordel/OrdelTest.java) exercises these options together. See [language templates](language.md) for row and token hovers.
