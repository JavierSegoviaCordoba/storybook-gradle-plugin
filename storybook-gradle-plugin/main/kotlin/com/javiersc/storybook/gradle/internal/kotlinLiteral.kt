package com.javiersc.storybook.gradle.internal

/** This text as a literal of Kotlin. */
internal fun String.kotlinLiteral(): String = buildString {
    append('"')
    for (char in this@kotlinLiteral) {
        when {
            char == '"' || char == '\\' || char == '$' -> append('\\').append(char)
            char < ' ' -> append("\\u%04x".format(char.code))
            else -> append(char)
        }
    }
    append('"')
}
