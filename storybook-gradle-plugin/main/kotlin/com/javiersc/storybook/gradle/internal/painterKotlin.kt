package com.javiersc.storybook.gradle.internal

internal fun painterHtml(module: String): String =
    """<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8">
  <style>html, body { margin: 0; width: 100%; height: 100%; overflow: hidden; }</style>
  <script type="module" src="$module.mjs"></script>
</head>
<body></body>
</html>
"""

/** The wasm app that draws one story with the values that Storybook sends to it. */
internal fun painterKotlin(
    stories: List<StorybookStory>,
    theme: StorybookTheme?,
    assets: List<StorybookAsset> = emptyList(),
    groups: List<StorybookTokens> = emptyList(),
): String = buildString {
    appendLine(PAINTER_HEADER)
    appendLine(PAINTER_ICONS)
    appendLine(PAINTER_TOKENS)
    // A screen fills the canvas
    val screens: String = stories.filter { it.isScreen }.joinToString { "\"${it.id}\"" }
    // Read when they are drawn: they can't be built before the drawing engine is loaded
    for ((type, kind) in listOf("icon" to "ImageVector", "image" to "Painter")) {
        val listed: String =
            assets
                .filter { it.type == type }
                .joinToString("") {
                    """|
                       |    Triple("${it.key}", "${it.name}", @Composable { ${it.call} }),"""
                        .trimMargin()
                }
        appendLine(
            "private val ${type}s: List<Triple<String, String, @Composable () -> $kind>> = " +
                "listOf($listed\n)"
        )
    }
    appendLine("private val screens: Set<String> = setOf<String>($screens)")
    appendLine("@Composable")
    appendLine("private fun Themed(values: Map<String, String>, content: @Composable () -> Unit) {")
    if (theme == null) {
        appendLine("    content()")
    } else {
        appendLine("    ${theme.function}(")
        for (parameter in theme.parameters) {
            appendLine(
                "        ${parameter.name} = ${parameter.argument("theme_${parameter.name}")},"
            )
        }
        appendLine("        ${theme.content} = { content() },")
        appendLine("    )")
    }
    appendLine("}")
    appendLine("@Composable")
    appendLine("private fun Story(id: String, values: Map<String, String>) {")
    appendLine("    when (id) {")
    for (group in groups) {
        appendLine("        \"${group.id}\" ->")
        appendLine("            TokenPage(listOf(")
        for (token in group.tokens) {
            appendLine("                \"${token.name}\" to ${token.read},")
        }
        appendLine("            ))")
    }
    for (story in stories) {
        appendLine("        \"${story.id}\" ->")
        appendLine("            ${story.packageName}.${story.function}(")
        for (parameter in story.parameters) {
            appendLine("                ${parameter.name} = ${parameter.argument()},")
        }
        appendLine("            )")
    }
    appendLine("    }")
    appendLine("}")
}

private fun StorybookParameter.argument(key: String = name): String {
    val read = "values[\"$key\"]"
    val fallback: String = value.kotlinText()
    return when (type) {
        "string" -> "$read ?: $fallback"
        "string?" -> "($read ?: $fallback).ifEmpty { null }"
        "boolean" -> "($read ?: $fallback).toBoolean()"
        "int" -> "($read ?: $fallback).toIntOrNull() ?: 0"
        "float" -> "($read ?: $fallback).toFloatOrNull() ?: 0f"
        "double" -> "($read ?: $fallback).toDoubleOrNull() ?: 0.0"
        "enum" -> "$enumClass.valueOf($read ?: $fallback)"
        "sealed" ->
            options.indices.drop(1).joinToString(
                prefix = "when ($read) { ",
                separator = "",
                postfix = "else -> ${case(0, key)} }",
            ) {
                "${options[it].kotlinText()} -> ${case(it, key)}; "
            }
        "icon",
        "image" -> assetArgument(read)
        "sample" ->
            // In parentheses, or the braces of a lambda are read as those of a block
            if (nullable) "if ($read == \"-\") null else (${samples.single()})"
            else samples.single()
        else -> {
            val received: List<String> = List(arguments) { "a$it" }
            val declared: String = if (received.isEmpty()) "" else received.joinToString() + " -> "
            val told = "values.told(${name.kotlinText()})"
            val passed: String = (listOf(told) + received).joinToString()
            "{ ${declared}act($passed) }"
        }
    }
}

/** The Kotlin of the option [index] of a sealed type, with what was set in it. */
private fun StorybookParameter.case(index: Int, key: String): String {
    val case: StorybookCase? = cases.firstOrNull { it.name == options[index] }
    if (case == null || case.fields.isEmpty()) return samples[index]
    val edited: List<String> =
        case.fields.map { "${it.name} = ${it.argument("$key-${case.name}-${it.name}")}" }
    return "${case.call}(${(case.fixed + edited).joinToString()})"
}

private fun StorybookParameter.assetArgument(read: String): String {
    val chosen = "${if (type == "icon") "icon" else "picture"}($read)"
    return if (nullable) "if ($read == ${"-".kotlinText()}) null else $chosen" else chosen
}

private fun String.kotlinText(): String =
    "\"" + replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$") + "\""
