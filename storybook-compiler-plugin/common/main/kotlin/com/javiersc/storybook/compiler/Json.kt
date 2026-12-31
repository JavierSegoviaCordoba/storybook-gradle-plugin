package com.javiersc.storybook.compiler

/** This text as JSON. */
internal fun String.json(): String = buildString {
    append('"')
    for (char in this@json) {
        when {
            char == '"' || char == '\\' -> append('\\').append(char)
            char < ' ' -> append(char.unicodeEscape())
            else -> append(char)
        }
    }
    append('"')
}

/** An object whose values are JSON already. */
internal fun jsonObject(vararg entries: Pair<String, String>): String = jsonObject(entries.toMap())

internal fun jsonObject(entries: Map<String, String>): String =
    entries.entries.joinToString(",", "{", "}") { (key, value) -> "${key.json()}:$value" }

/** A list whose items are JSON already. */
internal fun jsonArray(items: Iterable<String>): String = items.joinToString(",", "[", "]")

internal fun Char.unicodeEscape(): String = "\\u%04x".format(code)
