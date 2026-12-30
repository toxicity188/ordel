# Language and headers

Pass an input stream containing a complete default document using `defaults(stream)`. The builder reads the bytes synchronously. The caller owns the stream. Without `language(path)`, rendering uses in-memory definitions. Start from the [fixture language document](../test-plugin/src/main/resources/lang.yml).

The dictionary maps literal keys to Lexel definitions. Other sections use dot-separated lookup paths. A definition can be a string or a mapping with value and optional lang entries. Lexel selects exact locale, language, then default. A null sender locale selects the default. Locale and snapshot are captured together for each message or help page.

```java
var context = Context.builder().put("amount", 3).build();
engine.messages().info(sender, "messages.given", context);
engine.messages().send("messages.given", sender, context);
```

The first call uses dictionary key `header.info`. The second sends the body alone. WARN and ERROR use `header.warn` and `header.error`. RAW bypasses headers. Use `header(type, key)` or `disableHeader(type)` on the builder. Put spacing in the header itself. A typed multiline message receives one header. A context string is literal text. Supply a Component to preserve styles and events.

Use `lexel(builder -> ...)` to register application placeholders or queries on each candidate engine. Resolvers receive a render-scoped Recipient containing the sender and captured locale. Ordel installs its locale provider after customization. Keep callbacks thread-safe if multiple execution threads render messages. A dictionary key containing a dot remains literal. Message path segments joined by dots share a lookup namespace; duplicate flattened keys fail. The value and lang fields are reserved at definition nodes.

Reload reads and reconciles a candidate with gaml, compiles templates, saves changed YAML and swaps the runtime snapshot. Exceptions preserve the previous snapshot. Equal config-version skips reconciliation. Increase config-version to add missing defaults. A command handler should retrieve the live message service from its engine. A captured session deliberately retains the previous translations.

## Localize an application result

Merge these entries into the corresponding sections of a complete language document. The dot in the dictionary key is literal. The body receives the count from the caller.

```yaml
dictionary:
  header.notice:
    value: '<green>[Info]</green> '
    lang:
      ko: {value: '<green>[안내]</green> '}
messages:
  saved:
    value: 'Saved [context:count] entries.'
    lang:
      ko: {value: '[context:count]개를 저장했습니다.'}
```

```java
builder.header(OrdelMessageType.INFO, "header.notice");
var engine = builder.build();
engine.messages().info(sender, "messages.saved", Context.builder().put("count", 3).build());
```

For a Korean recipient the visible text is `[안내] 3개를 저장했습니다.`. Calling the key-first send overload with the same context omits the header.
