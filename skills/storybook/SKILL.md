---
name: storybook
description: Put Compose Multiplatform components in Storybook with the com.javiersc.storybook Gradle plugins. Use it to add the plugin to a project, to make a component or screen appear, or when one doesn't appear or its controls are wrong.
---

# Compose components in Storybook

## Add it

One module: apply `com.javiersc.storybook` next to the Kotlin Multiplatform and Compose plugins.

Several modules:

1. `settings.gradle.kts`: `plugins { id("com.javiersc.storybook.settings") version "<version>" }`
   and, if the root project isn't the one that shows everything,
   `storybook { aggregator(":storybook") }`.
2. In the aggregator only: Kotlin Multiplatform, the Compose plugins and `com.javiersc.storybook`.
3. Nothing in the other modules.

Run `storybookRun` to open it, `storybookBuild` for a static site.

## Show something

```kotlin
/** A trip of the list. */
@StoryComponent(group = "Cards")
@Composable
fun TravelCard(
    @StoryValue("Porto") title: String,
    @StoryValue(from = "sampleGuests") guests: List<Guest>,
    onClick: () -> Unit = {},
)
```

- `@StoryScreen` for a whole screen, with `storybook { screens(true) }`.
- `@StoryTheme` on a composable with a `content` parameter wraps every story.
- `id = "trip-card"` in `@StoryComponent` and `@StoryScreen` gives the story an address that doesn't
  change, `?path=/story/trip-card--story`, for the links of other tools.
- The KDoc is the documentation of the component.

A component is a function of a file, neither `private` nor inside a class, and no other component
has its name in the same package: anything else fails when it compiles or generates, saying why.

## When it doesn't appear

| What happens | Why |
|---|---|
| A component of another module is missing | It isn't `public`, or its module has no `wasmJs` target |
| A parameter has no control | Its type has none: it keeps its default value, or takes `from` |
| Every component says `Unused` in the filter | Only calls of Kotlin Multiplatform modules count: the ones in the code of the web, or in one other target when there is no web |
| The build asks for a value | A parameter without default whose type has no sample |
