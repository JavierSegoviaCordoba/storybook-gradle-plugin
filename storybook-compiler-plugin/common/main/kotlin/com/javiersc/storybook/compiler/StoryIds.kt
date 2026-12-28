package com.javiersc.storybook.compiler

import org.jetbrains.kotlin.name.FqName

internal object StoryIds {
    val component: FqName = id("StoryComponent")
    val screen: FqName = id("StoryScreen")
    val theme: FqName = id("StoryTheme")
    val value: FqName = id("StoryValue")
    val composable = FqName("androidx.compose.runtime.Composable")

    private fun id(name: String) = FqName("com.javiersc.storybook.$name")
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
