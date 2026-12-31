# Storybook Gradle Plugin

Puts Compose Multiplatform components in [Storybook](https://storybook.js.org), from annotations:

```kotlin
@StoryComponent
@Composable
fun TravelCard(
    @StoryValue("Porto") title: String,
    amount: TravelCardAmount = TravelCardAmount.Paid,
    onClick: () -> Unit,
)
```

```shell
./gradlew storybookRun     # opens Storybook in the browser
./gradlew storybookBuild   # writes it as a static site in build/storybook/site
```

```kotlin
storybook {
    docs(false) // without the page of documentation of each component, on by default
    components(false) // without the @StoryComponent, on by default
    screens(true) // with the @StoryScreen, off by default
    tokens(false) // without the pages of the colors, sizes and text styles of the theme
}
```

Node and Storybook are downloaded by Gradle: nothing has to be installed. It needs Kotlin 2.5.0 or
newer.

It is being built and isn't published yet. It shows
parameters that are `String`, `Boolean`, `Int`, `Float`, `Double`, enums, callbacks, `@Composable`
slots, `ImageVector` and `Painter` (a picture can also be uploaded); any other one needs a default value, that it keeps. A content can be chosen among
your components, clicking its empty slot. `@StoryScreen` shows a whole screen, and
`@StoryValue(from = "function")` takes the value from a function of its package. `@StoryTheme` on a
composable with a `content` puts it around every story, and its other parameters in the top bar. It isn't
an official project of Storybook.

The [skill](skills/storybook/SKILL.md) tells a coding agent how to use it.

## The address of a story

`@StoryComponent(id = "trip-card")` is at `?path=/story/trip-card--story`, whatever its folder and its
name are, so other tools can link to it. Without an `id`, Storybook makes it of both. It has lowercase
letters and digits, with a `-` between them, and no other story has the same one.

## Order and filters

The top bar has a button `Order`, that lists the components by name or by how many times the code
calls them, and the filter of the sidebar has the boxes `Used`, `Unused` and `Used 10+ times`. The
compiler counts the calls.

The list of icons and images of a parameter starts with the ones `In use`, that the code passes to
that parameter of that component, each one with how many times, and then has them `All`. It counts
the ones read in the argument itself, as `icon = Icons.bell`, not the ones that come in a variable.

The calls are the ones in the code of the web (`wasmJs`) of each module, with what it shares with
other targets, or in one of its other targets when it has no web. What only another target has, as
`androidMain` in a module with web, isn't counted.

## Several modules

```kotlin
// settings.gradle.kts
plugins { id("com.javiersc.storybook.settings") version "<version>" }

storybook { aggregator(":storybook") } // the root project without it
```

```kotlin
// build.gradle.kts of the aggregator, the only one that declares something
plugins {
    kotlin("multiplatform")
    kotlin("plugin.compose")
    id("org.jetbrains.compose")
    id("com.javiersc.storybook") version "<version>"
}
```

Every other Kotlin Multiplatform module is counted without touching it, however Kotlin is declared.
The aggregator shows the public components, screens, themes, icons and images of the modules with a
`wasmJs` target.

## License

[Apache License 2.0](LICENSE.txt)
