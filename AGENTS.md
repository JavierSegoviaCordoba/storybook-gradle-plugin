# Working on the Storybook Gradle Plugin

It puts the Compose components of a project in Storybook. The [README](README.md) says what it
does.

## Structure

| Module | What it is |
|---|---|
| `storybook-runtime` | The annotations, for every target |
| `storybook-compiler-plugin` | It reads them when the project compiles |
| `storybook-gradle-plugin` | `storybook { … }`: the web build and Storybook |

## How it works

1. The compiler plugin only reads: it writes a catalog in `build/storybook/catalog` when
   `compileKotlinWasmJs` runs. Its errors are written there too.
2. `storybookGenerate` writes from it the Kotlin that draws the stories and the Storybook project.
3. The `storybook` compilation of wasm links it. The browser loads what Kotlin links as it is, with
   the drawing engine of Compose (`skiko`), in an iframe per story that gets the values by message.

Try a change with `../gradlew storybookBuild` inside `example`, and use the site in a browser: a
build that passes says nothing about what is seen.

## Rules

1. **Storybook as it comes**: change it as little as possible.
2. **Never silent**: what is wrong fails when it compiles or generates, saying what to do.
3. Examples are invented, as `Orders` and John Doe. Everything in English, with LF.
4. A file is about 500 lines at most.

The versions are in `gradle/libs.versions.toml`, and the build is configured with
[Hubdle](https://github.com/JavierSegoviaCordoba/hubdle).

## Compiler

- Facts about the code come from the compiler, never from matching generated text.
- The catalog is read in IR, so nothing runs in the IDE. It runs before the Compose plugin
  (`-Xcompiler-plugin-order`), which rewrites signatures and default values.
