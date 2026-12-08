# Cloud captions and errors

Call `exceptionHandlers(logger)` on the builder to register handlers for invalid syntax, sender type, permission, argument parsing and execution errors. By default the engine leaves existing handlers in place. Opt-in registration follows Cloud's handler precedence for those five types. Register caller overrides after building the engine.

A key such as `captions.exception.invalid_argument` can use `[context:cause]`. Parser captions use their Cloud identifier under captions. Rich variables retain components. String variables enter the context as literal text. Missing keys use the Cloud caption string and the extras formatter. The outer delivery adds the ERROR header once. Permission and syntax errors omit potentially sensitive permission and syntax details. Execution failures send errors.execution and pass the original cause to the caller's logger.

## Translate a parser failure

```yaml
captions:
  exception.invalid_argument:
    value: '<red>Invalid argument: [context:cause]</red>'
    lang:
      ko: {value: '<red>잘못된 인수: [context:cause]</red>'}
```

```java
builder.exceptionHandlers(cause -> logger.log(Level.SEVERE, "Command execution failed", cause));
```

Add the YAML fragment to the application's default language document before building the engine. The invalid-argument handler inserts the formatted parser cause into the template. The logger receives exceptions thrown during command execution.
