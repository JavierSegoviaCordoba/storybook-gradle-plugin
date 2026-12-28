package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.name.ClassId
import org.jetbrains.kotlin.name.FqName
import org.jetbrains.kotlin.name.Name

internal object StoryIds {
    val component: ClassId = id("StoryComponent")
    val theme: ClassId = id("StoryTheme")
    val value: ClassId = id("StoryValue")

    private fun id(name: String) = ClassId(FqName("com.javiersc.storybook"), Name.identifier(name))
}

internal fun String.json(): String = buildString {
    append('"')
    for (char in this@json) {
        when {
            char == '"' || char == '\\' -> append('\\').append(char)
            char < ' ' -> append("\\u%04x".format(char.code))
            else -> append(char)
        }
    }
    append('"')
}
