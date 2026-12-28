package com.javiersc.storybook.gradle.internal

internal data class StorybookStory(
    val packageName: String,
    val function: String,
    val group: String,
    val name: String,
    val parameters: List<StorybookParameter>,
    /** The whole function, as written. */
    val code: String,
) {
    val id: String = "$packageName.$function"
}

/** The composable around every story, with the parameter that receives it. */
internal data class StorybookTheme(
    val function: String,
    val content: String,
    val parameters: List<StorybookParameter>,
)

internal data class StorybookParameter(
    val name: String,
    val type: String,
    val value: String,
    val enumClass: String,
    val options: List<String>,
    val arguments: Int,
    val samples: List<String>,
)
