package com.javiersc.storybook.gradle.internal

/** The part of the painter that is of each project, next to the files that always are the same. */
internal fun painterKotlin(
    stories: List<StorybookStory>,
    theme: StorybookTheme?,
    assets: List<StorybookAsset> = emptyList(),
    groups: List<StorybookTokens> = emptyList(),
): String = buildString {
    appendLine("package com.javiersc.storybook.painter")
    appendLine()
    appendLine("import androidx.compose.runtime.Composable")
    appendLine("import androidx.compose.ui.graphics.painter.Painter")
    appendLine("import androidx.compose.ui.graphics.vector.ImageVector")
    appendLine()
    appendAssets("icons", "ImageVector", assets.filter { it.type == "icon" })
    appendAssets("images", "Painter", assets.filter { it.type == "image" })
    // A screen fills the canvas
    val screens: String = stories.filter { it.isScreen }.joinToString { it.urlKey.kotlinLiteral() }
    appendLine("internal val screens: Set<String> = setOf<String>($screens)")
    appendLine()
    appendTheme(theme)
    appendStories(stories, groups)
}

/** Read when they are drawn: they can't be built before the drawing engine is loaded. */
private fun StringBuilder.appendAssets(name: String, type: String, assets: List<StorybookAsset>) {
    appendLine("internal val $name: List<Asset<$type>> =")
    appendLine("    listOf(")
    for (asset in assets) {
        val texts = "${asset.key.kotlinLiteral()}, ${asset.name.kotlinLiteral()}"
        appendLine("        Asset($texts) { ${asset.kotlin} },")
    }
    appendLine("    )")
    appendLine()
}

private fun StringBuilder.appendTheme(theme: StorybookTheme?) {
    appendLine("@Composable")
    appendLine(
        "internal fun Themed(values: Map<String, String>, content: @Composable () -> Unit) {"
    )
    if (theme == null) {
        appendLine("    content()")
    } else {
        appendLine("    ${theme.function}(")
        for (parameter in theme.parameters) {
            val argument: String = parameter.argument("theme_${parameter.name}")
            appendLine("        ${parameter.kotlin} = $argument,")
        }
        appendLine("        ${theme.content} = { content() },")
        appendLine("    )")
    }
    appendLine("}")
    appendLine()
}

private fun StringBuilder.appendStories(
    stories: List<StorybookStory>,
    groups: List<StorybookTokens>,
) {
    appendLine("@Composable")
    appendLine("internal fun Story(id: String, values: Map<String, String>) {")
    appendLine("    when (id) {")
    for (group in groups) {
        appendLine("        ${group.id.kotlinLiteral()} ->")
        appendLine("            TokenPage(listOf(")
        for (token in group.tokens) {
            appendLine("                ${token.name.kotlinLiteral()} to ${token.read},")
        }
        appendLine("            ))")
    }
    for (story in stories) {
        appendLine("        ${story.urlKey.kotlinLiteral()} ->")
        appendLine("            ${story.kotlin}(")
        for (parameter in story.parameters) {
            appendLine("                ${parameter.kotlin} = ${parameter.argument()},")
        }
        appendLine("            )")
    }
    appendLine("        else -> error(\"Storybook has no story `\$id`\")")
    appendLine("    }")
    appendLine("}")
}
