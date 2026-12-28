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

It is being built: it can't be used yet. It isn't an official project of Storybook.

## License

[Apache License 2.0](LICENSE.txt)
