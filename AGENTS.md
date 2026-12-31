# Working on the Storybook Gradle Plugin

It puts the Compose components of a project in Storybook. The [README](README.md) says what it
does.

## Structure

| Module | What it is |
|---|---|
| `storybook-runtime` | The annotations, for every target |
| `storybook-compiler-plugin` | It reads them when the project compiles |
| `storybook-gradle-plugin` | `com.javiersc.storybook`: the web build and Storybook |
| `storybook-settings-gradle-plugin` | `com.javiersc.storybook.settings`: counts in every module |

What `settings.gradle.kts` loads sees no class of the projects, so the settings module uses only the
API of compiler plugins (`kotlin-gradle-plugin-api`), and the other one `compileOnly` Kotlin.
Neither uses reflection, and both keep project isolation and the configuration cache.

## How it works

1. The compiler plugin only reads: it writes a catalog in `build/storybook/catalog` when
   `compileKotlinWasmJs` runs. Its errors are written there too.
2. `storybookGenerate` writes from it the Kotlin that draws the stories and the Storybook project.
3. The `storybook` compilation of wasm links it. The browser loads what Kotlin links as it is, with
   the drawing engine of Compose (`skiko`), in an iframe per story that gets the values by message.

What is the same for every project is a file in `storybook-gradle-plugin/main/resources/storybook`:
`npm` (the versions of Storybook, with their lock), `web` (its configuration and panels) and
`painter` (the Kotlin that draws in the browser). Only what depends on the project is generated.

Try a change in a throwaway project outside the repository, with `storybookBuild`, and use the site
in a browser: a build that passes says nothing about what is seen. With several modules, publish to
a temporary repository (`publishToMavenLocal -Dmaven.repo.local=… -Ppublishing.nonSemver=true`) and
try Kotlin declared in `settings`, in the root, in a module and in `buildSrc`.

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
- What the catalog has is tested with the files of `common/test/data/catalog`, a Kotlin one and the
  JSON it gives.
