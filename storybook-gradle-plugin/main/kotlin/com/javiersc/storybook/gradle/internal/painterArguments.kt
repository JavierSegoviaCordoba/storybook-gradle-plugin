package com.javiersc.storybook.gradle.internal

/** The Kotlin that gives this parameter what was chosen for [key], or else its value. */
internal fun StorybookParameter.argument(key: String = name): String {
    val read = "values[${key.kotlinLiteral()}]"
    val fallback: String = value.kotlinLiteral()
    return when (type) {
        "string" -> "$read ?: $fallback"
        "string?" -> "($read ?: $fallback).ifEmpty { null }"
        "boolean" -> "($read ?: $fallback).toBoolean()"
        "int" -> "($read ?: $fallback).toIntOrNull() ?: 0"
        "float" -> "($read ?: $fallback).toFloatOrNull() ?: 0f"
        "double" -> "($read ?: $fallback).toDoubleOrNull() ?: 0.0"
        "enum" -> "$enumClass.valueOf($read ?: $fallback)"
        "sealed" -> sealedArgument("$read ?: $fallback", key)
        "icon",
        "image" -> assetArgument(read)
        "sample" ->
            // In parentheses, or the braces of a lambda are read as those of a block
            if (nullable) "if ($read == \"-\") null else ($sample)" else sample
        "action" -> actionArgument()
        else -> error("Storybook doesn't know how to write `$name`, that is a `$type`")
    }
}

private fun StorybookParameter.sealedArgument(read: String, key: String): String {
    val branches: List<String> =
        cases.drop(1).map { "${it.name.kotlinLiteral()} -> ${it.argument(key)}; " }
    return "when ($read) { ${branches.joinToString("")}else -> ${cases.first().argument(key)} }"
}

/** The Kotlin of the case, with what was set in it. */
private fun StorybookCase.argument(key: String): String {
    if (fields.isEmpty()) return sample
    val edited: List<String> = fields.map {
        "${it.kotlin} = ${it.argument("$key-$name-${it.name}")}"
    }
    return "$kotlin(${(fixed + edited).joinToString()})"
}

private fun StorybookParameter.assetArgument(read: String): String {
    val chosen = "${if (type == "icon") "icon" else "picture"}($read)"
    return if (nullable) "if ($read == \"-\") null else $chosen" else chosen
}

private fun StorybookParameter.actionArgument(): String {
    val received: List<String> = List(arguments) { "a$it" }
    val declared: String = if (received.isEmpty()) "" else received.joinToString() + " -> "
    val passed: String = (listOf("values.told(${name.kotlinLiteral()})") + received).joinToString()
    return "{ ${declared}act($passed) }"
}
