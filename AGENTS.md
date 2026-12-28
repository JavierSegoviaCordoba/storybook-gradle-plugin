# Working on the Storybook Gradle Plugin

It puts the Compose components of a project in Storybook. The [README](README.md) says what it
does.

## Structure

| Module | What it is |
|---|---|
| `storybook-runtime` | The annotations, for every target |
| `storybook-compiler-plugin` | It reads them when the project compiles |
| `storybook-gradle-plugin` | `storybook { … }`: the web build and Storybook |

## Rules

1. **Storybook as it comes**: change it as little as possible.
2. **Never silent**: what is wrong fails when it compiles or generates, saying what to do.
3. Examples are invented, as `Orders` and John Doe. Everything in English, with LF.
4. A file is about 500 lines at most.

The versions are in `gradle/libs.versions.toml`, and the build is configured with
[Hubdle](https://github.com/JavierSegoviaCordoba/hubdle).
